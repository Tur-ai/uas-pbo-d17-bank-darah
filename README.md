# Project UAS PBO D17

## Smart Blood Donation and Distribution System

Template penugasan kelompok **3 orang** untuk membangun aplikasi pengelolaan donor dan distribusi darah menggunakan Java 17+ dan Java Swing.

Program Studi Informatika, Fakultas Teknik, Universitas Siliwangi. Dosen pengampu: Rohmat Gunawan, M.T. Semester Ganjil 2026/2027.

**Status repository: tahap implementasi.** Model donor/komponen (Anggota 1) serta model permintaan, service, penyimpanan, dan uji modul (Anggota 2) sudah ada di `src/`. GUI, skrip menjalankan, dan runner integrasi (Anggota 3) belum dibuat. Uji modul sudah dijalankan pada lingkungan uji sementara; hasil akhir wajib dijalankan ulang dengan JDK kelompok sebelum dicantumkan sebagai hasil pengujian. Aplikasi `Aplikasi_D17` dipakai sebagai acuan perilaku dan rancangan saat mengerjakan tugas.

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
- Menyimpan/memuat data lokal, membentuk seed awal, dan menampilkan riwayat distribusi.
- Menyediakan lima tab Swing dan minimal 12 skenario otomatis yang benar-benar dijalankan.

Aturan darah pada tugas merupakan simulasi akademik. Ikuti batasan dan asumsi pada acuan, termasuk pemakaian model kompatibilitas eritrosit pada class `WholeBlood`; jangan menuliskannya sebagai sistem keputusan transfusi klinis.

## Struktur kerja

```text
.
├── README.md
├── .gitignore
├── .github/
│   ├── ISSUE_TEMPLATE/        # Tiga paket tugas untuk tiga anggota
│   └── pull_request_template.md
├── src/
│   ├── model/
│   ├── exception/
│   ├── service/
│   ├── storage/
│   ├── ui/
│   └── test/
├── data/                     # Petunjuk seed dan data runtime
└── docs/
    ├── PEMBAGIAN_TUGAS.md
    ├── KONTRAK_INTEGRASI.md
    ├── ACUAN_DAN_REVISI.md
    ├── RENCANA_PENGUJIAN.md
    ├── BUKTI_KONTRIBUSI.md
    ├── PANDUAN_GITHUB.md
    ├── KRITERIA_SELESAI.md
    ├── uml/use-case-d17.puml # Sumber diagram yang dapat diedit
    └── laporan/README.md
```

Folder `src/` berisi kode per package; package yang belum dikerjakan masih berisi penanda `.gitkeep`. Anggota menambahkan kode dan skrip sesuai tugasnya. Jangan mencantumkan status "aplikasi sudah berjalan" pada README sebelum hasil kelompok benar-benar diuji.

## Kekurangan acuan yang harus dibereskan

| Temuan | Penanggung jawab | Tindakan |
| --- | --- | --- |
| Tautan repository Lampiran A masih placeholder | Anggota 3 | Ganti dengan URL repository yang benar setelah dibuat dan dicek dapat dibuka |
| Pembagian tugas Lampiran B masih template | Semua anggota; dihimpun Anggota 3 | Isi tiga nama/NIM dan kontribusi aktual berdasarkan issue, PR, atau bukti pengerjaan |
| Diagram belum memuat F12 dan nomor UC | Anggota 1; diperiksa Anggota 2 | Pakai pemetaan UC01–UC10; tambahkan UC05 Pembatalan Permintaan; sinkronkan skenario |
| Kalimat backup bertentangan | Anggota 2; diselaraskan Anggota 3 | Tegaskan simpan otomatis setelah perubahan berhasil dan backup manual setelah aplikasi ditutup |

Lihat [hasil pemeriksaan kode dan redaksi pengganti](docs/ACUAN_DAN_REVISI.md). Sumber PlantUML sudah tersedia; render menjadi PNG lalu ganti gambar di laporan.

## Penyimpanan dan pencadangan

Perubahan yang berhasil disimpan otomatis ke `data/bank-darah.ser`. Penulisan dilakukan lewat berkas sementara `bank-darah.tmp`, lalu berkas sementara itu menggantikan berkas utama. Data awal (seed) hanya dibentuk saat berkas utama belum ada; berkas yang rusak ditolak saat dimuat dan tidak ditimpa seed.

Pencadangan dilakukan secara manual dengan menyalin `data/bank-darah.ser` setelah aplikasi ditutup. Pemulihan dilakukan dengan mengembalikan salinan cadangan ketika aplikasi tidak berjalan. Aplikasi belum menyediakan pencadangan otomatis.

## Menjalankan setelah implementasi selesai

Anggota 3 menyiapkan skrip sehingga perintah berikut dapat dipakai dari root repository:

```powershell
.\run.bat
.\test.bat
```

Target kompilasi: `javac --release 17 -encoding UTF-8`. Main class yang disepakati: `ui.Main`; runner: `test.SistemBankDarahTest`. Pada tahap template, skrip tersebut masih harus dibuat. Perilaku dan bentuk skrip dapat dipelajari dari aplikasi acuan.

## Hasil akhir kelompok

1. Source Java, seed, skrip menjalankan, dan pengujian otomatis di repository.
2. `docs/laporan/01_Laporan_Project_D17.docx` dengan BAB I–VI, diagram, hasil uji nyata, referensi, dan lampiran.

Selesaikan [checklist penyerahan](docs/KRITERIA_SELESAI.md) sebelum menandai project selesai.
