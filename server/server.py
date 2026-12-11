"""MedMinder LAN API. Python 3.10+, standard library only. Run: python server.py"""
import argparse
import hashlib
import hmac
import json
import math
import re
import secrets
import sqlite3
import ssl
import time
from contextlib import contextmanager
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

SCHEMA = '''
PRAGMA journal_mode=WAL;
CREATE TABLE IF NOT EXISTS users(id INTEGER PRIMARY KEY, email TEXT UNIQUE NOT NULL,
 name TEXT NOT NULL, salt TEXT NOT NULL, password TEXT NOT NULL);
CREATE TABLE IF NOT EXISTS sessions(token TEXT PRIMARY KEY, user_id INTEGER NOT NULL,
 expires INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS links(id INTEGER PRIMARY KEY, patient INTEGER NOT NULL,
 relative INTEGER NOT NULL, status TEXT NOT NULL, UNIQUE(patient,relative));
CREATE TABLE IF NOT EXISTS snapshots(user_id INTEGER NOT NULL, device TEXT NOT NULL,
 payload TEXT NOT NULL, updated INTEGER NOT NULL, PRIMARY KEY(user_id,device));
'''

class ApiError(Exception):
    def __init__(self, status, message):
        self.status, self.message = status, message

class Api:
    def __init__(self, database):
        self.database = str(database)
        with self.db() as db:
            db.executescript(SCHEMA)

    @contextmanager
    def db(self):
        with sqlite3.connect(self.database, timeout=15) as db:
            db.row_factory = sqlite3.Row
            yield db

    def handle(self, method, path, data, token):
        with self.db() as db:
            if method == 'GET' and path == '/health':
                return {'ok': True, 'service': 'MedMinder LAN', 'version': 1}
            if method == 'POST' and path in ('/register', '/login'):
                email = str(data.get('email', '')).strip().lower()
                password = str(data.get('password', ''))
                if not re.fullmatch(r'[^\s@]+@[^\s@]+\.[^\s@]+', email) or len(email) > 254:
                    raise ApiError(400, 'Email không hợp lệ')
                if len(password) < 6 or len(password) > 256:
                    raise ApiError(400, 'Mật khẩu cần từ 6 đến 256 ký tự')
                user = db.execute('SELECT * FROM users WHERE email=?', (email,)).fetchone()
                if path == '/register':
                    name = str(data.get('name', '')).strip()
                    if not name or len(name) > 120:
                        raise ApiError(400, 'Họ tên cần từ 1 đến 120 ký tự')
                    if user:
                        raise ApiError(409, 'Email đã đăng ký trên máy chủ; hãy đăng nhập')
                    salt = secrets.token_hex(16)
                    encoded = hashlib.pbkdf2_hmac('sha256', password.encode(), bytes.fromhex(salt), 200_000).hex()
                    try:
                        db.execute('INSERT INTO users(email,name,salt,password) VALUES(?,?,?,?)', (email,name,salt,encoded))
                    except sqlite3.IntegrityError:
                        raise ApiError(409, 'Email đã được đăng ký')
                    user = db.execute('SELECT * FROM users WHERE email=?', (email,)).fetchone()
                else:
                    salt = user['salt'] if user else '00' * 16
                    encoded = hashlib.pbkdf2_hmac('sha256', password.encode(), bytes.fromhex(salt), 200_000).hex()
                    if not user or not hmac.compare_digest(user['password'], encoded):
                        raise ApiError(401, 'Email hoặc mật khẩu không đúng')
                session = secrets.token_urlsafe(32)
                db.execute('DELETE FROM sessions WHERE expires < ?', (int(time.time()),))
                db.execute('INSERT INTO sessions VALUES(?,?,?)', (hashlib.sha256(session.encode()).hexdigest(),user['id'],int(time.time())+30*86400))
                return {'token': session, 'user': self.user(user)}
            session = db.execute('SELECT user_id FROM sessions WHERE token=? AND expires>?',
                (hashlib.sha256(token.encode()).hexdigest(),int(time.time()))).fetchone()
            if not session:
                raise ApiError(401, 'Phiên Wi-Fi hết hạn; hãy đăng nhập bằng mật khẩu')
            uid = session['user_id']
            if method == 'GET' and path == '/me':
                return self.user(db.execute('SELECT * FROM users WHERE id=?', (uid,)).fetchone())
            if method == 'POST' and path == '/logout':
                db.execute('DELETE FROM sessions WHERE token=?', (hashlib.sha256(token.encode()).hexdigest(),))
                return {'ok': True}
            if path == '/links' and method == 'GET':
                rows = db.execute('''SELECT l.*,p.name patientName,p.email patientEmail,
                 r.name relativeName,r.email relativeEmail FROM links l
                 JOIN users p ON p.id=l.patient JOIN users r ON r.id=l.relative
                 WHERE l.patient=? OR l.relative=? ORDER BY l.id DESC''', (uid,uid)).fetchall()
                return {'items': [dict(row) for row in rows], 'userId': uid}
            if path == '/links' and method == 'POST':
                email = str(data.get('email','')).strip().lower()
                other = db.execute('SELECT id FROM users WHERE email=?',(email,)).fetchone()
                if not other:
                    raise ApiError(404, 'Người thân chưa đăng ký tài khoản trên máy chủ này')
                if other['id'] == uid:
                    raise ApiError(400, 'Không thể tự mời chính mình')
                old = db.execute('SELECT status FROM links WHERE patient=? AND relative=?',(uid,other['id'])).fetchone()
                if old and old['status'] in ('cho_xac_nhan','da_chap_nhan'):
                    raise ApiError(409, 'Lời mời đang chờ hoặc đã được chấp nhận')
                db.execute('''INSERT INTO links(patient,relative,status) VALUES(?,?,'cho_xac_nhan')
                 ON CONFLICT(patient,relative) DO UPDATE SET status='cho_xac_nhan' ''',(uid,other['id']))
                return {'ok': True}
            match = re.fullmatch(r'/links/(\d+)',path)
            if match:
                lid = int(match[1])
                link = db.execute('SELECT * FROM links WHERE id=?',(lid,)).fetchone()
                if not link or uid not in (link['patient'],link['relative']):
                    raise ApiError(403, 'Bạn không có quyền với liên kết này')
                if method == 'DELETE':
                    db.execute('DELETE FROM links WHERE id=?',(lid,))
                    return {'ok': True}
                if method == 'POST':
                    if uid != link['relative'] or link['status'] != 'cho_xac_nhan':
                        raise ApiError(403, 'Chỉ người nhận được phản hồi lời mời đang chờ')
                    if type(data.get('accept')) is not bool:
                        raise ApiError(400, 'Phản hồi không hợp lệ')
                    status = 'da_chap_nhan' if data['accept'] else 'tu_choi'
                    db.execute('UPDATE links SET status=? WHERE id=?',(status,lid))
                    return {'ok': True}
            if path == '/snapshot' and method == 'POST':
                device = data.get('device')
                if not isinstance(device,str) or not re.fullmatch(r'[a-zA-Z0-9-]{1,64}',device):
                    raise ApiError(400,'Mã thiết bị không hợp lệ')
                # Snapshot belongs ONLY to the authenticated user; never trust a supplied user ID.
                payload = self.validate_snapshot(data)
                db.execute('''INSERT INTO snapshots VALUES(?,?,?,?) ON CONFLICT(user_id,device)
                 DO UPDATE SET payload=excluded.payload,updated=excluded.updated''',
                 (uid,device,json.dumps(payload,ensure_ascii=False),int(time.time()*1000)))
                return {'ok': True}
            match = re.fullmatch(r'/patients/(\d+)',path)
            if match and method == 'GET':
                patient = int(match[1])
                if uid != patient and not db.execute("SELECT 1 FROM links WHERE patient=? AND relative=? AND status='da_chap_nhan'",(patient,uid)).fetchone():
                    raise ApiError(403,'Chưa được cấp quyền hoặc liên kết đã bị hủy')
                person = db.execute('SELECT * FROM users WHERE id=?',(patient,)).fetchone()
                if not person:
                    raise ApiError(404,'Không tìm thấy người dùng')
                snapshots = db.execute('SELECT device,payload,updated FROM snapshots WHERE user_id=?',(patient,)).fetchall()
                return {'user':self.user(person),'devices':[{'device':r['device'],'updated':r['updated'],**json.loads(r['payload'])} for r in snapshots]}
            raise ApiError(404,'Không tìm thấy chức năng')

    @staticmethod
    def user(row):
        return {'id': row['id'],'email':row['email'],'name':row['name']}

    @staticmethod
    def validate_snapshot(data):
        result = {}
        for name, fields in {
            'history': ('id','medicine','dose','hour','scheduled','status','confirmed'),
            'metrics': ('id','type','value','value2','measured')
        }.items():
            items = data.get(name)
            if not isinstance(items,list) or len(items)>500:
                raise ApiError(400,'Dữ liệu đồng bộ không hợp lệ (tối đa 500 dòng mỗi loại)')
            cleaned=[]
            for item in items:
                if not isinstance(item,dict) or any(k not in item for k in fields):
                    raise ApiError(400,'Bản ghi đồng bộ thiếu trường')
                if any(isinstance(v,(dict,list)) or (isinstance(v,str) and len(v)>500) for v in item.values()):
                    raise ApiError(400,'Giá trị đồng bộ không hợp lệ')
                if any(isinstance(v,float) and not math.isfinite(v) for v in item.values()):
                    raise ApiError(400,'Số đo không hợp lệ')
                if type(item['id']) is not int:
                    raise ApiError(400,'Mã bản ghi không hợp lệ')
                if name == 'history':
                    if any(not isinstance(item[k],str) for k in ('medicine','dose','hour')) or (item['confirmed'] is not None and type(item['confirmed']) is not int):
                        raise ApiError(400,'Chi tiết lịch sử không hợp lệ')
                    if item['status'] not in ('da_uong','bo_qua','bo_lo') or type(item['scheduled']) is not int:
                        raise ApiError(400,'Lịch sử không hợp lệ')
                else:
                    if item['value2'] is not None and type(item['value2']) not in (int,float):
                        raise ApiError(400,'Chỉ số phụ không hợp lệ')
                    if item['type'] not in ('huyet_ap','duong_huyet','can_nang','nhip_tim') or type(item['measured']) is not int or type(item['value']) not in (int,float):
                        raise ApiError(400,'Chỉ số không hợp lệ')
                cleaned.append({k:item[k] for k in fields})
            result[name]=cleaned
        return result

