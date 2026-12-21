-- MedMinder: CSDL tren dien thoai (SQLite/Room, version 3), theo data/entity
PRAGMA foreign_keys = ON;

CREATE TABLE VaiTro (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  tenVaiTro TEXT NOT NULL,
  moTa TEXT
);

CREATE TABLE NguoiDung (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  hoTen TEXT NOT NULL,
  email TEXT NOT NULL,
  matKhau TEXT NOT NULL,
  vaiTroId INTEGER NOT NULL,
  ngayTao INTEGER NOT NULL,
  biKhoa INTEGER NOT NULL,
  FOREIGN KEY (vaiTroId) REFERENCES VaiTro(id) ON DELETE RESTRICT
);
CREATE INDEX index_NguoiDung_vaiTroId ON NguoiDung (vaiTroId);
CREATE UNIQUE INDEX index_NguoiDung_email ON NguoiDung (email);

CREATE TABLE LienKetNguoiThan (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  nguoiDungId INTEGER NOT NULL,
  nguoiThanId INTEGER NOT NULL,
  trangThai TEXT NOT NULL,
  ngayTao INTEGER NOT NULL,
  FOREIGN KEY (nguoiDungId) REFERENCES NguoiDung(id) ON DELETE CASCADE,
  FOREIGN KEY (nguoiThanId) REFERENCES NguoiDung(id) ON DELETE CASCADE
);
CREATE UNIQUE INDEX index_LienKetNguoiThan_nguoiDungId_nguoiThanId ON LienKetNguoiThan (nguoiDungId, nguoiThanId);
CREATE INDEX index_LienKetNguoiThan_nguoiThanId ON LienKetNguoiThan (nguoiThanId);

CREATE TABLE Thuoc (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  nguoiDungId INTEGER NOT NULL,
  tenThuoc TEXT NOT NULL,
  lieuLuong TEXT NOT NULL,
  ghiChu TEXT,
  FOREIGN KEY (nguoiDungId) REFERENCES NguoiDung(id) ON DELETE CASCADE
);
CREATE INDEX index_Thuoc_nguoiDungId ON Thuoc (nguoiDungId);

CREATE TABLE LichUongThuoc (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  thuocId INTEGER NOT NULL,
  gio TEXT NOT NULL,
  cacNgayTrongTuan TEXT NOT NULL,
  ngayBatDau INTEGER NOT NULL,
  ngayKetThuc INTEGER,
  trangThaiKichHoat INTEGER NOT NULL,
  FOREIGN KEY (thuocId) REFERENCES Thuoc(id) ON DELETE CASCADE
);
CREATE INDEX index_LichUongThuoc_thuocId ON LichUongThuoc (thuocId);

CREATE TABLE LichSuUong (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  lichUongId INTEGER NOT NULL,
  thoiGianHen INTEGER NOT NULL,
  trangThai TEXT NOT NULL,
  thoiGianXacNhan INTEGER,
  FOREIGN KEY (lichUongId) REFERENCES LichUongThuoc(id) ON DELETE CASCADE
);
CREATE INDEX index_LichSuUong_lichUongId ON LichSuUong (lichUongId);
CREATE INDEX index_LichSuUong_thoiGianHen ON LichSuUong (thoiGianHen);

CREATE TABLE ChiSoSucKhoe (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  nguoiDungId INTEGER NOT NULL,
  loaiChiSo TEXT NOT NULL,
  giaTri REAL NOT NULL,
  giaTri2 REAL,
  thoiGianDo INTEGER NOT NULL,
  FOREIGN KEY (nguoiDungId) REFERENCES NguoiDung(id) ON DELETE CASCADE
);
CREATE INDEX index_ChiSoSucKhoe_nguoiDungId ON ChiSoSucKhoe (nguoiDungId);
CREATE INDEX index_ChiSoSucKhoe_loaiChiSo ON ChiSoSucKhoe (loaiChiSo);

CREATE TABLE NguongCanhBao (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  nguoiDungId INTEGER NOT NULL,
  loaiChiSo TEXT NOT NULL,
  mucTieuMin REAL,
  mucTieuMax REAL,
  ghiChu TEXT,
  ngayCapNhat INTEGER NOT NULL,
  FOREIGN KEY (nguoiDungId) REFERENCES NguoiDung(id) ON DELETE CASCADE
);
CREATE UNIQUE INDEX index_NguongCanhBao_nguoiDungId_loaiChiSo ON NguongCanhBao (nguoiDungId, loaiChiSo);

CREATE TABLE ThongBao (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  nguoiNhanId INTEGER NOT NULL,
  noiDung TEXT NOT NULL,
  loaiThongBao TEXT NOT NULL,
  thoiGianGui INTEGER NOT NULL,
  daXem INTEGER NOT NULL,
  FOREIGN KEY (nguoiNhanId) REFERENCES NguoiDung(id) ON DELETE CASCADE
);
CREATE INDEX index_ThongBao_nguoiNhanId ON ThongBao (nguoiNhanId);

CREATE TABLE CauHinhNhac (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  nguoiDungId INTEGER NOT NULL,
  thoiGianNhacLai INTEGER NOT NULL,
  amThanh TEXT NOT NULL,
  rung INTEGER NOT NULL,
  guiCanhBaoNguoiThan INTEGER NOT NULL,
  FOREIGN KEY (nguoiDungId) REFERENCES NguoiDung(id) ON DELETE CASCADE
);
CREATE UNIQUE INDEX index_CauHinhNhac_nguoiDungId ON CauHinhNhac (nguoiDungId);

CREATE TABLE CauHinhHeThong (
  id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
  khoaCauHinh TEXT NOT NULL,
  giaTri TEXT NOT NULL,
  moTa TEXT,
  apDungChoVaiTroId INTEGER,
  ngayCapNhat INTEGER NOT NULL,
  FOREIGN KEY (apDungChoVaiTroId) REFERENCES VaiTro(id) ON DELETE SET NULL
);
CREATE UNIQUE INDEX index_CauHinhHeThong_khoaCauHinh ON CauHinhHeThong (khoaCauHinh);
CREATE INDEX index_CauHinhHeThong_apDungChoVaiTroId ON CauHinhHeThong (apDungChoVaiTroId);
