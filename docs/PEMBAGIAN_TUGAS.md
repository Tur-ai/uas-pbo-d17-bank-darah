# Pembagian pekerjaan tiga anggota

Isi nama/NIM sesuai sampul terbaru. Gunakan tabel ini sebagai rencana kerja yang dapat disepakati dan direvisi bersama.

| Peran | Nama dan NIM | Ruang lingkup | Reviewer utama |
| --- | --- | --- | --- |
| Anggota 1 | [Nama 1 - NIM 1] | Donor, komponen darah, analisis OOA, UML kelas dan use case | Anggota 2 |
| Anggota 2 | [Nama 2 - NIM 2] | Permintaan, prioritas, FEFO, persistensi, diagram sequence/activity | Anggota 3 |
| Anggota 3 | [Nama 3 - NIM 3] | GUI, integrasi, runner pengujian, repository, penyatuan laporan | Anggota 1 |

## Anggota 1 — Model donor, inventaris, dan OOA

### Pekerjaan

1. Susun latar belakang, rumusan masalah, tujuan, dan batasan simulasi untuk BAB I.
2. Susun BAB II: aktor, aturan bisnis, minimal 10 kebutuhan fungsional, minimal 4 nonfungsional, dan empat skenario UC01–UC04.
3. Tambahkan skenario UC05 untuk pembatalan permintaan: hanya status MENUNGGU yang dapat dibatalkan; tidak ada kantong yang dikeluarkan.
4. Implementasikan `Pendonor`, `JadwalDonor`, `KomponenDarah`, `WholeBlood`, `Trombosit`, `PlasmaDarah`, `Validasi`, serta enum identitas/jenis/status kantong.
5. Terapkan atribut private, constructor tervalidasi, getter, dan operasi perubahan terkontrol. Field identitas atau kunci yang immutable tidak memerlukan setter bebas.
6. Implementasikan override masa simpan dan kelayakan ketiga komponen. Tanggal kedaluwarsa menjadi batas eksklusif sesuai acuan.
7. Pastikan `PendonorTidakLayakException` dapat dipakai Anggota 2 pada pemeriksaan usia, berat, dan interval donor.
8. Siapkan Conceptual Class Diagram dan Design Class Diagram. Integrasikan daftar kelas dari kedua anggota lain sebelum finalisasi.
9. Edit `docs/uml/use-case-d17.puml`, render PNG yang terbaca pada ukuran cetak, dan pastikan F12 serta UC01–UC04 muncul dengan nomor yang konsisten.
10. Berikan data batas dan hasil uji model kepada Anggota 3; ikut menulis pengujian unit model.

### Berkas utama

`src/model/Pendonor.java`, `JadwalDonor.java`, `KomponenDarah.java`, `WholeBlood.java`, `Trombosit.java`, `PlasmaDarah.java`, `Validasi.java`, `GolonganDarah.java`, `Rhesus.java`, `JenisKomponen.java`, `StatusKantong.java`; `src/exception/PendonorTidakLayakException.java`; dokumentasi OOA dan diagram kelas/use case.

### Selesai ketika

- Ketiga komponen dapat dipakai melalui referensi `KomponenDarah` dengan hasil perilaku yang berbeda.
- Masa simpan, rentang suhu, dan agitasi sesuai parameter tugas pada kode dan laporan.
- Data pendonor/jadwal dapat dipakai service tanpa akses langsung ke field.
- Diagram memuat UC05 Pembatalan Permintaan dan nomor UC01–UC04 yang cocok dengan skenario.
- Model lulus uji normal dan batas yang dijalankan bersama Anggota 3.

## Anggota 2 — Service, permintaan, distribusi, dan penyimpanan

### Pekerjaan

1. Implementasikan `RumahSakit`, `PermintaanDarah`, `ItemPermintaan`, `DistribusiDarah`, `BankDarah`, `Prioritas`, dan `StatusPermintaan`.
2. Wujudkan composition: `PermintaanDarah` membentuk `ItemPermintaan` miliknya; item tidak mempunyai penyimpanan independen.
3. Wujudkan aggregation stok pada `BankDarah` serta validasi ID, referensi pendonor/RS, dan kesesuaian identitas kantong dengan pendonor.
4. Implementasikan `BankDarahService` dan `KompatibilitasDarah`, termasuk skrining donor serta penerimaan stok melalui jadwal.
5. Gunakan `PriorityQueue<PermintaanDarah>` dengan urgensi, waktu, dan ID sebagai kunci urutan.
6. Terapkan kompatibilitas komponen dan FEFO hanya pada stok yang layak. Cek kecukupan seluruh kebutuhan sebelum perubahan status.
7. Sediakan pencarian stok dengan overloading dan pembatalan permintaan yang masih menunggu.
8. Buat tiga exception distribusi: stok tidak cukup, darah tidak cocok, dan darah kedaluwarsa. Pesan harus menjelaskan penolakan.
9. Buat `Penyimpanan`, `SerialisasiStorage`, dan `SeedData`: seed hanya jika berkas belum ada, pemuatan tidak menimpa data korup, dan gagal simpan tidak mengubah memori aktif.
10. Periksa mekanisme backup. Untuk lingkup dasar, gunakan backup manual; samakan Tabel 3.1, bagian 5.5, 6.2, dan README dengan perilaku sebenarnya.
11. Susun tiga sequence diagram dan dua activity diagram berdasarkan urutan pemanggilan aktual. Tuliskan desain persistensi BAB III dan penjelasan prioritas/FEFO/exception pada BAB IV.
12. Buat dan jalankan uji service/storage bersama Anggota 3.

