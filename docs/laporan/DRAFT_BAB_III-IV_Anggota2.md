# DRAFT BAB III–IV (Anggota 2)

> Draft awal untuk disalin ke `01_Laporan_Project_D17.docx`. Nomor subbab, tabel, dan gambar
> dapat bergeser mengikuti susunan akhir; **[SAMAKAN]** dengan dokumen akhir dan dengan
> `DRAFT_BAB_I-II_Anggota1.md`. Redaksi backup pada bagian 5.5 dan 6.2 disediakan di bagian
> terakhir draft ini agar konsisten dengan Tabel 3.1 dan README.

## BAB III PERANCANGAN

### 3.1 Perancangan proses

Alur permintaan, pembatalan, dan distribusi dirancang sebagai tiga proses yang selalu
dipanggil melalui `BankDarahService`. GUI tidak menghitung prioritas atau FEFO sendiri;
GUI hanya memanggil service dan menampilkan `getSnapshot()`.

| Proses | Use case | Sequence diagram | Activity diagram |
| --- | --- | --- | --- |
| Pengajuan permintaan darah | UC03 (F10) | `docs/uml/seq-pengajuan-permintaan-d17.puml` | `docs/uml/alur-permintaan-d17.puml` |
| Distribusi prioritas dan FEFO | UC04 (F11) | `docs/uml/seq-distribusi-fefo-d17.puml` | `docs/uml/alur-permintaan-d17.puml` |
| Pembatalan permintaan | UC05 (F12) | `docs/uml/seq-pembatalan-permintaan-d17.puml` | `docs/uml/alur-permintaan-d17.puml` |
| Bootstrap, simpan, dan pencadangan | F14 | — | `docs/uml/alur-penyimpanan-bootstrap-d17.puml` |

Urutan pemanggilan pada ketiga sequence diagram mengikuti kode aktual:

1. `BankDarahService` membuat salinan keadaan aktif dengan `BankDarah.salin()`.
2. Salinan divalidasi dan diubah (permintaan masuk antrean, permintaan dibatalkan, atau
   permintaan dipenuhi).
3. Salinan disimpan melalui `Penyimpanan.simpan(calon)`.
4. Keadaan aktif baru dipublikasikan setelah penyimpanan berhasil.

Jika validasi atau penyimpanan gagal, stok, antrean, dan riwayat aktif tetap seperti semula.
Pemenuhan permintaan bersifat seluruhnya atau tidak sama sekali: seluruh item dihitung
terlebih dahulu, baru status kantong dan permintaan diubah.

### 3.2 Perancangan persistensi

Keadaan aplikasi disimpan pada satu berkas biner hasil serialisasi Java. Semua kelas model
penerima keadaan (`Pendonor`, `JadwalDonor`, `KomponenDarah` dan subclass, `RumahSakit`,
`ItemPermintaan`, `PermintaanDarah`, `DistribusiDarah`, `BankDarah`) mengimplementasikan
`Serializable` dengan `serialVersionUID = 1L`, sehingga relasi antarobjek (termasuk antrean
`PriorityQueue` dan referensi permintaan ke rumah sakit) ikut tersimpan.

| Komponen | Perancangan |
| --- | --- |
| Kontrak | `Penyimpanan` (`adaData()`, `simpan(BankDarah)`, `muat()`); kegagalan I/O dilaporkan sebagai `PenyimpananException` |
| Implementasi | `SerialisasiStorage` menulis `bank-darah.ser` pada folder data (misalnya `data/`) |
| Penulisan | Tulis ke `bank-darah.tmp`, lalu pindahkan menggantikan berkas utama (`ATOMIC_MOVE` + `REPLACE_EXISTING`, dengan fallback tanpa atomik); berkas sementara dihapus pada `finally` |
| Pembacaan | `ObjectInputStream`; isi yang bukan `BankDarah` atau berkas yang tidak terbaca menghasilkan `PenyimpananException` |
| Bootstrap | `BankDarahService.buka(penyimpanan, clock)`: muat jika `adaData()`, selain itu bentuk `SeedData.buatSeed(tanggal hari ini)` lalu simpan |
| Data korup | Berkas yang rusak ditolak saat dimuat dan **tidak** ditimpa seed |
| Snapshot | `getSnapshot()` mengembalikan `BankDarah.salin()`; daftar di dalamnya tidak dapat diubah dan perubahan pada salinan tidak memengaruhi keadaan aktif |

**Tabel 3.1 Pencadangan data** **[SAMAKAN nomor tabel]**

| Aspek | Keterangan |
| --- | --- |
| Lokasi berkas utama | `data/bank-darah.ser` |
| Pencadangan | Pencadangan dilakukan secara manual dengan menyalin `data/bank-darah.ser` setelah aplikasi ditutup. Pemulihan dilakukan dengan mengembalikan salinan cadangan ketika aplikasi tidak berjalan. Aplikasi belum menyediakan pencadangan otomatis. |

Berkas sementara `bank-darah.tmp` hanya dipakai untuk mengganti berkas utama pada satu kali
penulisan; berkas itu bukan cadangan historis.