class Handler(BaseHTTPRequestHandler):
    server_version = 'MedMinderLAN/1'
    def log_message(self, format, *args):
        # Do not log authorization, body, emails or health records.
        pass
    def do_GET(self): self.dispatch()
    def do_POST(self): self.dispatch()
    def do_DELETE(self): self.dispatch()
    def dispatch(self):
        self.connection.settimeout(15)
        try:
            length = int(self.headers.get('Content-Length','0'))
            if length<0 or length>2_000_000:
                raise ApiError(413,'Yêu cầu quá lớn')
            body = json.loads(self.rfile.read(length).decode('utf-8')) if length else {}
            if not isinstance(body,dict):
                raise ApiError(400,'Nội dung phải là JSON object')
            token = self.headers.get('Authorization','').removeprefix('Bearer ')
            result = self.server.api.handle(self.command,self.path,body,token)
            status = 200
        except ApiError as exc:
            status,result = exc.status,{'error':exc.message}
        except (ValueError,UnicodeError):
            status,result = 400,{'error':'Yêu cầu không hợp lệ'}
        except Exception:
            status,result = 500,{'error':'Lỗi máy chủ; vui lòng thử lại'}
        encoded = json.dumps(result,ensure_ascii=False,allow_nan=False).encode()
        self.send_response(status)
        self.send_header('Content-Type','application/json; charset=utf-8')
        self.send_header('Content-Length',str(len(encoded)))
        self.send_header('Cache-Control','no-store')
        self.end_headers()
        self.wfile.write(encoded)

