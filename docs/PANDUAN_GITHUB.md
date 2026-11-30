# Mengunggah template dan mengatur pekerjaan

## 1. Siapkan repository

1. Ekstrak arsip template dan buka folder `Template_GitHub_D17_3_Orang`.
2. Ganti nama/NIM/username di README dan tabel pembagian tugas.
3. Buat repository GitHub dengan nama yang disepakati, misalnya `uas-pbo-d17-bank-darah`.
4. Untuk alur push di bawah, buat repository remote kosong tanpa README atau `.gitignore` tambahan.
5. Undang dua anggota lain sebagai collaborator. Pilih visibilitas sesuai ketentuan kelas dan akses pemeriksa.

## 2. Upload melalui Git

Jalankan terminal dari dalam folder template yang berisi README dan `.github`. Git serta autentikasi akun GitHub harus sudah tersedia.

```powershell
git init -b main
git add .
git status
git commit -m "docs: siapkan template kerja D17 untuk tiga anggota"
git remote add origin https://github.com/USERNAME/NAMA-REPOSITORY.git
git push -u origin main
```

Ganti `USERNAME/NAMA-REPOSITORY` dengan repo yang benar sebelum menjalankan `git remote add origin`. Alur ini untuk folder template baru; jangan menjalankan inisialisasi tersebut di repository lain yang sudah digunakan.

Pastikan `.github/ISSUE_TEMPLATE` ikut terunggah ke root repo, bukan tersimpan satu folder tambahan di bawah root. File `.gitkeep` membuat folder package kosong tetap tercatat oleh Git.

## 3. Buat tiga issue tugas

Setelah template ada di default branch, buka pembuatan issue dan pilih paket yang sesuai:

| Template | Assignee yang dipilih | Branch kerja |
| --- | --- | --- |
| Anggota 1 — Model donor dan OOA | Username Anggota 1 | `feat/donor-inventaris-ooa` |
| Anggota 2 — Distribusi dan persistensi | Username Anggota 2 | `feat/distribusi-storage` |
| Anggota 3 — GUI, tes, dan integrasi | Username Anggota 3 | `feat/gui-test-integrasi` |

File template menyediakan isi issue; issue sebenarnya baru terbentuk ketika dipublikasikan oleh anggota. Assignee dan status pekerjaan tidak diisi otomatis dengan nama rekaan.

## 4. Kerja per anggota

Contoh untuk Anggota 1, setelah clone repo ke komputer sendiri:

```powershell
git switch main
git pull --ff-only
git switch -c feat/donor-inventaris-ooa
```

Kerjakan perubahan, periksa hasil, lalu buat commit dan push branch:

```powershell
git status
git add src/model docs
git commit -m "feat: tambahkan model donor dan analisis OOA"
git push -u origin feat/donor-inventaris-ooa
```

Contoh path `git add` harus disesuaikan dengan berkas yang benar-benar dikerjakan; tambahkan pula exception atau berkas lain milik tugas jika berubah. Anggota 2 dan 3 menggunakan nama branch masing-masing.

Buat pull request menuju `main`, hubungkan ke nomor issue yang benar, dan minta reviewer pada pembagian tugas. Isi bagian hasil uji sesuai eksekusi nyata. Setelah review dan integrasi selesai, perbarui status issue serta catatan kontribusi.

## 5. Menyelesaikan Lampiran A dan B

- Lampiran A: isi URL halaman repo yang nyata setelah push berhasil. Periksa aksesnya.
- Lampiran B: isi tiga nama/NIM dari sampul terbaru dan kontribusi aktual dari catatan pekerjaan.
- Lampiran A juga harus memakai struktur direktori repository final, bukan pohon direktori template awal.

## 6. Pemeriksaan sebelum pengumpulan

Pada hasil implementasi, pastikan `.gitignore` mengecualikan `build/`, file runtime `.ser`, dan berkas sementara. Seed dibuat melalui kode agar clone baru tetap mempunyai data awal tanpa mengunggah data runtime pengguna.

Simpan laporan Word final di `docs/laporan/01_Laporan_Project_D17.docx`. Periksa ulang dari clone baru setelah source dan skrip tersedia. Template ini tidak melakukan upload, membuat repository, atau memublikasikan issue secara otomatis.

## Referensi GitHub

- [Menambahkan project lokal ke GitHub](https://docs.github.com/en/migrations/importing-source-code/using-the-command-line-to-import-source-code/adding-locally-hosted-code-to-github).
- [Issue dan pull request template](https://docs.github.com/en/communities/using-templates-to-encourage-useful-issues-and-pull-requests/about-issue-and-pull-request-templates).

Panduan diperiksa pada 29 November 2026.
