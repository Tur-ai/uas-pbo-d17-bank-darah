# Kontrak integrasi modul

Sepakati nama kelas, tipe data, dan API sebelum menghubungkan GUI dengan service. Tanda tangan berikut mengikuti acuan; detail exception perlu dideklarasikan sesuai implementasi.

## Kepemilikan berkas

| Pemilik utama | Berkas/package |
| --- | --- |
| Anggota 1 | Model donor, jadwal, hierarki komponen, Validasi, enum ABO/Rh/jenis/status kantong, exception donor |
| Anggota 2 | Model RS/permintaan/item/distribusi/aggregate, enum prioritas/status permintaan, service, storage, exception distribusi |
| Anggota 3 | UI, runner tes, skrip, dan integrasi laporan/repository |

Satu pemilik utama membantu menghindari perubahan bersamaan pada berkas panjang. Anggota lain tetap boleh mengusulkan patch melalui PR.

## Tipe yang disepakati

```java
GolonganDarah: O, A, B, AB
Rhesus: POSITIF, NEGATIF
JenisKomponen: WHOLE_BLOOD, TROMBOSIT, PLASMA
StatusKantong: TERSEDIA, KARANTINA, TERDISTRIBUSI
Prioritas: DARURAT_KRITIS, MENDESAK, REGULER
StatusPermintaan: MENUNGGU, TERPENUHI, DIBATALKAN
```

Bagian di atas adalah daftar nilai enum yang harus dibuat, bukan source Java yang langsung dikompilasi.

## Kontrak komponen darah

```java
LocalDate hitungMasaKedaluwarsa();
boolean cekKelayakanDistribusi(LocalDate tanggalCek);
String getRingkasanAturanSimpan();
JenisKomponen getJenis();
```

Komponen menyimpan ID donor dan identitas darah; aggregate memvalidasi kesesuaiannya. Kelayakan komponen memperhatikan tanggal ambil, batas kedaluwarsa eksklusif, suhu, status, dan agitasi jika trombosit.

## API service yang dipakai GUI

```java
BankDarah getSnapshot();
void daftarPendonor(Pendonor p);
void ubahPendonor(String id, String nama, double berat);
void buatJadwal(String id, String donor, LocalDateTime waktu, String lokasi);
void terimaDonasi(String idJadwal, KomponenDarah kantong);
void ubahKondisi(String kode, double suhu, boolean agitasi, boolean karantina);
void daftarRumahSakit(String id, String nama, String alamat);
void ajukanPermintaan(String id, String rs, Prioritas prioritas,
    JenisKomponen jenis, GolonganDarah gol, Rhesus rh, int jumlah);
void batalkanPermintaan(String id);
DistribusiDarah prosesDistribusi();
```

Daftar ini adalah kontrak API, bukan implementasi selesai. Service mendeklarasikan checked exception bisnis/I/O yang relevan; GUI menangkapnya dan menampilkan pesan. Hindari menghilangkan deklarasi exception hanya agar pemanggilan GUI lolos kompilasi.

GUI tidak menentukan ulang kepala antrean atau FEFO dari urutan baris tabel. `prosesDistribusi()` selalu memilih kepala antrean sistem. Data pada snapshot tidak boleh menjadi jalur perubahan langsung terhadap keadaan aktif.

## Integritas transaksi

Urutan dasar: salin keadaan -> validasi -> ubah salinan -> simpan -> publikasikan keadaan baru. Jika validasi atau simpan gagal, stok/antrean/riwayat aktif tetap. Lingkup dasar memakai satu proses lokal, tanpa pemenuhan parsial atau backup otomatis.

## Ekstensi kontrak: penyimpanan MySQL (integrasi Anggota 3)

Kesepakatan tambahan saat integrasi basis data; kepemilikan berkas tetap seperti tabel di atas dan perubahan pada berkas Anggota 2 dicatat di sini agar dapat direview.

1. `storage.MySqlStorage implements Penyimpanan` menjadi implementasi bawaan; `SerialisasiStorage` tetap tersedia untuk mode `--file`. Kontrak `Penyimpanan` tidak berubah (`adaData`, `simpan`, `muat`). Karena `adaData()` tidak melempar checked exception, kegagalan koneksi saat pemeriksaan dilaporkan sebagai `IllegalStateException` dengan pesan pemeriksaan; `simpan`/`muat` tetap melempar `PenyimpananException`.
2. `storage.KoneksiDb` membaca konfigurasi (env `DB_*` -> `db.properties` -> bawaan localhost:3306/bank_darah_d17) dan membuka koneksi JDBC per operasi. Driver: `lib/mysql-connector-j-8.0.33.jar` pada classpath.
3. Skema (dibuat otomatis, referensi `sql/schema.sql`): `pendonor`, `jadwal_donor`, `kantong`, `rumah_sakit`, `permintaan`, `item_permintaan`, `distribusi`, `distribusi_kantong`, `meta_bank`. Satu `simpan` = satu transaksi snapshot penuh (DELETE + INSERT batch + COMMIT; ROLLBACK bila gagal). Kolom `urutan` pada `item_permintaan` dan `distribusi_kantong` mempertahankan urutan item dan urutan FEFO.
4. **Perubahan berkas Anggota 2:** `model.BankDarah` mendapat pabrik statis `pulihkan(daftarPendonor, daftarJadwal, daftarStok, daftarRumahSakit, daftarPermintaan, daftarRiwayat, counterDistribusi)` khusus lapisan penyimpanan. Pabrik ini membangun kembali keadaan tanpa menjalankan ulang validasi bisnis (data historis harus kembali apa adanya), membentuk antrean hanya dari permintaan MENUNGGU, dan menolak data tidak konsisten (ID ganda/referensi hilang) dengan `IllegalArgumentException`. GUI dan service tidak memakai pabrik ini untuk masukan baru.
5. Seed: `meta_bank('inisialisasi','1')` menandai basis data sudah berisi; `BankDarahService.buka` membentuk seed hanya bila penanda belum ada. Counter distribusi disimpan sebagai jumlah riwayat (invarian aggregate) sehingga penomoran `DIST-xxxx` berlanjut setelah muat.
6. Runner `test.SistemBankDarahTest` memakai basis data terpisah `bank_darah_d17_uji` (dibuat/dibersihkan oleh runner; hak akses diberikan `sql/setup.sql`). Skenario MySQL aktif dengan `--mysql` atau `DB_MYSQL=1`; tanpa itu dilaporkan SKIP agar uji inti tetap jalan tanpa server.
7. GUI (`ui.Main`, `ui.MainFrame`, lima panel) tetap hanya memanggil API service pada daftar di atas; tidak ada SQL di lapisan GUI. Pemilihan mode penyimpanan dilakukan `ui.Main` (argumen `--mysql`/`--file`, kunci `storage` pada db.properties, bawaan mysql).

## Aturan branch dan review

- Anggota 1: `feat/donor-inventaris-ooa`.
- Anggota 2: `feat/distribusi-storage`.
- Anggota 3: `feat/gui-test-integrasi`.
- Buat PR kecil per hasil yang dapat diperiksa; sertakan kasus uji yang relevan.
- Perubahan kontrak harus diperiksa pemilik modul pemanggil dan pemilik implementasi.
- Hasil gabungan pada `main` baru dianggap siap setelah kompilasi dan pengujian ulang oleh kelompok.
