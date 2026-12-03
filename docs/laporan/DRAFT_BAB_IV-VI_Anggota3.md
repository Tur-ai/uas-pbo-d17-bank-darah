# DRAFT BAB IV (GUI/integrasi) – BAB VI (Anggota 3)

> Draft untuk disalin ke `01_Laporan_Project_D17.docx`. Nomor subbab/tabel/gambar
> mengikuti susunan akhir; **[SAMAKAN]** dengan `DRAFT_BAB_I-II_Anggota1.md` dan
> `DRAFT_BAB_III-IV_Anggota2.md`. Hasil pengujian pada draft ini berasal dari
> eksekusi nyata di lingkungan pengembangan (lihat `../HASIL_PENGUJIAN.md`);
> kelompok wajib menjalankan ulang pada JDK/MySQL kelompok sebelum finalisasi.

## BAB IV IMPLEMENTASI (bagian GUI dan integrasi)

### 4.x Antarmuka grafis (Swing)

Aplikasi menggunakan Java Swing dengan main class `ui.Main` dan jendela utama
`ui.MainFrame` berisi lima tab sesuai kontrak kelompok:

| Tab | Kelas | Isi dan aksi |
| --- | --- | --- |
| Dashboard | `ui.PanelDashboard` | Kartu ringkasan (pendonor, jadwal aktif, stok, antrean, riwayat), tabel peringatan kedaluwarsa dan segera kedaluwarsa (<=7 hari), kepala antrean, ringkasan aturan simpan |
| Pendonor & Jadwal | `ui.PanelPendonor` | Tabel pendonor dan jadwal; dialog daftar/ubah pendonor, buat jadwal, terima donasi (skrining dijalankan service) |
| Inventaris | `ui.PanelInventaris` | Tabel stok dengan filter kata kunci/jenis/golongan/rhesus/hanya-layak; pewarnaan baris kedaluwarsa/segera/karantina; dialog ubah kondisi (suhu, agitasi, karantina); info aturan simpan |
| Permintaan & Distribusi | `ui.PanelPermintaan` | Tabel RS, antrean terurut prioritas, seluruh permintaan; dialog daftar RS, ajukan permintaan, batalkan (hanya MENUNGGU), konfirmasi dan proses distribusi kepala antrean |
| Riwayat | `ui.PanelRiwayat` | Master-detail distribusi dan kantong yang dikeluarkan (urutan FEFO) |

Prinsip integrasi yang dipatuhi:

1. Semua perubahan data memanggil API `BankDarahService` (lihat `../KONTRAK_INTEGRASI.md`);
   GUI tidak menghitung prioritas, FEFO, atau kelayakan sendiri. Kelayakan untuk filter
   diperoleh dari `cariStok(..., hanyaLayak)`; kepala antrean dari `lihatBerikutnya()`;
   distribusi selalu `prosesDistribusi()` apa pun urutan baris tabel.
2. Tabel diisi dari `getSnapshot()` (salinan dalam); perubahan pada salinan tidak
   memengaruhi keadaan aktif (dibuktikan skenario I02).
3. Setiap exception bisnis/I/O ditangkap terpusat (`UiUtil.jalankanAksi`) dan pesannya
   ditampilkan apa adanya melalui dialog, sehingga pesan penolakan tetap informatif
   (contoh: stok kurang menyebutkan jumlah diminta vs layak).
4. Setelah aksi berhasil seluruh tab dimuat ulang dari satu snapshot yang sama
   (`MainFrame.muatUlangSemua`) agar antar-tab konsisten.
5. Identitas darah kantong pada penerimaan donasi diambil dari pendonor jadwal
   (kolom terkunci), sehingga petugas tidak dapat mengetik golongan yang berbeda.

### 4.x Integrasi penyimpanan MySQL

Penyimpanan bawaan aplikasi adalah basis data MySQL melalui JDBC
(`storage.MySqlStorage`, driver MySQL Connector/J 8.0.33 pada `lib/`).
Konfigurasi dibaca `storage.KoneksiDb` (variabel lingkungan `DB_*`, lalu
`db.properties`, lalu bawaan `localhost:3306/bank_darah_d17`). Mode berkas
(`SerialisasiStorage`) tetap tersedia melalui `--file` untuk penggunaan luring.

