# Hasil pengujian aktual D17

Berkas ini mencatat hasil eksekusi nyata runner `test.SistemBankDarahTest`
beserta lingkungan ujinya, sesuai rencana pada [RENCANA_PENGUJIAN.md](RENCANA_PENGUJIAN.md).
Hasil di bawah berasal dari eksekusi pada sandbox pengembangan (bukan klaim rencana);
**kelompok wajib menjalankan ulang pada komputer kelompok dengan JDK kelompok**
sebelum menyalinnya ke laporan final (BAB V).

## Lingkungan uji

| Butir | Nilai |
| --- | --- |
| Tanggal eksekusi | 2026-12-03 (UTC) |
| Runtime Java | OpenJDK 17.0.9 (Temurin-17.0.9+9, distribusi jlink `jdk4py`) |
| Kompilator | Eclipse Compiler for Java (ECJ) 3.33.0, flag `--release 17 -encoding UTF-8` |
| Driver JDBC | MySQL Connector/J 8.0.33 (`lib/mysql-connector-j-8.0.33.jar`) |
| Server basis data | MariaDB 10.1.13 (kompatibel protokol MySQL), TCP 3306, utf8mb4 |
| Basis data aplikasi | `bank_darah_d17` (user `bankdarah`) |
| Basis data uji | `bank_darah_d17_uji` (dibersihkan tiap skenario; data aplikasi tidak disentuh) |
| OS | Debian GNU/Linux 12 (bookworm), x86_64 |

Catatan lingkungan: sandbox tidak menyediakan paket `javac`/server MySQL dari
repository OS, sehingga kompilasi memakai ECJ (pengganti javac yang menghasilkan
bytecode Java 17 setara) dan server memakai biner MariaDB 10.1.13. Perilaku JDBC
yang diuji adalah protokol MySQL yang sama dengan MySQL 5.7/8.x. Pada komputer
kelompok, gunakan `javac`/`java` JDK 17+ dan MySQL/XAMPP biasa melalui skrip
`run.bat`/`test.bat` (Windows) atau `run.sh`/`test.sh` (POSIX).

## Perintah yang dijalankan

```sh
# Kompilasi seluruh sumber (setara javac --release 17 -encoding UTF-8)
java -jar ecj.jar --release 17 -encoding UTF-8 \
  -cp lib/mysql-connector-j-8.0.33.jar -d build/classes $(find src -name '*.java')

# Runner lengkap (inti + MySQL)
java -cp build/classes:lib/mysql-connector-j-8.0.33.jar test.SistemBankDarahTest --mysql
# exit code: 0

# Runner inti saja (tanpa MySQL; skenario MySQL dilaporkan SKIP)
java -cp build/classes:lib/mysql-connector-j-8.0.33.jar test.SistemBankDarahTest
# exit code: 0

# Uji kontrak exit code kegagalan: server MySQL sengaja tidak dijangkau (DB_PORT=3399)
DB_PORT=3399 java -cp build/classes:lib/mysql-connector-j-8.0.33.jar test.SistemBankDarahTest --mysql
# exit code: 1 (FAIL M01: Communications link failure; HASIL: GAGAL)
```

## Rekap

| Kelompok skenario | PASS | FAIL |
| --- | --- | --- |
| Model Anggota 1 (U01-U04, sebagian U13, PBO) | 38 | 0 |
| Service/storage Anggota 2 (U05-U14, NF01, PBO, SEED) | 71 | 0 |
| Integrasi Anggota 3 (I01-I06, berkas temporer) | 6 | 0 |
| MySQL Anggota 3 (M01-M05, basis data uji) | 5 | 0 |
| **Total** | **120** | **0** |

Jumlah skenario otomatis terintegrasi (I01-I06 + M01-M05 = 11, ditambah seluruh
kasus modul U01-U14/NF01 yang dipanggil runner) melampaui syarat minimal 12 skenario.
Exit code runner: 0 bila semua lulus, 1 bila ada kegagalan (sudah dibuktikan dengan
skenario server MySQL dimatikan).

## Keluaran runner asli (lengkap, --mysql)

