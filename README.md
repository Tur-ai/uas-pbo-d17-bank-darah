# Project UAS PBO D17

## Smart Blood Donation and Distribution System

Template penugasan kelompok **3 orang** untuk membangun aplikasi pengelolaan donor dan distribusi darah menggunakan Java 17+ dan Java Swing.

Program Studi Informatika, Fakultas Teknik, Universitas Siliwangi. Dosen pengampu: Rohmat Gunawan, M.T. Semester Ganjil 2026/2027.

**Status repository: implementasi lengkap, menunggu verifikasi kelompok.** Model donor/komponen (Anggota 1), model permintaan/service/penyimpanan (Anggota 2), serta GUI lima tab, runner pengujian terpadu, skrip menjalankan, dan **integrasi penyimpanan langsung ke MySQL** (Anggota 3) sudah ada di `src/`. Runner terpadu sudah dijalankan pada lingkungan pengembangan: 120 PASS / 0 FAIL termasuk 5 skenario MySQL (lihat [Hasil pengujian aktual](docs/HASIL_PENGUJIAN.md)). Hasil akhir wajib dijalankan ulang dengan JDK dan MySQL kelompok (`test.bat --mysql` / `./test.sh --mysql`) sebelum dicantumkan pada laporan, dan checklist uji manual GUI wajib dijalankan di komputer ber-display. Aplikasi `Aplikasi_D17` dipakai sebagai acuan perilaku dan rancangan saat mengerjakan tugas.

## Mulai dari sini

1. Isi identitas tiga anggota pada tabel berikut.
2. Sepakati pembagian di [Pembagian tugas](docs/PEMBAGIAN_TUGAS.md).
3. Upload isi folder template ini mengikuti [Panduan GitHub](docs/PANDUAN_GITHUB.md).
4. Buat tiga issue dari template Anggota 1, Anggota 2, dan Anggota 3; tetapkan assignee sesuai kesepakatan.
5. Kerjakan pada branch masing-masing. Sertakan bukti uji dan minta review melalui pull request.
6. Perbarui [Catatan kontribusi](docs/BUKTI_KONTRIBUSI.md) berdasarkan pekerjaan yang sudah dilakukan.

## Anggota dan penanggung jawab

| Anggota | Nama | NIM | Username GitHub | Tanggung jawab utama |
| --- | --- | --- | --- | --- |
| 1 | [Nama Anggota 1] | [NIM 1] | [username-1] | Model donor dan inventaris, analisis OOA, serta diagram kelas/use case |
| 2 | [Nama Anggota 2] | [NIM 2] | [username-2] | Permintaan, distribusi prioritas/FEFO, persistensi, serta diagram alur |
| 3 | [Nama Anggota 3] | [NIM 3] | [username-3] | GUI, integrasi, pengujian otomatis, pengelolaan repository, dan penyatuan laporan |

Pembagian tersebut adalah **rencana tanggung jawab**, bukan catatan kontribusi yang sudah selesai. Setiap anggota tetap menulis penjelasan modulnya dan membantu pengujian; Anggota 3 menyatukan hasilnya ke dokumen akhir.

## Target aplikasi

- Mencatat dan mengubah data pendonor, menjadwalkan donor, serta menerima kantong setelah skrining ulang.
- Mengelola `WholeBlood`, `Trombosit`, dan `PlasmaDarah` melalui `KomponenDarah` abstrak.
- Menghitung kelayakan berdasarkan tanggal, suhu, status, dan agitasi trombosit.
- Mencatat rumah sakit dan permintaan darah ke `PriorityQueue<PermintaanDarah>`.
- Mengurutkan permintaan: `DARURAT_KRITIS`, `MENDESAK`, `REGULER`, lalu waktu dan ID.
- Memilih stok layak kompatibel dengan FEFO: kedaluwarsa, tanggal ambil, kemudian kode.
- Membatalkan permintaan yang masih menunggu dan mempertahankan catatan statusnya.
- Menyimpan/memuat data langsung ke MySQL (bawaan) atau berkas lokal (alternatif), membentuk seed awal sekali, dan menampilkan riwayat distribusi.
- Menyediakan lima tab Swing dan minimal 12 skenario otomatis yang benar-benar dijalankan (runner terpadu: 120 PASS pada lingkungan pengembangan, termasuk 5 skenario MySQL).

