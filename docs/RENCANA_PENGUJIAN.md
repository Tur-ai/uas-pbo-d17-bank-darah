# Rencana pengujian kelompok

Anggota 3 mengelola runner; Anggota 1 menyiapkan kasus model dan Anggota 2 menyiapkan kasus service/storage. Minimal 12 skenario otomatis harus dijalankan. Empat belas skenario berikut dapat dijadikan dasar; kelompok boleh memperluasnya mengikuti 30 skenario pada acuan.

**Status: U01–U14 dan NF01 sudah dijalankan oleh runner terpadu `test.SistemBankDarahTest` pada lingkungan pengembangan (2026-12-03), ditambah skenario integrasi I01–I06 dan MySQL M01–M05; seluruhnya PASS.** Keluaran asli, lingkungan uji, dan perintah ada di [HASIL_PENGUJIAN.md](HASIL_PENGUJIAN.md). Kelompok wajib menjalankan ulang pada JDK/MySQL kelompok dan memperbarui catatan hasil sebelum laporan final. Pemeriksaan manual GUI belum dijalankan (lihat checklist pada HASIL_PENGUJIAN.md).

| ID | Penanggung jawab kasus | Skenario | Hasil yang diharapkan |
| --- | --- | --- | --- |
| U01 | Anggota 1 | Masa simpan WholeBlood +35 hari; suhu 2/6 dan di luar batas | Kedaluwarsa sesuai; suhu di luar batas ditolak |
| U02 | Anggota 1 | Trombosit +5 hari; agitasi aktif/mati; suhu 20/24 dan di luar batas | Kelayakan sesuai tanggal, suhu, dan agitasi |
| U03 | Anggota 1 | Plasma +365 hari; suhu −30/−18 dan di luar batas | Batas simpan dan suhu diterapkan |
| U04 | Anggota 1 dan 2 | Usia 17/60, berat 45, jeda 60; bandingkan dengan nilai tidak layak | Batas diterima; PendonorTidakLayakException untuk penolakan |
| U05 | Anggota 2 | Urgensi berbeda; urgensi sama dengan waktu/ID berbeda | Urutan prioritas, waktu, lalu ID |
| U06 | Anggota 2 | Beberapa kantong beda kedaluwarsa, termasuk yang sudah kedaluwarsa | FEFO memilih yang paling cepat kedaluwarsa di antara stok layak |
| U07 | Anggota 2 | Pasangan ABO/Rh WholeBlood pada model eritrosit tugas | Kecocokan sesuai tabel acuan simulasi |
| U08 | Anggota 2 | Plasma ABO terbalik; trombosit identik; jenis berbeda | Kompatibilitas tidak disamakan antarjenis |
| U09 | Anggota 2 | Permintaan melebihi stok layak kompatibel | StokDarahTidakCukupException; data aktif tetap |
| U10 | Anggota 2 | Stok ada, tetapi darah tidak cocok; kasus lain seluruh stok kompatibel kedaluwarsa | GolonganDarahTidakCocokException dan DarahKedaluwarsaException sesuai kasus |
| U11 | Anggota 2 | Simpan lalu muat bank, antrean, item, dan riwayat | Nilai/relasi yang relevan kembali sama |
| U12 | Anggota 2 dan 3 | Storage gagal menyimpan; berkas input korup | IOException; keadaan aktif tetap dan berkas korup tidak ditimpa seed |
| U13 | Anggota 1 dan 3 | Daftar, jadwalkan, terima donasi, lalu coba penerimaan ulang | Stok bertambah sekali; donor/jadwal diperbarui; pengulangan ditolak |
| U14 | Anggota 2 dan 3 | Batalkan permintaan menunggu; coba ID tidak ada atau permintaan selesai | Status DIBATALKAN dan keluar antrean tanpa alokasi darah; kasus tidak sah ditolak |

## Pemeriksaan manual GUI

1. Kelima tab dapat dibuka dan menampilkan data sesuai keadaan service.
2. Pendaftaran, jadwal, penerimaan, filter, dan perubahan kondisi dapat dijalankan melalui dialog.
3. Tabel antrean dapat dibaca; sorting tabel tidak mengubah kepala antrean service.
4. Tombol pembatalan dan distribusi menghasilkan perubahan yang benar.
5. Masukan salah serta custom exception menghasilkan pesan yang dapat dipahami.
6. Tutup dan buka aplikasi: data perubahan yang sudah disimpan tetap ada.

Jangan menghitung seluruh langkah manual sebagai tes otomatis yang sudah PASS.

## Bukti yang disimpan

- Versi `java` dan `javac`, tanggal eksekusi, perintah kompilasi, serta perintah runner.
- Keluaran runner asli dan exit code.
- Data masukan, hasil yang diharapkan, hasil aktual, status tiap skenario.
- Catatan manual GUI dan gambar seperlunya.

Gunakan direktori temporer atau berkas data terpisah agar pengujian tidak mengubah data demo pengguna. Pakai `Clock` tetap untuk kasus tanggal. Hasil pada aplikasi acuan menjadi contoh format dan ekspektasi; hasil aktual harus berasal dari repository kelompok yang diuji.