```text
=== Runner SistemBankDarahTest (D17) ===
Java: 17.0.9 | Waktu: 2026-12-03T07:00:53.464067910

--- Modul Anggota 1: model donor/komponen ---
PASS U01 WB kedaluwarsa = ambil + 35 hari
PASS U01 WB layak sehari sebelum kedaluwarsa
PASS U01 WB tidak layak tepat pada kedaluwarsa (eksklusif)
PASS U01 WB tidak layak sebelum tanggal ambil
PASS U01 WB suhu 2.0
PASS U01 WB suhu 6.0
PASS U01 WB suhu 1.9
PASS U01 WB suhu 6.1
PASS U02 Trombosit kedaluwarsa = ambil + 5 hari
PASS U02 Trombosit layak hari ke-4
PASS U02 Trombosit tidak layak hari ke-5
PASS U02 Trombosit tidak layak saat agitasi mati
PASS U02 Trombosit layak lagi saat agitasi aktif
PASS U02 Trombosit suhu 20.0
PASS U02 Trombosit suhu 24.0
PASS U02 Trombosit suhu 19.9
PASS U02 Trombosit suhu 24.1
PASS U03 Plasma kedaluwarsa = ambil + 365 hari
PASS U03 Plasma layak hari ke-364
PASS U03 Plasma tidak layak hari ke-365
PASS U03 Plasma suhu -30.0
PASS U03 Plasma suhu -18.0
PASS U03 Plasma suhu -30.1
PASS U03 Plasma suhu -17.9
PASS U04 usia 17 diterima
PASS U04 usia 16 ditolak
PASS U04 usia 60 diterima
PASS U04 usia 61 ditolak
PASS U04 berat 45 diterima
PASS U04 berat 44.9 ditolak
PASS U04 jeda 60 hari diterima
PASS U04 jeda 59 hari ditolak
PASS U04 belum pernah donor diterima
PASS U04 pesan exception menjelaskan alasan
PASS U13 jadwal tidak dapat diselesaikan dua kali
PASS PBO polimorfisme: tiga komponen, tiga tanggal kedaluwarsa berbeda
PASS U13 kantong terdistribusi tidak dapat dikeluarkan lagi
PASS PBO kantong karantina tidak layak distribusi
Model: 38 PASS, 0 FAIL

--- Modul Anggota 2: service, distribusi, storage ---
PASS U05 urgensi, waktu, lalu ID mengurutkan antrean
PASS U05 kepala antrean adalah permintaan paling mendesak
PASS U05 urgensi dan waktu sama diurutkan menurut ID
PASS U06 FEFO memilih kedaluwarsa terdekat di antara stok layak
PASS U06 kantong kedaluwarsa tidak dipilih dan tetap TERSEDIA
PASS U06 kantong terpilih menjadi TERDISTRIBUSI dan permintaan TERPENUHI
PASS U06 kantong yang tidak terpilih tetap TERSEDIA
PASS U06 urutan FEFO: kedaluwarsa, tanggal ambil, lalu kode
PASS U07 16 pasangan ABO whole blood sesuai model eritrosit
PASS U07 rhesus donor negatif cocok untuk resipien positif dan negatif
PASS U07 rhesus donor positif hanya cocok untuk resipien positif
PASS U07 kantong O+ dipilih untuk resipien A+
PASS U07 kantong A- dipilih untuk resipien A-
PASS U08 plasma AB cocok untuk semua resipien
PASS U08 plasma O hanya cocok untuk resipien O
PASS U08 plasma A cocok untuk resipien O dan A
PASS U08 trombosit harus identik ABO dan rhesus
PASS U08 jenis berbeda tidak pernah cocok
PASS U08 permintaan plasma tanpa stok plasma ditolak
PASS U08 trombosit O+ tidak dipakai untuk resipien A+
PASS U09 permintaan melebihi stok layak kompatibel ditolak
PASS U09 pesan menjelaskan jumlah diminta dan stok layak
PASS U09 stok, antrean, dan riwayat aktif tetap
PASS U09 kekurangan stok tidak melompati kepala antrean
PASS U10 stok ada tetapi darah tidak cocok ditolak
PASS U10 keadaan aktif tetap saat darah tidak cocok
PASS U10 seluruh stok kompatibel kedaluwarsa ditolak
PASS U10 pesan menjelaskan bahwa stok kedaluwarsa
PASS U10 keadaan aktif tetap saat stok kedaluwarsa
PASS U11 pendonor, jadwal, stok, RS, permintaan, antrean, dan riwayat kembali sama
PASS U11 antrean hasil muat hanya berisi permintaan MENUNGGU
PASS U11 status, catatan, dan item permintaan kembali sama
PASS U11 layanan hasil muat dapat melanjutkan distribusi
PASS U12 gagal simpan melempar PenyimpananException
PASS U12 keadaan aktif tidak berubah saat simpan gagal
PASS U12 perubahan tersimpan setelah penyimpanan pulih
PASS U12 SerialisasiStorage melempar PenyimpananException saat gagal menulis
PASS U12 berkas korup ditolak saat dimuat
PASS U12 berkas korup tidak ditimpa seed
PASS U13 stok bertambah tepat sekali
PASS U13 jadwal selesai dan donasi terakhir tercatat
PASS U13 penerimaan ulang ditolak
PASS U13 stok tidak bertambah setelah penolakan
PASS U13 pendonor tidak layak ditolak dengan PendonorTidakLayakException
PASS U13 jadwal dan stok tetap setelah penolakan skrining
PASS U13 kantong dari donor lain ditolak
PASS U13 golongan kantong tidak sesuai pendonor ditolak
PASS U14 status menjadi DIBATALKAN dan catatan disimpan
PASS U14 permintaan batal keluar dari antrean
PASS U14 pembatalan tidak mengeluarkan kantong
PASS U14 catatan permintaan batal tetap tersimpan
PASS U14 ID permintaan tidak ada ditolak
PASS U14 pembatalan ulang permintaan yang sudah dibatalkan ditolak
PASS U14 pembatalan permintaan yang sudah terpenuhi ditolak
PASS NF01 permintaan multi-item dipenuhi seluruhnya
PASS NF01 pemenuhan parsial ditolak
PASS NF01 tidak ada kantong yang keluar saat satu item kurang
PASS PBO cariStok(kata kunci) mencari kode dan ID pendonor
PASS PBO cariStok(jenis, golongan, rhesus) menyaring dengan tepat
PASS PBO cariStok(..., hanyaLayak) menyaring stok yang layak
PASS PBO snapshot tidak menjadi jalur perubahan keadaan aktif
PASS PBO daftar pada snapshot tidak dapat diubah
PASS PBO permintaan menunjuk rumah sakit yang sama dengan daftar RS
PASS PBO masukan tidak valid menjadi DataTidakValidException
PASS PBO rumah sakit belum terdaftar dan ID ganda ditolak
PASS SEED seed membentuk pendonor, stok, RS, dan permintaan
PASS SEED berkas seed tersimpan
PASS SEED antrean seed terurut menurut prioritas
PASS SEED seed memiliki stok kedaluwarsa dan hampir kedaluwarsa
PASS SEED pembukaan kedua memuat berkas, bukan membentuk seed ulang
PASS SEED distribusi pertama pada seed memenuhi permintaan darurat dengan FEFO
Distribusi/storage: 71 PASS, 0 FAIL

--- Integrasi Anggota 3 (berkas, direktori temporer) ---
PASS I01 Alur ujung-ke-ujung: daftar, jadwal, terima, ajukan, distribusi, riwayat
PASS I02 Snapshot GUI terisolasi dari keadaan aktif service
PASS I03 Buka ulang aplikasi: data tersimpan kembali dan antrean utuh
PASS I04 Pembatalan lewat service: keluar antrean, stok tetap, catatan tersimpan
PASS I05 Gagal distribusi tidak mengubah stok maupun kepala antrean
PASS I06 Filter stok service: jenis/gol/rh/hanyaLayak dan kata kunci
Integrasi: 6 PASS, 0 FAIL

--- Integrasi MySQL Anggota 3 (basis data uji terpisah) ---
PASS M01 MySQL: seed hanya sekali; adaData benar sebelum/sesudah simpan
PASS M02 MySQL: simpan-muat memulihkan seluruh keadaan dan relasi
PASS M03 MySQL: distribusi FEFO tersimpan dan kembali setelah buka ulang
PASS M04 MySQL: gagal simpan di-rollback; keadaan aktif dan basis data tetap
PASS M05 MySQL: pembatalan dan status historis kembali benar saat dimuat
MySQL: 5 PASS, 0 FAIL

=== Rekap: model=0 gagal, service/storage=0 gagal, integrasi+MySQL=0 gagal; total skenario PASS=11 ===
HASIL: SEMUA LULUS
```