Aturan darah pada tugas merupakan simulasi akademik. Ikuti batasan dan asumsi pada acuan, termasuk pemakaian model kompatibilitas eritrosit pada class `WholeBlood`; jangan menuliskannya sebagai sistem keputusan transfusi klinis.

## Struktur kerja

```text
.
├── README.md
├── .gitignore
├── run.bat / test.bat / build.ps1   # Skrip Windows (Anggota 3)
├── run.sh / test.sh                 # Skrip POSIX (Anggota 3)
├── db.properties                    # Konfigurasi MySQL / mode penyimpanan
├── lib/mysql-connector-j-8.0.33.jar # Driver JDBC MySQL
├── sql/
│   ├── setup.sql                    # Buat basis data + pengguna (sekali, sebagai root)
│   └── schema.sql                   # Referensi skema (dibuat otomatis oleh aplikasi)
├── .github/
│   ├── ISSUE_TEMPLATE/        # Tiga paket tugas untuk tiga anggota
│   └── pull_request_template.md
├── src/
│   ├── model/
│   ├── exception/
│   ├── service/
│   ├── storage/               # Penyimpanan, SerialisasiStorage, MySqlStorage, KoneksiDb, SeedData
│   ├── ui/                    # Main, MainFrame, lima panel tab (Anggota 3)
│   └── test/                  # ModelDonorTest, DistribusiStorageTest, SistemBankDarahTest
├── data/                     # Data runtime mode berkas (--file)
└── docs/
    ├── PEMBAGIAN_TUGAS.md
    ├── KONTRAK_INTEGRASI.md
    ├── ACUAN_DAN_REVISI.md
    ├── RENCANA_PENGUJIAN.md
    ├── HASIL_PENGUJIAN.md     # Keluaran runner asli + lingkungan uji
    ├── BUKTI_KONTRIBUSI.md
    ├── PANDUAN_GITHUB.md
    ├── KRITERIA_SELESAI.md
    ├── uml/use-case-d17.puml # Sumber diagram yang dapat diedit
    └── laporan/README.md
```

Seluruh package `src/` sudah terisi. Hasil pengujian aktual dicatat di `docs/HASIL_PENGUJIAN.md`; kelompok tetap wajib menjalankan ulang pada lingkungannya sendiri dan memperbarui catatan tersebut sebelum pengumpulan.

## Kekurangan acuan yang harus dibereskan

| Temuan | Penanggung jawab | Tindakan |
| --- | --- | --- |
| Tautan repository Lampiran A masih placeholder | Anggota 3 | Ganti dengan URL repository yang benar setelah dibuat dan dicek dapat dibuka |
| Pembagian tugas Lampiran B masih template | Semua anggota; dihimpun Anggota 3 | Isi tiga nama/NIM dan kontribusi aktual berdasarkan issue, PR, atau bukti pengerjaan |
| Diagram belum memuat F12 dan nomor UC | Anggota 1; diperiksa Anggota 2 | Pakai pemetaan UC01–UC10; tambahkan UC05 Pembatalan Permintaan; sinkronkan skenario |
| Kalimat backup bertentangan | Anggota 2; diselaraskan Anggota 3 | Tegaskan simpan otomatis setelah perubahan berhasil dan backup manual setelah aplikasi ditutup |

Lihat [hasil pemeriksaan kode dan redaksi pengganti](docs/ACUAN_DAN_REVISI.md). Sumber PlantUML sudah tersedia; render menjadi PNG lalu ganti gambar di laporan.

## Penyimpanan: MySQL (bawaan) dan berkas lokal (alternatif)

Sejak integrasi Anggota 3, aplikasi menyimpan keadaan **langsung ke basis data MySQL** melalui JDBC (`storage.MySqlStorage`, driver `lib/mysql-connector-j-8.0.33.jar`):

