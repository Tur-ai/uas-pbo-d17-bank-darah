# Checklist penyerahan

## Identitas dan repository

- [ ] README memuat tepat tiga anggota dengan nama, NIM, dan username yang benar.
- [ ] Tiga issue mempunyai assignee dan pembagian yang sudah disepakati.
- [ ] Lampiran A menggunakan URL repository yang nyata dan dapat diakses pemeriksa.
- [ ] Lampiran B merangkum kontribusi aktual tiga anggota dengan bukti.

## Source dan aplikasi

- [ ] Package `model`, `exception`, `service`, `storage`, `ui`, dan `test` terisi.
- [ ] `KomponenDarah` abstrak dan tiga subclass menerapkan overriding aturan masing-masing.
- [ ] Encapsulation, overloading, association, aggregation, dan composition terlihat di kode.
- [ ] Validasi donor, kompatibilitas, PriorityQueue, FEFO, dan empat custom exception berfungsi.
- [ ] Pembatalan hanya untuk permintaan menunggu, tercatat pada status, dan tidak mengurangi stok.
- [ ] Penyimpanan/pemuatan serta seed berhasil; data korup tidak ditimpa seed.
- [ ] Kegagalan transaksi/simpan tidak mengubah stok, antrean, dan riwayat aktif secara parsial.
- [ ] Lima tab Swing bekerja, termasuk peringatan dan riwayat.
- [ ] Skrip run/test tersedia dan petunjuk menjalankan sesuai lokasi kode final.
- [ ] Build dan file runtime tidak ikut commit; clone baru dapat dijalankan.

## Pengujian

- [ ] Source dikompilasi dengan `javac` dan runner dijalankan dengan `java` di terminal.
- [ ] Minimal 12 skenario otomatis lulus pada implementasi kelompok.
- [ ] Semua custom exception, persistensi, prioritas, FEFO, dan pembatalan diuji.
- [ ] Hasil aktual, jumlah PASS/FAIL, tanggal, dan versi JDK dicatat sesuai eksekusi.
- [ ] Pemeriksaan GUI dicatat terpisah dari hasil runner otomatis.

## Diagram dan laporan

- [ ] BAB I–VI, daftar pustaka, serta Lampiran A–B lengkap.
- [ ] Kebutuhan fungsional minimal 10 dan nonfungsional minimal 4.
- [ ] Diagram memuat UC01–UC04 yang cocok dengan skenario, UC05 untuk F12, serta fitur lain yang dimodelkan.
- [ ] Ada empat skenario wajib dan skenario tambahan pembatalan yang konsisten.
- [ ] Conceptual/Design Class Diagram sesuai kelas dan relasi aktual.
- [ ] Tiga sequence dan dua activity diagram sesuai proses serta jalur exception.
- [ ] Sumber UML editable dan PNG hasil render tersimpan; gambar di Word sudah diganti.
- [ ] Tabel 3.1, 5.5, 6.2, dan README konsisten: simpan perubahan berhasil; backup manual; backup otomatis belum ada pada lingkup dasar.
- [ ] Cuplikan kode dan tabel pengujian diambil dari hasil kelompok yang sebenarnya.
- [ ] Dokumen final bernama `01_Laporan_Project_D17.docx` dan diperiksa di Word.