### 3.3 Diagram kelas modul

Gambar 3.x Design Class Diagram model permintaan dan aggregate (`docs/uml/class-design-model-a2.puml`).

Gambar 3.x Design Class Diagram service, penyimpanan, dan exception (`docs/uml/class-design-service-storage-a2.puml`).

Relasi yang diterapkan pada kode:

- **Composition**: `PermintaanDarah` memiliki `1..*` `ItemPermintaan`; item dibuat oleh
  permintaan, tidak punya penyimpanan sendiri, dan daftarnya tidak dapat diubah.
- **Aggregation**: `BankDarah` mengikat pendonor, jadwal, stok kantong, rumah sakit,
  permintaan, dan riwayat distribusi.
- **Association**: `RumahSakit` mengajukan `PermintaanDarah`; satu permintaan dipenuhi oleh
  paling banyak satu `DistribusiDarah`; satu distribusi mengeluarkan `1..*` kantong.

## BAB IV IMPLEMENTASI DAN PEMBAHASAN

### 4.1 Antrean prioritas

`BankDarah` menyimpan permintaan berstatus `MENUNGGU` dalam `PriorityQueue<PermintaanDarah>`.
Urutan alami `PermintaanDarah` disusun oleh `compareTo`: urgensi (`DARURAT_KRITIS`,
`MENDESAK`, `REGULER`), lalu waktu masuk, lalu ID. Dengan kunci ini, permintaan darurat
kritis selalu diproses lebih dulu, dan dua permintaan dengan urgensi serta waktu masuk
yang sama tetap memiliki urutan yang deterministik.

`lihatBerikutnya()` memakai `peek()` untuk membaca kepala antrean tanpa mengeluarkannya.
`daftarAntreanTerurut()` menyalin isi antrean lalu mengurutkannya, karena iterasi langsung
pada `PriorityQueue` tidak berurutan. Kekurangan stok pada kepala antrean tidak membuat
service melompat ke permintaan berikutnya.

### 4.2 Kompatibilitas komponen

`KompatibilitasDarah` memeriksa jenis komponen, ABO, dan rhesus. Jenis komponen harus sama;
kantong `WholeBlood` tidak pernah dipakai untuk permintaan trombosit atau plasma. Aturan ini
merupakan simulasi akademik, bukan sistem keputusan transfusi klinis.

| Jenis komponen | Aturan ABO | Aturan rhesus |
| --- | --- | --- |
| `WholeBlood` | Model eritrosit: donor O → O, A, B, AB; donor A → A, AB; donor B → B, AB; donor AB → AB | Donor Rh− cocok untuk Rh+ dan Rh−; donor Rh+ hanya untuk Rh+ |
| `PlasmaDarah` | ABO terbalik: donor AB → O, A, B, AB; donor A → O, A; donor B → O, B; donor O → O | Sama dengan `WholeBlood` |
| `Trombosit` | Golongan donor harus sama dengan resipien | Rhesus donor harus sama dengan resipien |

### 4.3 FEFO dan kecukupan

`BankDarahService.prosesDistribusi()` memproses kepala antrean. Untuk setiap
`ItemPermintaan`, `pilihKantongFefo` menyaring stok dengan urutan:

1. jenis komponen sama dengan item;
2. kompatibel menurut `KompatibilitasDarah`;
3. status `TERSEDIA` (kantong karantina atau sudah terdistribusi tidak dipakai);
4. layak distribusi pada hari ini (`cekKelayakanDistribusi`: belum kedaluwarsa, suhu sesuai,
   agitasi trombosit aktif).

Kandidat yang lolos diurutkan dengan `URUTAN_FEFO`: tanggal kedaluwarsa terdekat, lalu
tanggal ambil, lalu kode kantong. Sejumlah `item.getJumlah()` kantong pertama dipilih.
Kantong kedaluwarsa tidak pernah terpilih meskipun masih berstatus `TERSEDIA`.

Kecukupan seluruh item diperiksa sebelum ada status yang diubah. Jika satu item kurang,
service melempar exception dan tidak ada kantong yang keluar, sehingga tidak terjadi
pemenuhan parsial.

### 4.4 Exception distribusi dan exception lainnya

Seluruh exception bisnis adalah checked exception, sehingga service dan GUI wajib
menanganinya. Pesan exception menjelaskan alasan penolakan.

| Exception | Kondisi | Keadaan aktif |
| --- | --- | --- |
| `StokDarahTidakCukupException` | Tidak ada stok jenis yang diminta, atau stok layak kompatibel kurang dari jumlah item | Stok, antrean, dan riwayat tetap |
| `GolonganDarahTidakCocokException` | Ada stok jenis yang sama, tetapi tidak ada yang cocok dengan ABO/rhesus permintaan | Stok, antrean, dan riwayat tetap |
| `DarahKedaluwarsaException` | Seluruh stok kompatibel yang tersedia sudah kedaluwarsa | Stok, antrean, dan riwayat tetap |
| `PermintaanTidakDapatDibatalkanException` | Pembatalan diminta untuk permintaan yang sudah `TERPENUHI` atau `DIBATALKAN` | Permintaan tetap tersimpan sebagai catatan |
| `DataTidakValidException` | Masukan tidak valid, ID kosong atau ganda, referensi belum terdaftar, antrean kosong | Keadaan aktif tetap |
| `PenyimpananException` | Gagal menyimpan, gagal memuat, atau berkas data korup | Keadaan aktif tetap; berkas utama tidak berubah |
| `PendonorTidakLayakException` (Anggota 1) | Usia, berat, atau jeda donor tidak memenuhi syarat | Jadwal dan stok tetap |