## Keluaran runner inti (tanpa --mysql) pada mesin yang sama

```text
=== Runner SistemBankDarahTest (D17) ===
Java: 17.0.9 | Waktu: 2026-12-03T07:00:54.994075036

--- Modul Anggota 1: model donor/komponen ---
PASS U01 WB kedaluwarsa = ambil + 35 hari
PASS U01 WB layak sehari sebelum kedaluwarsa
PASS U01 WB tidak layak tepat pada kedaluwarsa (eksklusif)
PASS U01 WB tidak layak sebelum tanggal ambil
PASS U01 WB suhu 2.0
PASS U01 WB suhu 6.0
PASS U01 WB suhu 1.9
PASS U01 WB suhu 6.1
PASS U02 Trombosit kedaluwarsa = ambil + 5 hari
PASS U02 Trombosit layak hari ke-4
PASS U02 Trombosit tidak layak hari ke-5
PASS U02 Trombosit tidak layak saat agitasi mati
PASS U02 Trombosit layak lagi saat agitasi aktif
PASS U02 Trombosit suhu 20.0
PASS U02 Trombosit suhu 24.0
PASS U02 Trombosit suhu 19.9
PASS U02 Trombosit suhu 24.1
PASS U03 Plasma kedaluwarsa = ambil + 365 hari
PASS U03 Plasma layak hari ke-364
PASS U03 Plasma tidak layak hari ke-365
PASS U03 Plasma suhu -30.0
PASS U03 Plasma suhu -18.0
PASS U03 Plasma suhu -30.1
PASS U03 Plasma suhu -17.9
PASS U04 usia 17 diterima
PASS U04 usia 16 ditolak
PASS U04 usia 60 diterima
PASS U04 usia 61 ditolak
PASS U04 berat 45 diterima
PASS U04 berat 44.9 ditolak
PASS U04 jeda 60 hari diterima
PASS U04 jeda 59 hari ditolak
PASS U04 belum pernah donor diterima
PASS U04 pesan exception menjelaskan alasan
PASS U13 jadwal tidak dapat diselesaikan dua kali
PASS PBO polimorfisme: tiga komponen, tiga tanggal kedaluwarsa berbeda
PASS U13 kantong terdistribusi tidak dapat dikeluarkan lagi
PASS PBO kantong karantina tidak layak distribusi
Model: 38 PASS, 0 FAIL

--- Modul Anggota 2: service, distribusi, storage ---
PASS U05 urgensi, waktu, lalu ID mengurutkan antrean
PASS U05 kepala antrean adalah permintaan paling mendesak
PASS U05 urgensi dan waktu sama diurutkan menurut ID
PASS U06 FEFO memilih kedaluwarsa terdekat di antara stok layak
PASS U06 kantong kedaluwarsa tidak dipilih dan tetap TERSEDIA
PASS U06 kantong terpilih menjadi TERDISTRIBUSI dan permintaan TERPENUHI
PASS U06 kantong yang tidak terpilih tetap TERSEDIA
PASS U06 urutan FEFO: kedaluwarsa, tanggal ambil, lalu kode
PASS U07 16 pasangan ABO whole blood sesuai model eritrosit
PASS U07 rhesus donor negatif cocok untuk resipien positif dan negatif
PASS U07 rhesus donor positif hanya cocok untuk resipien positif
PASS U07 kantong O+ dipilih untuk resipien A+
PASS U07 kantong A- dipilih untuk resipien A-
PASS U08 plasma AB cocok untuk semua resipien
PASS U08 plasma O hanya cocok untuk resipien O
PASS U08 plasma A cocok untuk resipien O dan A
PASS U08 trombosit harus identik ABO dan rhesus
PASS U08 jenis berbeda tidak pernah cocok
PASS U08 permintaan plasma tanpa stok plasma ditolak
PASS U08 trombosit O+ tidak dipakai untuk resipien A+
PASS U09 permintaan melebihi stok layak kompatibel ditolak
PASS U09 pesan menjelaskan jumlah diminta dan stok layak
PASS U09 stok, antrean, dan riwayat aktif tetap
PASS U09 kekurangan stok tidak melompati kepala antrean
PASS U10 stok ada tetapi darah tidak cocok ditolak
PASS U10 keadaan aktif tetap saat darah tidak cocok
PASS U10 seluruh stok kompatibel kedaluwarsa ditolak
PASS U10 pesan menjelaskan bahwa stok kedaluwarsa
PASS U10 keadaan aktif tetap saat stok kedaluwarsa
PASS U11 pendonor, jadwal, stok, RS, permintaan, antrean, dan riwayat kembali sama
PASS U11 antrean hasil muat hanya berisi permintaan MENUNGGU
PASS U11 status, catatan, dan item permintaan kembali sama
PASS U11 layanan hasil muat dapat melanjutkan distribusi
PASS U12 gagal simpan melempar PenyimpananException
PASS U12 keadaan aktif tidak berubah saat simpan gagal
PASS U12 perubahan tersimpan setelah penyimpanan pulih
PASS U12 SerialisasiStorage melempar PenyimpananException saat gagal menulis
PASS U12 berkas korup ditolak saat dimuat
PASS U12 berkas korup tidak ditimpa seed
PASS U13 stok bertambah tepat sekali
PASS U13 jadwal selesai dan donasi terakhir tercatat
PASS U13 penerimaan ulang ditolak
PASS U13 stok tidak bertambah setelah penolakan
PASS U13 pendonor tidak layak ditolak dengan PendonorTidakLayakException
PASS U13 jadwal dan stok tetap setelah penolakan skrining
PASS U13 kantong dari donor lain ditolak
PASS U13 golongan kantong tidak sesuai pendonor ditolak
PASS U14 status menjadi DIBATALKAN dan catatan disimpan
PASS U14 permintaan batal keluar dari antrean
PASS U14 pembatalan tidak mengeluarkan kantong
PASS U14 catatan permintaan batal tetap tersimpan
PASS U14 ID permintaan tidak ada ditolak
PASS U14 pembatalan ulang permintaan yang sudah dibatalkan ditolak
PASS U14 pembatalan permintaan yang sudah terpenuhi ditolak
PASS NF01 permintaan multi-item dipenuhi seluruhnya
PASS NF01 pemenuhan parsial ditolak
PASS NF01 tidak ada kantong yang keluar saat satu item kurang
PASS PBO cariStok(kata kunci) mencari kode dan ID pendonor
PASS PBO cariStok(jenis, golongan, rhesus) menyaring dengan tepat
PASS PBO cariStok(..., hanyaLayak) menyaring stok yang layak
PASS PBO snapshot tidak menjadi jalur perubahan keadaan aktif
PASS PBO daftar pada snapshot tidak dapat diubah
PASS PBO permintaan menunjuk rumah sakit yang sama dengan daftar RS
PASS PBO masukan tidak valid menjadi DataTidakValidException
PASS PBO rumah sakit belum terdaftar dan ID ganda ditolak
PASS SEED seed membentuk pendonor, stok, RS, dan permintaan
PASS SEED berkas seed tersimpan
PASS SEED antrean seed terurut menurut prioritas
PASS SEED seed memiliki stok kedaluwarsa dan hampir kedaluwarsa
PASS SEED pembukaan kedua memuat berkas, bukan membentuk seed ulang
PASS SEED distribusi pertama pada seed memenuhi permintaan darurat dengan FEFO
Distribusi/storage: 71 PASS, 0 FAIL

--- Integrasi Anggota 3 (berkas, direktori temporer) ---
PASS I01 Alur ujung-ke-ujung: daftar, jadwal, terima, ajukan, distribusi, riwayat
PASS I02 Snapshot GUI terisolasi dari keadaan aktif service
PASS I03 Buka ulang aplikasi: data tersimpan kembali dan antrean utuh
PASS I04 Pembatalan lewat service: keluar antrean, stok tetap, catatan tersimpan
PASS I05 Gagal distribusi tidak mengubah stok maupun kepala antrean
PASS I06 Filter stok service: jenis/gol/rh/hanyaLayak dan kata kunci
Integrasi: 6 PASS, 0 FAIL

--- Skenario MySQL dilewati (SKIP): jalankan dengan --mysql atau DB_MYSQL=1 ---

=== Rekap: model=0 gagal, service/storage=0 gagal, integrasi+MySQL=0 gagal; total skenario PASS=6 ===
HASIL: SEMUA LULUS
```

