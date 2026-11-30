---
name: "Anggota 2 - Distribusi dan persistensi"
about: "Kerjakan antrean prioritas, FEFO, pembatalan, serta penyimpanan."
title: "[A2] Permintaan, distribusi prioritas FEFO, dan persistensi"
assignees: ""
---

## Identitas

Nama/NIM: [isi]
Username GitHub: [isi]
Branch: `feat/distribusi-storage`

## Tugas

- [ ] Implementasikan model RS/permintaan/item/distribusi/aggregate dan enum prioritas/status permintaan.
- [ ] Implementasikan service skrining, penerimaan donor, pencarian overload, kompatibilitas, PriorityQueue, dan FEFO.
- [ ] Terapkan empat exception bisnis bersama model Anggota 1; pastikan kegagalan tidak mengubah keadaan aktif.
- [ ] Implementasikan pembatalan permintaan menunggu tanpa pengeluaran stok.
- [ ] Implementasikan simpan/muat, seed, serta penanganan I/O/data korup.
- [ ] Susun tiga sequence dan dua activity diagram; tulis desain proses dan persistensi.
- [ ] Samakan redaksi backup: simpan setelah perubahan berhasil; backup manual setelah aplikasi ditutup.
- [ ] Uji service/storage bersama Anggota 3 dan serahkan penjelasan kode.

## Kriteria penerimaan

- [ ] Urgensi, waktu, dan ID mengurutkan antrean dengan benar.
- [ ] FEFO hanya memakai kandidat layak kompatibel.
- [ ] Pembatalan, kekurangan stok, dan gagal simpan diuji.
- [ ] Redaksi Tabel 3.1, 5.5, 6.2, dan README sesuai kode.

## Bukti penyelesaian

- PR/commit: [tautan]
- Berkas yang dikerjakan: [daftar]
- Perintah dan hasil uji aktual: [isi setelah dijalankan]
- Reviewer dan hasil review: [isi]

Rincian tugas: [Pembagian pekerjaan](../../docs/PEMBAGIAN_TUGAS.md).

Saat issue dibuat, sesuaikan tautan rincian ke berkas `docs/PEMBAGIAN_TUGAS.md` pada repository jika tautan relatif tidak mengarah dengan benar.