Skema relasional (dibuat otomatis saat simpan pertama; referensi `sql/schema.sql`):

| Tabel | Isi | Kunci/relasi |
| --- | --- | --- |
| pendonor | identitas, lahir, berat, gol/rh, donasi terakhir | PK id |
| jadwal_donor | jadwal dan status selesai | PK id; FK id_donor -> pendonor |
| kantong | jenis, gol/rh, tanggal ambil, suhu, agitasi, status | PK kode; FK id_donor -> pendonor |
| rumah_sakit | identitas RS | PK id |
| permintaan | prioritas, waktu masuk, status, catatan | PK id; FK id_rs -> rumah_sakit |
| item_permintaan | kebutuhan per permintaan + urutan | PK (id_permintaan, urutan); FK -> permintaan |
| distribusi | riwayat distribusi | PK id; FK id_permintaan -> permintaan |
| distribusi_kantong | kantong per distribusi + urutan FEFO | PK (id_distribusi, urutan); FK -> distribusi, kantong |
| meta_bank | penanda inisialisasi, versi skema, counter, waktu simpan | PK kunci |

Integritas transaksi mengikuti pola service: satu `simpan` menjalankan satu
transaksi yang mengganti seluruh isi tabel secara atomik (DELETE anak->induk,
INSERT batch, COMMIT). Kegagalan di tengah transaksi memicu ROLLBACK sehingga
isi basis data dan keadaan aktif tetap (dibuktikan skenario M04 dengan trigger
penolak INSERT). Pemuatan membangun kembali objek model melalui konstruktor dan
metode publik, lalu `BankDarah.pulihkan(...)` merangkai aggregate tanpa
menjalankan ulang validasi bisnis, sehingga data historis kembali apa adanya;
antrean dibentuk ulang hanya dari permintaan MENUNGGU dan counter distribusi
berlanjut dari jumlah riwayat. Urutan item dan urutan FEFO disimpan pada kolom
`urutan` agar hasil muat persis sama (dibuktikan M02/M03).

Seed awal hanya dibentuk bila penanda `meta_bank('inisialisasi','1')` belum ada
(M01). Basis data uji runner (`bank_darah_d17_uji`) terpisah dari basis data
aplikasi. Pencadangan tetap manual (`mysqldump` setelah aplikasi ditutup);
aplikasi tidak menyediakan backup otomatis. **[SAMAKAN]** dengan Tabel 3.1,
bagian 5.5, dan 6.2 pada draft Anggota 2 serta README.

### 4.x Skrip dan runner pengujian

Skrip `run.bat`/`test.bat`/`build.ps1` (Windows) dan `run.sh`/`test.sh` (POSIX)
mengompilasi seluruh sumber dengan `javac --release 17 -encoding UTF-8` ke
`build/classes` lalu menjalankan `ui.Main` atau `test.SistemBankDarahTest`.
Runner menggabungkan uji modul Anggota 1 (`ModelDonorTest.jalankan()`), uji
modul Anggota 2 (`DistribusiStorageTest.jalankan()`), skenario integrasi I01–I06
(berkas temporer), dan skenario MySQL M01–M05 (aktif dengan `--mysql`/`DB_MYSQL=1`,
dilaporkan SKIP bila tidak diaktifkan). Exit code 0 hanya bila seluruh skenario
yang dijalankan lulus; exit code 1 bila ada kegagalan.

## BAB V PENGUJIAN

### 5.x Lingkungan dan metode

Pengujian otomatis dijalankan pada lingkungan pengembangan (rincian lengkap dan
keluaran asli: `../HASIL_PENGUJIAN.md`): OpenJDK 17.0.9 (Temurin), kompilator ECJ
3.33.0 dengan `--release 17` (setara javac pada sandbox tanpa paket JDK), driver
MySQL Connector/J 8.0.33, server MariaDB 10.1.13 (protokol MySQL) pada port 3306,
Debian 12. Tanggal eksekusi 2026-12-03. **[WAJIB]** Kelompok menjalankan ulang
`test.bat --mysql` / `./test.sh --mysql` dengan JDK 17+ dan MySQL kelompok
(mis. XAMPP) lalu mengganti angka dan lingkungan pada bagian ini.