### 4.5 Pembatalan permintaan

`batalkanPermintaan(id, alasan)` hanya berhasil untuk permintaan berstatus `MENUNGGU`.
`PermintaanDarah.batalkan` mengubah status menjadi `DIBATALKAN` dan menyimpan alasan pada
`catatanStatus`; `BankDarah.batalkan` mengeluarkan permintaan dari antrean. Permintaan
tetap ada pada daftar semua permintaan sebagai catatan, dan tidak ada kantong yang
dikeluarkan karena pembatalan bukan proses distribusi.

### 4.6 Integritas transaksi

Setiap perubahan keadaan memakai pola **salin → validasi → ubah salinan → simpan →
publikasikan**. `BankDarah.salin()` membuat salinan dalam melalui serialisasi ke memori,
sehingga relasi antarobjek tetap terjaga. `simpanDanPublikasikan` menyimpan salinan terlebih
dahulu dan baru mengganti referensi keadaan aktif setelah penyimpanan berhasil. Dengan pola
ini, kegagalan validasi maupun kegagalan I/O tidak pernah meninggalkan stok, antrean, atau
riwayat aktif dalam keadaan setengah berubah.

### 4.7 Penyimpanan dan pencadangan

Perubahan yang berhasil disimpan otomatis ke berkas utama. Seed awal hanya dibentuk saat
berkas utama belum ada. Pencadangan tidak dilakukan otomatis: pengguna perlu menyalin
`data/bank-darah.ser` secara manual setelah aplikasi ditutup.

## Redaksi untuk bagian 5.5 dan 6.2 (disediakan untuk penyatuan laporan)

Bagian 5.5:

> Sistem menyimpan perubahan yang berhasil ke berkas utama, tetapi belum menyediakan
> pencadangan otomatis atau riwayat versi data. Pengguna perlu membuat cadangan secara
> manual setelah aplikasi ditutup.

Bagian 6.2:

> Pengembangan berikutnya dapat menambahkan pencadangan otomatis terjadwal, retensi versi,
> serta mekanisme pemulihan yang diuji.

## Bukti uji modul (untuk BAB V)

Kasus uji modul Anggota 2 ada pada `src/test/DistribusiStorageTest.java` dan mencakup
U05–U12, U14, bagian service dari U13, integritas transaksi (NF01), overloading pencarian
stok, dan bootstrap seed. Runner menggunakan folder temporer dan `Clock` tetap
(1 Juni 2026, zona `Asia/Jakarta`).

Hasil eksekusi pada 3 Desember 2026: `ModelDonorTest` 38 PASS, 0 FAIL;
`DistribusiStorageTest` 71 PASS, 0 FAIL. **[SAMAKAN]** Hasil ini diperoleh pada lingkungan
uji sementara (kompilator javac yang berjalan di WebAssembly dan runtime Temurin JRE
25.0.5.1) karena JDK belum tersedia di mesin kerja. Kelompok wajib menjalankan ulang
`javac --release 17` dan `java` pada JDK kelompok, lalu mencatat versi JDK, perintah, dan
keluaran aktual sebelum hasil ini dipakai pada BAB V.

## Daftar gambar yang perlu dimasukkan

| Gambar | Berkas PNG | Sumber editable |
| --- | --- | --- |
| Sequence diagram pengajuan permintaan (UC03) | `docs/laporan/seq-pengajuan-permintaan-d17.png` | `docs/uml/seq-pengajuan-permintaan-d17.puml` |
| Sequence diagram distribusi prioritas dan FEFO (UC04) | `docs/laporan/seq-distribusi-fefo-d17.png` | `docs/uml/seq-distribusi-fefo-d17.puml` |
| Sequence diagram pembatalan permintaan (UC05) | `docs/laporan/seq-pembatalan-permintaan-d17.png` | `docs/uml/seq-pembatalan-permintaan-d17.puml` |
| Activity diagram permintaan, pembatalan, dan distribusi | `docs/laporan/alur-permintaan-d17.png` | `docs/uml/alur-permintaan-d17.puml` |
| Activity diagram bootstrap, penyimpanan, dan pencadangan | `docs/laporan/alur-penyimpanan-bootstrap-d17.png` | `docs/uml/alur-penyimpanan-bootstrap-d17.puml` |
| Design class diagram model permintaan dan aggregate | `docs/laporan/class-design-model-a2.png` | `docs/uml/class-design-model-a2.puml` |
| Design class diagram service, penyimpanan, dan exception | `docs/laporan/class-design-service-storage-a2.png` | `docs/uml/class-design-service-storage-a2.puml` |
