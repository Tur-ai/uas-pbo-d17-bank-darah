# DRAFT BAB I–II (Anggota 1)

> Draft awal untuk disalin ke `01_Laporan_Project_D17.docx`. Bagian bertanda **[SAMAKAN]**
> harus dicocokkan dengan daftar kebutuhan F01–F14 dan skenario di laporan/aplikasi acuan
> `Aplikasi_D17` sebelum dikumpulkan. Ubah redaksi dengan kata-kata kelompok sendiri.

## BAB I PENDAHULUAN

### 1.1 Latar Belakang
Pengelolaan donor dan distribusi darah menuntut ketelitian: setiap kantong memiliki golongan darah,
jenis komponen, masa simpan, dan syarat penyimpanan yang berbeda. Pencatatan manual rawan terlambat
menandai kantong kedaluwarsa, salah memilih kantong, dan sulit menelusuri riwayat distribusi.
Pada Unit Donor Darah, permintaan dari rumah sakit juga memiliki tingkat urgensi berbeda sehingga
urutan pelayanan perlu konsisten. Karena itu dibutuhkan sistem berorientasi objek yang menyimpan data
pendonor, stok komponen, dan permintaan, serta menerapkan aturan prioritas dan *First Expired First Out*
(FEFO) secara seragam. Sistem ini dibangun sebagai simulasi akademik dengan Java dan Java Swing untuk
menerapkan konsep Pemrograman Berorientasi Objek (PBO).

### 1.2 Rumusan Masalah
1. Bagaimana memodelkan pendonor, jadwal donor, dan komponen darah (whole blood, trombosit, plasma) secara berorientasi objek?
2. Bagaimana menerapkan aturan kelayakan donor dan kelayakan distribusi komponen berdasarkan usia, berat, interval donor, masa simpan, suhu, dan agitasi?
3. Bagaimana mengelola permintaan rumah sakit berdasarkan prioritas dan FEFO, termasuk pembatalan permintaan yang masih menunggu?
4. Bagaimana menyimpan data agar tetap tersedia setelah aplikasi ditutup dan tetap konsisten saat terjadi kegagalan?

### 1.3 Tujuan
1. Membangun model domain donor dan komponen darah yang menerapkan abstraksi, pewarisan, polimorfisme, dan enkapsulasi.
2. Menerapkan validasi donor dan kelayakan komponen sesuai parameter tugas.
3. Membangun layanan permintaan dan distribusi berprioritas dengan FEFO serta antarmuka Swing lima tab.
4. Menguji sistem dengan skenario otomatis yang dijalankan pada repository kelompok.

### 1.4 Batasan Masalah
1. Sistem adalah simulasi akademik dan bukan sistem keputusan transfusi klinis.
2. Operator tunggal (petugas) menggunakan aplikasi desktop pada satu komputer; tidak ada akses jaringan atau banyak pengguna bersamaan.
3. Komponen yang dikelola: whole blood, trombosit, dan plasma. Kompatibilitas mengikuti model simulasi pada acuan.
4. Data disimpan pada berkas lokal; pencadangan dilakukan manual setelah aplikasi ditutup dan belum ada pencadangan otomatis.
5. Permintaan dipenuhi seluruhnya atau tidak sama sekali (tanpa pemenuhan parsial).

### 1.5 Manfaat
Memberi contoh penerapan PBO pada kasus nyata, mempermudah petugas menelusuri stok dan riwayat, serta
mengurangi risiko pemakaian kantong kedaluwarsa pada simulasi.

## BAB II ANALISIS KEBUTUHAN (OOA)

### 2.1 Aktor
| Aktor | Peran |
| --- | --- |
| Petugas UDD | Operator tunggal GUI; mencatat semua proses |
| Pendonor | Aktor domain; terlibat pada pendaftaran, penjadwalan, donasi, dan perubahan data |
| Rumah Sakit | Aktor domain; mengajukan permintaan dan menerima distribusi |

### 2.2 Aturan Bisnis
Nilai berikut bersumber dari rencana pengujian kelompok. **[SAMAKAN]** dengan parameter pada acuan.

| Kode | Aturan |
| --- | --- |
| AB01 | Pendonor berusia 17 sampai 60 tahun (batas diterima) |
| AB02 | Berat badan pendonor minimal 45 kg |
| AB03 | Jeda antar donasi minimal 60 hari |
| AB04 | Whole blood: kedaluwarsa 35 hari setelah tanggal ambil, suhu 2–6 °C |
| AB05 | Trombosit: kedaluwarsa 5 hari, suhu 20–24 °C, agitasi harus aktif |
| AB06 | Plasma: kedaluwarsa 365 hari, suhu −30 sampai −18 °C |
| AB07 | Tanggal kedaluwarsa adalah batas eksklusif: pada tanggal itu kantong sudah tidak layak |
| AB08 | Hanya kantong berstatus TERSEDIA, tidak kedaluwarsa, dan suhu/agitasi sesuai yang boleh didistribusikan |
| AB09 | Urutan permintaan: DARURAT_KRITIS, MENDESAK, REGULER; lalu waktu; lalu ID |
| AB10 | Pemilihan kantong memakai FEFO: kedaluwarsa terdekat, tanggal ambil, kemudian kode |
| AB11 | Hanya permintaan berstatus MENUNGGU yang dapat dibatalkan; tidak ada kantong yang dikeluarkan |

