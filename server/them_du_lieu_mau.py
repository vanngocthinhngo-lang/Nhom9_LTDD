"""Thêm dữ liệu giả cho đúng 2 tài khoản có sẵn, không đổi mật khẩu hay liên kết."""
import argparse
import json
import sqlite3
from datetime import datetime, timedelta, timezone
from pathlib import Path
from server import Api

VN = timezone(timedelta(hours=7))
DEVICE = 'MAU-THUOC-SUCKHOE'
MEDICINES = {
    'thang1@gmail.com': [
        'Paracetamol', 'Vitamin C', 'Vitamin D3', 'Vitamin B1', 'Vitamin B6',
        'Vitamin B12', 'Calci', 'Kẽm', 'Magnesi', 'Oresol',
    ],
    'thang@gmail.com': [
        'Paracetamol', 'Vitamin C', 'Vitamin D3', 'Vitamin B complex', 'Calci',
        'Kẽm', 'Magnesi', 'Loratadin', 'Cetirizin', 'Simethicon',
    ],
}


def millis(day, hour):
    h, m = map(int, hour.split(':'))
    return int(datetime(day.year, day.month, day.day, h, m, tzinfo=VN).timestamp() * 1000)


def make_payload(email, end_day):
    """Số liệu được dựng cho giao diện, không mô tả một phác đồ điều trị."""
    names = MEDICINES[email]
    offset = list(MEDICINES).index(email)
    hours = ['07:00', '07:30', '08:00', '08:30', '09:00',
             '12:00', '13:00', '17:30', '18:30', '20:00']
    forms = ['1 viên', '1 viên', '1 viên', '1 viên', '1 viên',
             '1 viên', '1 viên', '1 viên', '1 viên', '1 gói' if offset == 0 else '1 viên']
    history = []
    for day_index in range(7):
        day = end_day - timedelta(days=6-day_index)
        for med_index, name in enumerate(names):
            scheduled = millis(day, hours[med_index])
            mode = (day_index * 10 + med_index + offset * 3) % 12
            status = 'bo_lo' if mode == 0 else 'bo_qua' if mode == 1 else 'da_uong'
            history.append({
                'id': len(history) + 1,
                'medicine': name,
                'dose': forms[med_index],
                'hour': hours[med_index],
                'scheduled': scheduled,
                'status': status,
                'confirmed': None if status == 'bo_lo' else scheduled + (5 + med_index) * 60_000,
            })
    metrics = []
    for day_index in range(10):
        day = end_day - timedelta(days=9-day_index)
        values = [
            ('huyet_ap', 116 + offset*5 + [0, 3, -2, 5, 1, -1, 4, 2, -3, 0][day_index],
             76 + offset*2 + day_index % 4),
            ('duong_huyet', round(5.0 + offset*0.2 + (day_index % 5)*0.1, 1), None),
            ('can_nang', round(64.0 + offset*7 - day_index*0.1, 1), None),
            ('nhip_tim', 70 + offset*4 + [0, 3, 1, -2, 5, 2, -1, 4, 1, 0][day_index], None),
        ]
        for kind, value, value2 in values:
            metrics.append({'id': len(metrics)+1, 'type': kind, 'value': value,
                            'value2': value2, 'measured': millis(day, '06:30')})
    history.sort(key=lambda row: row['scheduled'], reverse=True)
    metrics.sort(key=lambda row: row['measured'], reverse=True)
    return Api.validate_snapshot({'history': history, 'metrics': metrics})


def seed(database, end_day=None):
    database = Path(database).resolve()
    if not database.is_file():
        raise ValueError('Không thấy medminder.db. Hãy đặt script trong thư mục server cũ.')
    end_day = end_day or (datetime.now(VN).date() - timedelta(days=1))
    with sqlite3.connect(database, timeout=15) as db:
        db.row_factory = sqlite3.Row
        users = []
        for email in MEDICINES:
            row = db.execute('SELECT id,email FROM users WHERE email=?', (email,)).fetchone()
            if row is None:
                raise ValueError('Thiếu tài khoản có sẵn: ' + email + '. Không thay đổi dữ liệu.')
            users.append(dict(row))
        backup = database.with_name('medminder.truoc-du-lieu-mau.db')
        if not backup.exists():
            # SQLite backup bao gồm cả dữ liệu trong WAL; không sao chép mỗi file .db.
            with sqlite3.connect(backup) as target:
                db.backup(target)
        updated = int(datetime.now(VN).timestamp() * 1000)
        report = []
        with db:
            for user in users:
                payload = make_payload(user['email'], end_day)
                db.execute('''INSERT INTO snapshots(user_id,device,payload,updated) VALUES(?,?,?,?)
                    ON CONFLICT(user_id,device) DO UPDATE SET payload=excluded.payload,updated=excluded.updated''',
                    (user['id'], DEVICE, json.dumps(payload, ensure_ascii=False), updated))
                report.append({'email': user['email'], 'thuoc': 10,
                               'lich_su': len(payload['history']), 'chi_so': len(payload['metrics'])})
        db.execute('PRAGMA wal_checkpoint(TRUNCATE)')
    return report


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--db', default=str(Path(__file__).with_name('medminder.db')))
    args = parser.parse_args()
    try:
        for row in seed(args.db):
            print('{email}: {thuoc} loại thuốc mẫu, {lich_su} lịch sử, {chi_so} lần đo.'.format(**row))
        print('Đã thêm dữ liệu mẫu. Tài khoản, mật khẩu và dữ liệu điện thoại được giữ nguyên.')
        print('Xem qua Người thân qua Wi-Fi sau khi gửi lời mời và chấp nhận trên máy còn lại.')
    except (ValueError, sqlite3.Error) as error:
        print('Không thể thêm dữ liệu:', error)
        raise SystemExit(1)
