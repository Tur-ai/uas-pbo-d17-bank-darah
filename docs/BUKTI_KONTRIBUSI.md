# Catatan kontribusi aktual

Isi satu baris setiap hasil pekerjaan atau review yang selesai. Tautkan issue/PR/commit jika tersedia; pekerjaan dokumentasi juga dapat dicatat dengan nama berkas dan uraian perubahan.

| Tanggal | Nama dan NIM | Issue / PR / commit | Pekerjaan yang dilakukan | Berkas atau bukti | Verifikasi / reviewer |
| --- | --- | --- | --- | --- | --- |
| [Tanggal] | [Nama 1 - NIM 1] | [Tautan] | [Uraian pekerjaan aktual] | [Berkas/hasil uji] | [Nama reviewer dan hasil] |
| 2026-12-03 | [Nama 2 - NIM 2] (GitHub: daneverseen) | Issue #1; PR #2 (merged ke `main`) | Tahap awal modul Anggota 2: model `RumahSakit`, `PermintaanDarah`, `StatusPermintaan`, `PrioritasPermintaan`; empat exception; `PermintaanService`; `PermintaanStorage`; activity diagram permintaan | `src/model/`, `src/exception/`, `src/service/PermintaanService.java`, `src/storage/PermintaanStorage.java`, `docs/uml/alur-permintaan-d17.puml`, `docs/laporan/alur-permintaan-d17.png` | Digabung tanpa review; issue masih berupa template |
| 2026-12-03 | [Nama 2 - NIM 2] (GitHub: daneverseen) | [Tautan PR/commit setelah di-push] | Penyelesaian sisa tugas Anggota 2: model `ItemPermintaan`, `DistribusiDarah`, aggregate `BankDarah`, enum `Prioritas`; `BankDarahService` dan `KompatibilitasDarah`; tiga exception distribusi; `Penyimpanan`, `SerialisasiStorage`, `SeedData`; uji modul U05–U12, U14, NF01, overloading, dan seed; tiga sequence diagram, dua activity diagram, dua design class diagram; draft BAB III–IV; redaksi backup pada README | `src/model/BankDarah.java`, `src/model/ItemPermintaan.java`, `src/model/DistribusiDarah.java`, `src/service/BankDarahService.java`, `src/service/KompatibilitasDarah.java`, `src/storage/`, `src/exception/`, `src/test/DistribusiStorageTest.java`, `docs/uml/*.puml`, `docs/laporan/*.png`, `docs/laporan/DRAFT_BAB_III-IV_Anggota2.md`, `README.md` | Uji modul: 38 + 71 PASS, 0 FAIL pada lingkungan uji sementara; wajib dijalankan ulang dengan JDK kelompok. Reviewer: [isi setelah review] |
| [Tanggal] | [Nama 3 - NIM 3] | [Tautan] | [Uraian pekerjaan aktual] | [Berkas/hasil uji] | [Nama reviewer dan hasil] |

## Ringkasan untuk Lampiran B

| Nama dan NIM | Kontribusi yang selesai | Bukti utama |
| --- | --- | --- |
| [Nama 1 - NIM 1] | [Diisi setelah pekerjaan selesai] | [Tautan/berkas] |
| [Nama 2 - NIM 2] | Model permintaan dan aggregate, service prioritas/FEFO/kompatibilitas, pembatalan, penyimpanan dan seed, exception distribusi, uji modul, diagram sequence/activity, draft BAB III–IV, redaksi backup | PR #2; PR/commit penyelesaian sisa tugas (tautan diisi setelah di-push); `src/test/DistribusiStorageTest.java`; `docs/uml/`; `docs/laporan/DRAFT_BAB_III-IV_Anggota2.md` |
| [Nama 3 - NIM 3] | [Diisi setelah pekerjaan selesai] | [Tautan/berkas] |

Tugas yang belum selesai tetap menjadi rencana di issue. Jika dilakukan bersama, tulis bentuk kontribusi masing-masing. Tabel ini dapat diringkas ke laporan setelah diperiksa ketiga anggota.
