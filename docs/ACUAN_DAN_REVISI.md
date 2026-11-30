# Acuan aplikasi dan perbaikan laporan

Pemeriksaan ini dilakukan terhadap source `Aplikasi_D17` yang tersedia pada 29 November 2026. Lokasi di bawah adalah path relatif **di aplikasi acuan**, bukan klaim bahwa source tersebut sudah terdapat di template ini.

## Aplikasi acuan dipakai untuk apa

Baca model, alur service, antarmuka, serta kasus ujinya untuk memahami target perilaku. Anggota kemudian mengerjakan, menguji, dan menjelaskan modul yang disepakati. Hasil uji pada acuan tidak otomatis menjadi hasil uji repository kelompok.

| Hal yang dipelajari | Lokasi acuan |
| --- | --- |
| Abstraction, inheritance, overriding | `src/model/KomponenDarah.java`, `WholeBlood.java`, `Trombosit.java`, `PlasmaDarah.java` |
| Prioritas urgency/waktu/ID | `src/model/PermintaanDarah.java`, method `compareTo` |
| Aggregation dan antrean | `src/model/BankDarah.java` |
| Kompatibilitas komponen | `src/service/KompatibilitasDarah.java` |
| Skrining, FEFO, kecukupan, transaksi | `src/service/BankDarahService.java` |
| Serialisasi dan penulisan berkas | `src/storage/SerialisasiStorage.java` |
| Bootstrap dan seed | `src/ui/Main.java`, `src/storage/SeedData.java` |
| Tombol pembatalan dan exception GUI | `src/ui/MainFrame.java` |
| Bentuk kasus uji | `src/test/SistemBankDarahTest.java` |

## 1. Lampiran A dan URL repository

URL yang benar baru diketahui setelah kelompok membuat repository. Anggota 3 menyalin URL halaman repo, misalnya pola `https://github.com/USERNAME/NAMA-REPOSITORY`, lalu mengganti placeholder Lampiran A. Pola contoh bukan tautan repository kelompok yang sudah ada.

Periksa URL pada browser dan pastikan anggota/pemeriksa yang dituju dapat mengaksesnya. Sesuaikan juga pohon direktori dengan isi repo final.

## 2. Lampiran B dan tiga anggota

Rencana pada `PEMBAGIAN_TUGAS.md` menjadi dasar penugasan. Kolom kontribusi aktual baru diisi setelah ada pekerjaan. Data yang dicatat dapat berupa perubahan kode, penulisan UML, penambahan test, penyuntingan laporan, atau review substantif.

Gunakan tiga nama/NIM dari sampul terbaru. Hapus baris anggota keempat. Jika anggota membantu bagian lain, catat kontribusi bantuan itu berdasarkan berkas atau PR yang memang ada.

## 3. Use case, F12, dan nomor skenario

Pembatalan sudah mempunyai jalur implementasi pada acuan:

```text
MainFrame.batalkan()
  -> BankDarahService.batalkanPermintaan(id)
     -> BankDarah.batalkan(id)
        -> keluarkan dari antrean
        -> ubah status MENUNGGU menjadi DIBATALKAN
     -> commit(calon)
```

Catatan permintaan dipertahankan. Pembatalan bukan proses distribusi dan tidak mengeluarkan kantong.

Pemetaan diagram baru mempertahankan empat nomor skenario lama:

| ID | Nama use case | Kebutuhan terkait |
| --- | --- | --- |
| UC01 | Pendaftaran dan penjadwalan donor | F01, F03 |
| UC02 | Skrining ulang dan penerimaan donasi | F04, pemeriksaan F05 |
| UC03 | Pengajuan permintaan darah | F10 |
| UC04 | Distribusi prioritas dan FEFO | F11 |
| UC05 | Pembatalan permintaan | F12 |
| UC06 | Melihat dashboard dan peringatan | F08 |
| UC07 | Mencari dan mengelola inventaris | F05, F06, F07 |
| UC08 | Mendaftarkan rumah sakit | F09 |
| UC09 | Mengubah data pendonor | F02 |
| UC10 | Melihat riwayat distribusi | F13 |

F14 adalah penyimpanan/pemuatan yang mendukung transaksi dan bootstrap, sehingga tidak harus menjadi interaksi aktor terpisah. Pada diagram, pendonor dan rumah sakit adalah aktor proses bisnis; petugas tetap operator tunggal GUI.

Sumber editable: [use-case-d17.puml](uml/use-case-d17.puml). Penambahan UC05 tidak mengubah arti UC01–UC04. Minimal pertahankan empat skenario wajib dan tambahkan skenario pembatalan agar fitur F12 juga terdokumentasi.

Anggota 1 mengekspor diagram ke PNG dengan resolusi memadai, memeriksa keterbacaan, lalu mengganti gambar di Word. Simpan file `.puml` bersama gambar agar revisi berikutnya tidak bergantung pada PNG.

## 4. Hasil pemeriksaan backup

Fakta dari source acuan:

1. `BankDarahService.commit(calon)` memanggil `penyimpanan.simpan(calon)` sebelum memperbarui referensi bank aktif.
2. `SerialisasiStorage.simpan` menulis berkas sementara, kemudian mengganti berkas utama. Berkas sementara dibersihkan pada `finally`.
3. `MainFrame` menggunakan `JFrame.EXIT_ON_CLOSE`. Tidak ditemukan mekanisme membuat salinan cadangan ketika jendela ditutup.
4. README acuan meminta pengguna mencadangkan berkas data **setelah aplikasi ditutup**. Itu instruksi manual.

Jadi, yang ada adalah **penyimpanan setelah perubahan berhasil**, bukan backup otomatis. Berkas sementara untuk penggantian data juga bukan cadangan historis yang disimpan untuk pemulihan.

### Redaksi pengganti Tabel 3.1

> Pencadangan dilakukan secara manual dengan menyalin `data/bank-darah.ser` setelah aplikasi ditutup. Pemulihan dilakukan dengan mengembalikan salinan cadangan ketika aplikasi tidak berjalan. Aplikasi belum menyediakan pencadangan otomatis.

### Redaksi konsisten untuk bagian 5.5

> Sistem menyimpan perubahan yang berhasil ke berkas utama, tetapi belum menyediakan pencadangan otomatis atau riwayat versi data. Pengguna perlu membuat cadangan secara manual setelah aplikasi ditutup.

### Redaksi konsisten untuk bagian 6.2

> Pengembangan berikutnya dapat menambahkan pencadangan otomatis terjadwal, retensi versi, serta mekanisme pemulihan yang diuji.

Lingkup dasar tugas ini cukup menyamakan penjelasan tersebut. Jika kelompok memilih menambah fitur backup otomatis, perbarui kode, tes, README, dan seluruh bagian laporan yang menyebut keterbatasannya.
