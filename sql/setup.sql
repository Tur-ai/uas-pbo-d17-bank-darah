-- =====================================================================
-- Setup basis data MySQL untuk Smart Blood Donation & Distribution D17
-- Jalankan SEKALI sebagai root, misalnya:
--   mysql -u root -p < sql/setup.sql
-- atau tempel di phpMyAdmin (XAMPP) lalu jalankan.
--
-- Aplikasi membuat tabelnya sendiri saat pertama kali menyimpan
-- (lihat sql/schema.sql untuk referensi struktur).
-- bank_darah_d17_uji dipakai runner pengujian (test.SistemBankDarahTest --mysql)
-- dan tidak menyentuh data aplikasi.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS bank_darah_d17
  CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
CREATE DATABASE IF NOT EXISTS bank_darah_d17_uji
  CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

CREATE USER IF NOT EXISTS 'bankdarah'@'localhost' IDENTIFIED BY 'bankdarah123';
CREATE USER IF NOT EXISTS 'bankdarah'@'127.0.0.1' IDENTIFIED BY 'bankdarah123';
CREATE USER IF NOT EXISTS 'bankdarah'@'::1' IDENTIFIED BY 'bankdarah123';

GRANT ALL PRIVILEGES ON bank_darah_d17.* TO 'bankdarah'@'localhost';
GRANT ALL PRIVILEGES ON bank_darah_d17.* TO 'bankdarah'@'127.0.0.1';
GRANT ALL PRIVILEGES ON bank_darah_d17.* TO 'bankdarah'@'::1';
GRANT ALL PRIVILEGES ON bank_darah_d17_uji.* TO 'bankdarah'@'localhost';
GRANT ALL PRIVILEGES ON bank_darah_d17_uji.* TO 'bankdarah'@'127.0.0.1';
GRANT ALL PRIVILEGES ON bank_darah_d17_uji.* TO 'bankdarah'@'::1';

FLUSH PRIVILEGES;

-- Bila server MySQL memakai kata sandi root/konfigurasi lain, sesuaikan
-- db.properties (db.host, db.port, db.user, db.password) atau variabel
-- lingkungan DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD.
