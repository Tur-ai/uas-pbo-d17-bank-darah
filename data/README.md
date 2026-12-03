# Data aplikasi

Sejak integrasi Anggota 3, mode bawaan aplikasi menyimpan langsung ke **MySQL** (`bank_darah_d17`, lihat `sql/setup.sql` dan `db.properties`); direktori ini hanya dipakai pada mode berkas (`run.bat --file` / `./run.sh --file` atau `storage=file`).

Anggota 2 menyiapkan kode seed pada package `storage` dan penyimpanan runtime mode berkas di direktori ini. Pada clone baru, data awal dibentuk saat berkas utama belum ada (mode berkas) atau saat basis data belum berisi data (mode MySQL).

Berkas seperti `bank-darah.ser` dan `bank-*.tmp` merupakan data runtime yang diabaikan Git. Jangan mengandalkan berkas runtime dari komputer anggota sebagai satu-satunya sumber seed.

Lingkup dasar: perubahan yang berhasil disimpan ke berkas utama. Backup dilakukan manual setelah aplikasi ditutup; tidak ada backup otomatis pada template atau target dasar tugas. Jika fitur itu ditambahkan, tulis perilaku dan uji pemulihannya secara eksplisit.
