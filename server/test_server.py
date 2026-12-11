"""Integration tests using separate HTTP clients and a temporary database."""
import json
import sqlite3
import tempfile
import threading
import unittest
import urllib.error
import urllib.request
from pathlib import Path
from server import make_server

class LanTests(unittest.TestCase):
    def setUp(self):
        self.folder=tempfile.TemporaryDirectory()
        self.db=Path(self.folder.name)/'test.db'
        self.server=make_server('127.0.0.1',0,self.db)
        self.thread=threading.Thread(target=self.server.serve_forever,daemon=True)
        self.thread.start()
        self.url='http://127.0.0.1:'+str(self.server.server_port)
        self.a=self.register('a@test.vn','Bệnh nhân A')
        self.b=self.register('b@test.vn','Người thân B')
        self.c=self.register('c@test.vn','Người C')
    def tearDown(self):
        self.server.shutdown(); self.server.server_close(); self.thread.join(); self.folder.cleanup()
    def request(self,path,method='GET',body=None,token=''):
        request=urllib.request.Request(self.url+path,
            data=json.dumps(body).encode() if body is not None else None,
            method=method,headers={'Content-Type':'application/json','Authorization':'Bearer '+token})
        try:
            with urllib.request.urlopen(request,timeout=5) as response:
                return response.status,json.load(response)
        except urllib.error.HTTPError as error:
            return error.code,json.load(error)
    def register(self,email,name):
        code,result=self.request('/register','POST',{'email':email,'name':name,'password':'12345678'})
        self.assertEqual(code,200,result)
        return result
    def invite(self):
        self.assertEqual(self.request('/links','POST',{'email':'b@test.vn'},self.a['token'])[0],200)
        _,result=self.request('/links',token=self.b['token'])
        return result['items'][0]['id']
    def snapshot(self,device='phone-a',value=70):
        return {'device':device,'history':[{'id':1,'medicine':'Thuốc thử nghiệm','dose':'1 viên','hour':'08:00',
            'scheduled':1000,'confirmed':1100,'status':'da_uong'}],
            'metrics':[{'id':1,'type':'nhip_tim','value':value,'value2':None,'measured':1200}]}
    def test_two_phones_consent_sync_revoke(self):
        self.assertEqual(self.request('/snapshot','POST',self.snapshot(),self.a['token'])[0],200)
        path='/patients/'+str(self.a['user']['id'])
        self.assertEqual(self.request(path,token=self.b['token'])[0],403)
        lid=self.invite()
        self.assertEqual(self.request(path,token=self.b['token'])[0],403)
        self.assertEqual(self.request(f'/links/{lid}','POST',{'accept':True},self.b['token'])[0],200)
        code,result=self.request(path,token=self.b['token'])
        self.assertEqual(code,200)
        self.assertEqual(result['devices'][0]['history'][0]['status'],'da_uong')
        self.assertEqual(result['devices'][0]['metrics'][0]['value'],70)
        self.request('/snapshot','POST',self.snapshot(value=75),self.a['token'])
        self.assertEqual(self.request(path,token=self.b['token'])[1]['devices'][0]['metrics'][0]['value'],75)
        self.assertEqual(self.request(f'/links/{lid}','DELETE',token=self.a['token'])[0],200)
        self.assertEqual(self.request(path,token=self.b['token'])[0],403)
    def test_cannot_accept_own_or_other_invite(self):
        lid=self.invite()
        for user in [self.a,self.c]:
            self.assertEqual(self.request(f'/links/{lid}','POST',{'accept':True},user['token'])[0],403)
        self.assertEqual(self.request(f'/links/{lid}','DELETE',token=self.c['token'])[0],403)
    def test_identity_login_and_session(self):
        code,login=self.request('/login','POST',{'email':' A@TEST.VN ','password':'12345678'})
        self.assertEqual(code,200)
        self.assertEqual(login['user']['id'],self.a['user']['id'])
        self.assertEqual(self.request('/login','POST',{'email':'a@test.vn','password':'wrong123'})[0],401)
        self.assertEqual(self.request('/links')[0],401)
        self.request('/logout','POST',{},login['token'])
        self.assertEqual(self.request('/me',token=login['token'])[0],401)
        with sqlite3.connect(self.db) as db:
            self.assertNotEqual(db.execute('SELECT password FROM users LIMIT 1').fetchone()[0],'12345678')
            self.assertFalse(db.execute('SELECT 1 FROM sessions WHERE token=?',(self.a['token'],)).fetchone())
    def test_duplicate_self_unknown_decline_reinvite(self):
        self.assertEqual(self.request('/register','POST',{'email':'A@test.vn','name':'A','password':'12345678'})[0],409)
        self.assertEqual(self.request('/links','POST',{'email':'a@test.vn'},self.a['token'])[0],400)
        self.assertEqual(self.request('/links','POST',{'email':'missing@test.vn'},self.a['token'])[0],404)
        lid=self.invite()
        self.assertEqual(self.request('/links','POST',{'email':'b@test.vn'},self.a['token'])[0],409)
        self.assertEqual(self.request(f'/links/{lid}','POST',{'accept':False},self.b['token'])[0],200)
        self.assertEqual(self.request('/patients/'+str(self.a['user']['id']),token=self.b['token'])[0],403)
        self.assertEqual(self.request('/links','POST',{'email':'b@test.vn'},self.a['token'])[0],200)
    def test_snapshot_device_collision_and_deletion(self):
        self.request('/snapshot','POST',self.snapshot('device-1'),self.a['token'])
        self.request('/snapshot','POST',self.snapshot('device-2',80),self.a['token'])
        path='/patients/'+str(self.a['user']['id'])
        self.assertEqual(len(self.request(path,token=self.a['token'])[1]['devices']),2)
        self.request('/snapshot','POST',{'device':'device-1','history':[],'metrics':[]},self.a['token'])
        devices=self.request(path,token=self.a['token'])[1]['devices']
        self.assertEqual(next(d for d in devices if d['device']=='device-1')['metrics'],[])
        self.assertEqual(next(d for d in devices if d['device']=='device-2')['metrics'][0]['value'],80)
        # Supplying a different user ID cannot overwrite someone else's data.
        snap=self.snapshot();snap['user_id']=self.a['user']['id']
        self.request('/snapshot','POST',snap,self.c['token'])
        self.assertEqual(len(self.request(path,token=self.a['token'])[1]['devices']),2)
    def test_malformed_snapshot(self):
        for body in [{'device':'x','history':[]}, {'device':'../x','history':[],'metrics':[]},
                     {'device':'x','history':[{}],'metrics':[]}]:
            self.assertEqual(self.request('/snapshot','POST',body,self.a['token'])[0],400)
    def test_persist_after_new_server(self):
        self.invite()
        self.server.shutdown();self.server.server_close();self.thread.join()
        self.server=make_server('127.0.0.1',0,self.db)
        self.thread=threading.Thread(target=self.server.serve_forever,daemon=True);self.thread.start()
        self.url='http://127.0.0.1:'+str(self.server.server_port)
        code,result=self.request('/links',token=self.b['token'])
        self.assertEqual(code,200);self.assertEqual(len(result['items']),1)

if __name__=='__main__': unittest.main(verbosity=2)