## Verifikasi tambahan GUI (headless) dan isi basis data

Sandbox tidak memiliki display, sehingga uji klik-manual GUI belum dilakukan di
sini. Sebagai pengganti sementara, kelima panel GUI dibangun terhadap service
MySQL sungguhan dan `muatUlang()` dipanggil tanpa display (smoke test headless):

```text
Panel Dashboard: muatUlang OK, total baris tabel = 3
Panel Pendonor&Jadwal: muatUlang OK, total baris tabel = 16
Panel Inventaris: muatUlang OK, total baris tabel = 7
Panel Permintaan&Distribusi: muatUlang OK, total baris tabel = 10
Panel Riwayat: muatUlang OK, total baris tabel = 1
SMOKE GUI HEADLESS: OK (data seed MySQL tampil di kelima panel)
```

Isi basis data `bank_darah_d17` setelah bootstrap aplikasi (seed tersimpan langsung
ke MySQL melalui `BankDarahService.buka(MySqlStorage)`):

```text
Tabel: distribusi, distribusi_kantong, item_permintaan, jadwal_donor, kantong,
       meta_bank, pendonor, permintaan, rumah_sakit
  distribusi: 1 baris          distribusi_kantong: 1 baris
  item_permintaan: 4 baris     jadwal_donor: 8 baris
  kantong: 7 baris             meta_bank: 4 baris
  pendonor: 8 baris            permintaan: 4 baris
  rumah_sakit: 3 baris

kantong: K001 WB O+ TERSEDIA; K002 WB A+ TERDISTRIBUSI; K003 WB B- TERSEDIA;
         K004 WB O- TERSEDIA (kedaluwarsa); K005 WB O+ TERSEDIA;
         P001 PLASMA A- TERSEDIA; T001 TROMBOSIT AB+ TERSEDIA
permintaan: REQ-0001 REGULER TERPENUHI; REQ-0002 DARURAT_KRITIS MENUNGGU;
            REQ-0003 MENDESAK MENUNGGU; REQ-0004 REGULER MENUNGGU
distribusi_kantong: (DIST-0001, urutan 0, K002)  -- urutan FEFO ikut tersimpan
```

## Checklist uji manual GUI (wajib dijalankan anggota di komputer ber-display)

Berdasarkan RENCANA_PENGUJIAN bagian "Pemeriksaan manual GUI". Status saat ini:
**belum dijalankan** (sandbox tanpa display); jalankan `run.bat`/`run.sh` lalu centang:

- [ ] Kelima tab terbuka dan menampilkan data sesuai keadaan service.
- [ ] Pendaftaran pendonor, jadwal, penerimaan donasi, filter stok, dan ubah kondisi berjalan lewat dialog.
- [ ] Sorting tabel antrean tidak mengubah kepala antrean service.
- [ ] Tombol pembatalan dan distribusi menghasilkan perubahan yang benar dan pesan sukses.
- [ ] Masukan salah dan custom exception menampilkan pesan yang dapat dipahami.
- [ ] Tutup lalu buka aplikasi: data tersimpan di MySQL tetap ada (cek juga lewat phpMyAdmin).
- [ ] Mode `--file` berjalan tanpa MySQL dan datanya terpisah dari mode MySQL.

Jangan menghitung langkah manual sebagai tes otomatis yang sudah PASS.