### 5.x Hasil pengujian otomatis

| Kelompok skenario | PASS | FAIL |
| --- | --- | --- |
| Model Anggota 1 (U01–U04, sebagian U13, PBO) | 38 | 0 |
| Service/storage Anggota 2 (U05–U14, NF01, PBO, SEED) | 71 | 0 |
| Integrasi Anggota 3 (I01–I06) | 6 | 0 |
| MySQL Anggota 3 (M01–M05) | 5 | 0 |
| **Total** | **120** | **0** |

Skenario integrasi I01–I06: alur ujung-ke-ujung (daftar→jadwal→terima→ajukan→
distribusi→riwayat), isolasi snapshot, buka ulang aplikasi, pembatalan,
kegagalan distribusi tanpa perubahan keadaan, dan filter stok. Skenario MySQL
M01–M05: seed sekali, simpan-muat seluruh keadaan, distribusi FEFO bertahan
setelah buka ulang (termasuk counter DIST-0002), rollback saat gagal simpan,
dan pemulihan status historis (DIBATALKAN/TERPENUHI beserta catatannya).

Kontrak exit code dibuktikan: dengan server MySQL sengaja tidak dijangkau
(`DB_PORT=3399`), runner melaporkan FAIL M01 dan keluar dengan kode 1.

### 5.x Pengujian GUI

Sandbox pengembangan tanpa display, sehingga uji klik-manual belum dilakukan di
sana. Verifikasi sementara: smoke test headless membangun kelima panel terhadap
service MySQL sungguhan dan memanggil `muatUlang()`; seluruh panel menampilkan
data seed (Dashboard 3 baris peringatan; Pendonor&Jadwal 16; Inventaris 7;
Permintaan&Distribusi 10; Riwayat 1). Checklist uji manual GUI (tujuh butir pada
`../HASIL_PENGUJIAN.md`) wajib dijalankan anggota di komputer ber-display dan
hasilnya dicatat terpisah dari runner otomatis. **[ISI SETELAH UJI MANUAL]**

## BAB VI KESIMPULAN DAN SARAN

### 6.x Kesimpulan

1. Aplikasi Smart Blood Donation and Distribution System D17 berhasil dibangun
   dengan Java 17 dan Swing: lima tab berfungsi melalui satu layanan
   (`BankDarahService`) dengan aturan prioritas, FEFO, kompatibilitas, skrining
   donor, dan pembatalan sesuai acuan tugas.
2. Integrasi penyimpanan langsung ke MySQL berhasil: sembilan tabel relasional
   dengan kunci asing, transaksi atomik (rollback saat gagal), pemulihan keadaan
   historis tanpa validasi ulang, dan seed sekali; mode berkas tetap tersedia
   sebagai alternatif luring.
3. Runner terpadu menjalankan 120 pemeriksaan otomatis (0 gagal) pada lingkungan
   pengembangan, termasuk 11 skenario integrasi/MySQL; exit code kegagalan
   terbukti bekerja. Hasil final menunggu eksekusi ulang pada lingkungan
   kelompok dan uji manual GUI. **[SESUAIKAN SETELAH UJI KELOMPOK]**
4. Pembagian kerja tiga anggota berjalan dengan kontrak integrasi tertulis;
   perubahan lintas pemilik (pabrik `BankDarah.pulihkan`) dicatat pada
   `KONTRAK_INTEGRASI.md` untuk direview.

### 6.x Saran

1. Tambahkan backup otomatis terjadwal (mysqldump) dan uji pemulihannya; saat ini
   backup masih manual sesuai lingkup dasar.
2. Perluas pengujian GUI otomatis (mis. AssertJ-Swing) dan uji beban JDBC untuk
   data besar; strategi snapshot penuh per simpan cocok untuk skala tugas, namun
   untuk data besar dapat diganti perubahan inkremental per tabel.
3. Tambahkan autentikasi petugas dan audit trail perubahan pada basis data.
4. Siapkan migrasi skema bernomor (tabel `meta_bank` sudah menyimpan versi skema)
   bila struktur tabel berubah pada versi berikutnya.