### 2.3 Kebutuhan Fungsional **[SAMAKAN dengan F01–F14 acuan]**
| ID | Kebutuhan | Use case |
| --- | --- | --- |
| F01 | Sistem dapat mendaftarkan pendonor | UC01 |
| F02 | Sistem dapat mengubah data pendonor (nama, berat) | UC09 |
| F03 | Sistem dapat menjadwalkan donor | UC01 |
| F04 | Sistem dapat melakukan skrining ulang dan menerima donasi | UC02 |
| F05 | Sistem dapat mencatat dan menampilkan stok kantong per komponen | UC02, UC07 |
| F06 | Sistem dapat mencari dan menyaring stok | UC07 |
| F07 | Sistem dapat mengubah kondisi kantong (suhu, agitasi, karantina) | UC07 |
| F08 | Sistem menampilkan dashboard dan peringatan kedaluwarsa | UC06 |
| F09 | Sistem dapat mendaftarkan rumah sakit | UC08 |
| F10 | Sistem dapat menerima permintaan darah ke antrean prioritas | UC03 |
| F11 | Sistem dapat mendistribusikan darah berdasarkan prioritas dan FEFO | UC04 |
| F12 | Sistem dapat membatalkan permintaan yang masih menunggu | UC05 |
| F13 | Sistem menampilkan riwayat distribusi | UC10 |
| F14 | Sistem menyimpan dan memuat data lokal | pendukung transaksi |

### 2.4 Kebutuhan Nonfungsional
| ID | Kebutuhan |
| --- | --- |
| NF01 | Integritas data: kegagalan validasi atau penyimpanan tidak mengubah stok, antrean, dan riwayat aktif |
| NF02 | Kegunaan: antarmuka lima tab dan pesan kesalahan yang menjelaskan alasan penolakan |
| NF03 | Portabilitas: berjalan pada Java 17 atau lebih baru di Windows dan sistem lain yang mendukung Java |
| NF04 | Pemeliharaan: kode terpisah per package (model, service, storage, ui) dengan atribut private dan konstruktor tervalidasi |
| NF05 | Keandalan penyimpanan: berkas data ditulis lewat berkas sementara lalu diganti; data korup tidak ditimpa seed |

### 2.5 Skenario Use Case **[SAMAKAN]** dengan skenario wajib UC01–UC04 pada acuan

**UC01 Pendaftaran dan penjadwalan donor**
- Aktor: Petugas (Pendonor sebagai aktor domain). Prakondisi: aplikasi berjalan.
- Alur utama: (1) petugas mengisi data pendonor; (2) sistem memvalidasi dan menyimpan; (3) petugas memilih pendonor dan mengisi waktu serta lokasi; (4) sistem membuat jadwal.
- Alur alternatif: data kosong atau berat tidak valid → sistem menolak dengan pesan; ID sudah ada → ditolak.
- Pascakondisi: pendonor dan jadwal tersimpan.

**UC02 Skrining ulang dan penerimaan donasi**
- Prakondisi: jadwal donor ada dan belum selesai.
- Alur utama: (1) petugas memilih jadwal; (2) sistem memeriksa usia, berat, dan jeda donor; (3) petugas memasukkan komponen yang diambil; (4) sistem menambah stok, menandai jadwal selesai, dan mencatat donasi terakhir pendonor.
- Alternatif: pendonor tidak layak → `PendonorTidakLayakException` dengan alasan; jadwal sudah selesai → penerimaan ulang ditolak.
- Pascakondisi: stok bertambah tepat sekali.

**UC03 Pengajuan permintaan darah**
- Prakondisi: rumah sakit terdaftar.
- Alur utama: (1) petugas memilih rumah sakit, prioritas, jenis, golongan, rhesus, jumlah; (2) sistem memvalidasi; (3) permintaan masuk antrean berstatus MENUNGGU.
- Alternatif: data tidak valid atau rumah sakit tidak ditemukan → ditolak.

**UC04 Distribusi prioritas dan FEFO**
- Prakondisi: antrean tidak kosong.
- Alur utama: (1) petugas menekan distribusi; (2) sistem mengambil kepala antrean; (3) sistem memilih kantong layak dan kompatibel dengan FEFO; (4) sistem memastikan seluruh kebutuhan tercukupi; (5) status kantong menjadi TERDISTRIBUSI, permintaan TERPENUHI, riwayat tercatat, data disimpan.
- Alternatif: stok tidak cukup, darah tidak cocok, atau seluruh stok kompatibel kedaluwarsa → exception sesuai kasus; stok dan antrean tidak berubah.

**UC05 Pembatalan permintaan (F12)**
- Prakondisi: permintaan dengan ID tertentu ada dan berstatus MENUNGGU.
- Alur utama: (1) petugas memilih permintaan dan menekan batal; (2) sistem mengeluarkannya dari antrean; (3) status menjadi DIBATALKAN dan catatan dipertahankan; (4) data disimpan.
- Alternatif: ID tidak ada atau status bukan MENUNGGU (sudah terpenuhi/dibatalkan) → ditolak dengan pesan.
- Pascakondisi: tidak ada kantong yang dikeluarkan; stok tetap.

### 2.6 Diagram
Gambar 2.1 Use Case Diagram (`docs/uml/use-case-d17.puml`).
Gambar 2.2 Conceptual Class Diagram (`docs/uml/class-conceptual-d17.puml`).
Gambar 2.3 Design Class Diagram modul model (`docs/uml/class-design-model-a1.puml`; gabungkan kelas Anggota 2 setelah kode final).