- Skema relasional: `pendonor`, `jadwal_donor`, `kantong`, `rumah_sakit`, `permintaan`, `item_permintaan`, `distribusi`, `distribusi_kantong`, `meta_bank` (referensi: [sql/schema.sql](sql/schema.sql)). Tabel dibuat otomatis saat penyimpanan pertama; kunci asing menjaga integritas referensi.
- Satu perubahan = satu transaksi: salin keadaan -> validasi -> ganti isi tabel secara atomik -> COMMIT. Gagal di tengah jalan -> ROLLBACK, data lama dan keadaan aktif tetap utuh (diuji skenario M04).
- Seed awal hanya dibentuk bila basis data belum berisi data (penanda `meta_bank`); data tersimpan tidak pernah ditimpa seed.
- Urutan item permintaan dan urutan pemilihan FEFO pada riwayat ikut disimpan (`urutan`), sehingga hasil muat kembali persis.
- Konfigurasi: [db.properties](db.properties) atau variabel lingkungan `DB_HOST/DB_PORT/DB_NAME/DB_USER/DB_PASSWORD`.

Mode alternatif tanpa MySQL: jalankan dengan `--file` (atau `storage=file` pada db.properties). Perilaku mode berkas tetap seperti semula: simpan otomatis ke `data/bank-darah.ser` lewat berkas sementara `bank-darah.tmp`, seed hanya saat berkas belum ada, berkas korup ditolak dan tidak ditimpa.

Pencadangan tetap manual: untuk MySQL gunakan `mysqldump bank_darah_d17 > cadangan.sql` setelah aplikasi ditutup; untuk mode berkas salin `data/bank-darah.ser`. Pemulihan dilakukan saat aplikasi tidak berjalan. Aplikasi belum menyediakan pencadangan otomatis.

## Menjalankan

Syarat: JDK 17+ (`javac`/`java` di PATH). Untuk mode bawaan (MySQL): server MySQL/MariaDB berjalan, misalnya XAMPP.

1. Siapkan basis data sekali (phpMyAdmin atau CLI sebagai root):

   ```sql
   -- tempel isi sql/setup.sql, atau:
   mysql -u root -p < sql/setup.sql
   ```

   Skrip ini membuat `bank_darah_d17` (aplikasi), `bank_darah_d17_uji` (pengujian), dan pengguna `bankdarah`. Bila memakai root XAMPP tanpa sandi, ubah `db.user`/`db.password` pada `db.properties`.

2. Jalankan dari root repository:

   ```powershell
   .\run.bat            # Windows: GUI, mode MySQL
   .\test.bat           # Windows: uji inti (tanpa MySQL)
   .\test.bat --mysql   # Windows: uji lengkap termasuk skenario MySQL
   ```

   ```sh
   ./run.sh             # Linux/macOS: GUI, mode MySQL
   ./test.sh            # Linux/macOS: uji inti
   ./test.sh --mysql    # Linux/macOS: uji lengkap termasuk skenario MySQL
   ```

   ```powershell
   .\build.ps1          # PowerShell: kompilasi saja; -Run untuk GUI, -Test untuk runner
   ```

3. Tanpa MySQL sama sekali: `run.bat --file` / `./run.sh --file` (data ke `data/bank-darah.ser`).

Target kompilasi: `javac --release 17 -encoding UTF-8`. Main class: `ui.Main`; runner: `test.SistemBankDarahTest` (exit code 1 bila ada kegagalan). Hasil eksekusi nyata dan lingkungan uji dicatat pada [docs/HASIL_PENGUJIAN.md](docs/HASIL_PENGUJIAN.md).

## Hasil akhir kelompok

1. Source Java, seed, skrip menjalankan, dan pengujian otomatis di repository.
2. `docs/laporan/01_Laporan_Project_D17.docx` dengan BAB I–VI, diagram, hasil uji nyata, referensi, dan lampiran.

Selesaikan [checklist penyerahan](docs/KRITERIA_SELESAI.md) sebelum menandai project selesai.
