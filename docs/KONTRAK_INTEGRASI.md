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

## Aturan branch dan review

- Anggota 1: `feat/donor-inventaris-ooa`.
- Anggota 2: `feat/distribusi-storage`.
- Anggota 3: `feat/gui-test-integrasi`.
- Buat PR kecil per hasil yang dapat diperiksa; sertakan kasus uji yang relevan.
- Perubahan kontrak harus diperiksa pemilik modul pemanggil dan pemilik implementasi.
- Hasil gabungan pada `main` baru dianggap siap setelah kompilasi dan pengujian ulang oleh kelompok.