### Berkas utama

Kelas model permintaan/aggregate di atas; `src/service/`; `src/storage/`; tiga exception distribusi di `src/exception/`; diagram sequence/activity dan penjelasan logika bisnis.

### Selesai ketika

- Darurat kritis diproses sebelum mendesak/reguler; nilai sama diurutkan menurut waktu kemudian ID.
- Distribusi tidak memilih kantong kedaluwarsa, tidak cocok, karantina, atau tidak layak simpan.
- Kekurangan stok tidak mengurangi stok maupun melompati kepala antrean.
- Pembatalan mengubah status menjadi DIBATALKAN dan mengeluarkan permintaan dari antrean.
- Penyimpanan/pemuatan dan kegagalan I/O diuji; deskripsi backup sesuai kode.

## Anggota 3 — GUI, integrasi, pengujian, dan pengumpulan

### Pekerjaan

1. Siapkan repository, undang dua anggota lain, tetapkan issue/branch, dan pastikan struktur package sesuai kontrak.
2. Implementasikan `ui.Main` dan `ui.MainFrame` dengan lima tab: Dashboard, Pendonor & Jadwal, Inventaris, Permintaan & Distribusi, Riwayat.
3. Hubungkan dialog GUI ke service; hindari penghitungan prioritas/FEFO yang terpisah di GUI.
4. Tambahkan tampilan peringatan kedaluwarsa, filter stok, tombol pembatalan, konfirmasi distribusi, dan pesan exception yang informatif.
5. Siapkan `run.bat`, `test.bat`, `build.ps1`, serta petunjuk menjalankan; tambahkan skrip POSIX bila mengikuti acuan lintas OS.
6. Satukan pengujian di `src/test/SistemBankDarahTest.java`, dengan minimal 12 skenario otomatis dan exit code gagal ketika ada kegagalan. Anggota 1 dan 2 memasok kasus modulnya.
7. Jalankan `javac` dan `java` langsung di terminal, perbaiki kegagalan bersama pemilik modul, dan simpan keluaran nyata beserta versi JDK.
8. Uji alur GUI dari pendaftaran sampai distribusi, pembatalan, dan pemuatan ulang. Pisahkan hasil uji manual GUI dari hasil runner otomatis.
9. Himpun tulisan tiap anggota; susun pembahasan GUI/integrasi BAB IV, hasil pengujian BAB V, dan kesimpulan/saran BAB VI.
10. Ganti Lampiran A dengan URL repo yang sudah dibuat. Pastikan nomor UC, diagram, nama kelas, aturan penyimpanan, dan hasil tes sinkron.
11. Himpun bukti kontribusi aktual tiga anggota untuk Lampiran B; jangan menyalin rencana tugas sebagai klaim pekerjaan selesai.
12. Pastikan checkout baru dapat dijalankan dan laporan Word final tersimpan di `docs/laporan/`.

### Berkas utama

`src/ui/`, `src/test/`, skrip run/test, `.github/`, README, bukti pengujian, integrasi laporan, Lampiran A–B.

### Selesai ketika

- Lima tab bekerja melalui service, termasuk tombol pembatalan permintaan.
- Kompilasi dan seluruh skenario otomatis lulus pada hasil kelompok.
- Hasil aktual pengujian ditulis dari eksekusi sendiri, dengan lingkungan uji yang jelas.
- URL repository valid; kontribusi Lampiran B memiliki bukti pekerjaan.
- Dua anggota lain telah memeriksa aplikasi dan laporan akhir.

## Urutan pengerjaan dan berkas bersama

| Tahap | Anggota 1 | Anggota 2 | Anggota 3 |
| --- | --- | --- | --- |
| 1. Kesepakatan | Aktor, kebutuhan, model dasar | Kontrak service dan skema data | Repo, issue, kerangka UI dan rencana uji |
| 2. Implementasi | Model donor/komponen dan unit test | Permintaan, service, storage dan unit test | GUI dan runner integrasi |
| 3. Integrasi | Review relasi dan validasi model | Integrasi prioritas, FEFO, persistensi | Integrasi layar, skrip, dan pengujian lengkap |
| 4. Dokumentasi | BAB I–II, diagram kelas/use case | Desain proses, persistensi, bahasan bisnis | Himpun BAB III–VI dan lampiran |
| 5. Pemeriksaan | Audit nomor UC/F12 | Audit aturan dan backup | Audit link, bukti uji, dan kontribusi |

`BankDarahService.java` dikelola Anggota 2. Jika anggota lain memerlukan method baru, sepakati kontraknya lebih dahulu. `MainFrame.java` dikelola Anggota 3. Semua anggota dapat memberi usulan melalui PR; perubahan berkas yang sama perlu dikoordinasikan.

## Format Lampiran B setelah tugas selesai

| Nama dan NIM | Tugas yang benar-benar dikerjakan | Bukti kontribusi aktual |
| --- | --- | --- |
| [Nama 1 - NIM 1] | [Isi pekerjaan selesai sesuai kenyataan] | [Issue/PR/commit/berkas yang dikerjakan] |
| [Nama 2 - NIM 2] | [Isi pekerjaan selesai sesuai kenyataan] | [Issue/PR/commit/berkas yang dikerjakan] |
| [Nama 3 - NIM 3] | [Isi pekerjaan selesai sesuai kenyataan] | [Issue/PR/commit/berkas yang dikerjakan] |

Jika pembagian berubah saat pengerjaan, tulis perubahan itu pada catatan kontribusi dan gunakan versi aktual di laporan.