def make_server(host,port,database):
    server=ThreadingHTTPServer((host,port),Handler)
    server.api=Api(database)
    return server

if __name__=='__main__':
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--host',default='0.0.0.0')
    parser.add_argument('--port',type=int,default=8080)
    parser.add_argument('--db',default=str(Path(__file__).with_name('medminder.db')))
    parser.add_argument('--cert')
    parser.add_argument('--key')
    args=parser.parse_args()
    if bool(args.cert)!=bool(args.key): parser.error('--cert và --key phải dùng cùng nhau')
    server=make_server(args.host,args.port,args.db)
    scheme='http'
    if args.cert:
        context=ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
        context.load_cert_chain(args.cert,args.key)
        server.socket=context.wrap_socket(server.socket,server_side=True)
        scheme='https'
    print(f'MedMinder LAN đang chạy tại {scheme}://<IPv4-laptop>:{args.port}',flush=True)
    if scheme=='http': print('Bản thử nghiệm HTTP: chỉ dùng dữ liệu giả trên Wi-Fi tin cậy. Dữ liệu chưa được mã hóa khi truyền.',flush=True)
    print('Trên Windows: chạy ipconfig để lấy IPv4. Giữ cửa sổ này mở. Ctrl+C để dừng.',flush=True)
    try: server.serve_forever()
    except KeyboardInterrupt: pass
    finally: server.server_close()
