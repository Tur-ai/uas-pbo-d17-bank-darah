-- =====================================================================
-- Referensi skema relasional BankDarah di MySQL.
-- PENTING: aplikasi (storage.MySqlStorage) membuat tabel-tabel ini otomatis
-- dengan CREATE TABLE IF NOT EXISTS saat penyimpanan pertama. Berkas ini
-- dokumentasi struktur; tidak wajib dijalankan manual.
--
-- Pola simpan: satu transaksi mengganti seluruh isi tabel (snapshot penuh),
-- di-rollback bila gagal. Kunci asing menjaga integritas referensi.
-- =====================================================================

CREATE TABLE IF NOT EXISTS meta_bank (
  kunci VARCHAR(50) PRIMARY KEY,
  nilai VARCHAR(255) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS pendonor (
  id VARCHAR(30) PRIMARY KEY,
  nama VARCHAR(100) NOT NULL,
  tanggal_lahir DATE NOT NULL,
  berat DOUBLE NOT NULL,
  golongan VARCHAR(5) NOT NULL,
  rhesus VARCHAR(10) NOT NULL,
  donasi_terakhir DATE NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS rumah_sakit (
  id VARCHAR(30) PRIMARY KEY,
  nama VARCHAR(100) NOT NULL,
  alamat VARCHAR(200) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS jadwal_donor (
  id VARCHAR(30) PRIMARY KEY,
  id_donor VARCHAR(30) NOT NULL,
  waktu DATETIME NOT NULL,
  lokasi VARCHAR(150) NOT NULL,
  selesai TINYINT(1) NOT NULL DEFAULT 0,
  CONSTRAINT fk_jadwal_donor FOREIGN KEY (id_donor) REFERENCES pendonor(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS kantong (
  kode VARCHAR(30) PRIMARY KEY,
  id_donor VARCHAR(30) NOT NULL,
  jenis VARCHAR(15) NOT NULL,          -- WHOLE_BLOOD / TROMBOSIT / PLASMA
  golongan VARCHAR(5) NOT NULL,       -- O / A / B / AB
  rhesus VARCHAR(10) NOT NULL,        -- POSITIF / NEGATIF
  tanggal_ambil DATE NOT NULL,
  suhu DOUBLE NOT NULL,
  agitasi TINYINT(1) NOT NULL DEFAULT 0,
  status VARCHAR(15) NOT NULL,        -- TERSEDIA / KARANTINA / TERDISTRIBUSI
  CONSTRAINT fk_kantong_donor FOREIGN KEY (id_donor) REFERENCES pendonor(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS permintaan (
  id VARCHAR(30) PRIMARY KEY,
  id_rs VARCHAR(30) NOT NULL,
  prioritas VARCHAR(20) NOT NULL,     -- DARURAT_KRITIS / MENDESAK / REGULER
  waktu_masuk DATETIME NOT NULL,
  status VARCHAR(15) NOT NULL,        -- MENUNGGU / TERPENUHI / DIBATALKAN
  catatan_status VARCHAR(255) NOT NULL,
  CONSTRAINT fk_permintaan_rs FOREIGN KEY (id_rs) REFERENCES rumah_sakit(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Composition: item milik permintaan, urutan item dipertahankan.
CREATE TABLE IF NOT EXISTS item_permintaan (
  id_permintaan VARCHAR(30) NOT NULL,
  urutan INT NOT NULL,
  jenis VARCHAR(15) NOT NULL,
  golongan VARCHAR(5) NOT NULL,
  rhesus VARCHAR(10) NOT NULL,
  jumlah INT NOT NULL,
  PRIMARY KEY (id_permintaan, urutan),
  CONSTRAINT fk_item_permintaan FOREIGN KEY (id_permintaan) REFERENCES permintaan(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS distribusi (
  id VARCHAR(30) PRIMARY KEY,
  id_permintaan VARCHAR(30) NOT NULL,
  waktu DATETIME NOT NULL,
  CONSTRAINT fk_distribusi_permintaan FOREIGN KEY (id_permintaan) REFERENCES permintaan(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- urutan menyimpan urutan pemilihan FEFO saat distribusi terjadi.
CREATE TABLE IF NOT EXISTS distribusi_kantong (
  id_distribusi VARCHAR(30) NOT NULL,
  urutan INT NOT NULL,
  kode_kantong VARCHAR(30) NOT NULL,
  PRIMARY KEY (id_distribusi, urutan),
  CONSTRAINT fk_dk_distribusi FOREIGN KEY (id_distribusi) REFERENCES distribusi(id),
  CONSTRAINT fk_dk_kantong FOREIGN KEY (kode_kantong) REFERENCES kantong(kode)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Isi meta_bank setelah simpan pertama:
--   inisialisasi      = '1'   (penanda seed sudah dibentuk / ada data)
--   versi_skema       = '1'
--   counter_distribusi= jumlah riwayat (penomoran DIST-xxxx berlanjut)
--   terakhir_simpan   = stempel waktu penyimpanan terakhir
