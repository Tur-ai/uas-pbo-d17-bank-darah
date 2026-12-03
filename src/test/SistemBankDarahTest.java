package test;

import exception.PenyimpananException;
import exception.PermintaanTidakDapatDibatalkanException;
import exception.StokDarahTidakCukupException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import model.BankDarah;
import model.DistribusiDarah;
import model.GolonganDarah;
import model.JenisKomponen;
import model.KomponenDarah;
import model.Pendonor;
import model.PermintaanDarah;
import model.PlasmaDarah;
import model.Prioritas;
import model.Rhesus;
import model.StatusKantong;
import model.StatusPermintaan;
import model.Trombosit;
import model.WholeBlood;
import service.BankDarahService;
import storage.KoneksiDb;
import storage.MySqlStorage;
import storage.SerialisasiStorage;

/**
 * Runner pengujian terpadu Anggota 3 (kontrak: test.SistemBankDarahTest).
 *
 * Menggabungkan:
 * - Uji model Anggota 1 (ModelDonorTest.jalankan, kasus U01-U04 dan bagian U13).
 * - Uji service/storage Anggota 2 (DistribusiStorageTest.jalankan, U05-U14, NF01).
 * - Skenario integrasi Anggota 3 (I01-I06): alur ujung-ke-ujung melalui service
 *   dengan penyimpanan berkas pada direktori temporer.
 * - Skenario MySQL Anggota 3 (M01-M05): only dijalankan bila MySQL diaktifkan.
 *
 * Cara menjalankan:
 *   java -cp build/classes;lib/mysql-connector-j-8.0.33.jar test.SistemBankDarahTest [--mysql]
 * Argumen --mysql (atau env DB_MYSQL=1) mengaktifkan skenario MySQL terhadap
 * basis data uji bank_darah_d17_uji pada server yang sama dengan konfigurasi
 * aplikasi. Tabel uji dibersihkan sebelum tiap skenario; data aplikasi tidak
 * disentuh.
 *
 * Exit code 0 hanya jika seluruh skenario yang dijalankan PASS; setiap FAIL
 * membuat exit code 1. Skenario MySQL yang dilewati (tanpa --mysql) dilaporkan
 * sebagai SKIP dan tidak dihitung gagal, sehingga clone baru tanpa MySQL tetap
 * dapat menjalankan uji inti.
 */
public final class SistemBankDarahTest {
    private static int lulus = 0;
    private static int gagal = 0;

    private static final LocalDate HARI = LocalDate.of(2026, 6, 1);
    private static final Clock JAM_TETAP =
            Clock.fixed(Instant.parse("2026-06-01T08:00:00Z"), ZoneId.of("UTC"));

    @FunctionalInterface
    private interface Skenario {
        void jalan() throws Exception;
    }

    private SistemBankDarahTest() { }

    public static void main(String[] args) {
        boolean mysqlAktif = false;
        for (String a : args) {
            if (a.equalsIgnoreCase("--mysql")) {
                mysqlAktif = true;
            }
        }
        if (!mysqlAktif) {
            mysqlAktif = "1".equals(System.getenv("DB_MYSQL"));
        }

        System.out.println("=== Runner SistemBankDarahTest (D17) ===");
        System.out.println("Java: " + System.getProperty("java.version")
                + " | Waktu: " + LocalDateTime.now());
        System.out.println();

        System.out.println("--- Modul Anggota 1: model donor/komponen ---");
        int gagalModel = ModelDonorTest.jalankan();
        System.out.println();
        System.out.println("--- Modul Anggota 2: service, distribusi, storage ---");
        int gagalService = DistribusiStorageTest.jalankan();
        System.out.println();

        System.out.println("--- Integrasi Anggota 3 (berkas, direktori temporer) ---");
        jalankan("I01", "Alur ujung-ke-ujung: daftar, jadwal, terima, ajukan, distribusi, riwayat",
                SistemBankDarahTest::i01AlurUjungKeUjung);
        jalankan("I02", "Snapshot GUI terisolasi dari keadaan aktif service",
                SistemBankDarahTest::i02SnapshotTerisolasi);
        jalankan("I03", "Buka ulang aplikasi: data tersimpan kembali dan antrean utuh",
                SistemBankDarahTest::i03BukaUlang);
        jalankan("I04", "Pembatalan lewat service: keluar antrean, stok tetap, catatan tersimpan",
                SistemBankDarahTest::i04Pembatalan);
        jalankan("I05", "Gagal distribusi tidak mengubah stok maupun kepala antrean",
                SistemBankDarahTest::i05GagalDistribusi);
        jalankan("I06", "Filter stok service: jenis/gol/rh/hanyaLayak dan kata kunci",
                SistemBankDarahTest::i06FilterStok);
        System.out.println("Integrasi: " + lulus + " PASS, " + gagal + " FAIL");
        System.out.println();

        if (mysqlAktif) {
            System.out.println("--- Integrasi MySQL Anggota 3 (basis data uji terpisah) ---");
            int lulusSebelum = lulus;
            int gagalSebelum = gagal;
            jalankan("M01", "MySQL: seed hanya sekali; adaData benar sebelum/sesudah simpan",
                    SistemBankDarahTest::m01SeedSekali);
            jalankan("M02", "MySQL: simpan-muat memulihkan seluruh keadaan dan relasi",
                    SistemBankDarahTest::m02SimpanMuat);
            jalankan("M03", "MySQL: distribusi FEFO tersimpan dan kembali setelah buka ulang",
                    SistemBankDarahTest::m03DistribusiBertahan);
            jalankan("M04", "MySQL: gagal simpan di-rollback; keadaan aktif dan basis data tetap",
                    SistemBankDarahTest::m04GagalSimpanRollback);
            jalankan("M05", "MySQL: pembatalan dan status historis kembali benar saat dimuat",
                    SistemBankDarahTest::m05StatusHistoris);
            System.out.println("MySQL: " + (lulus - lulusSebelum) + " PASS, "
                    + (gagal - gagalSebelum) + " FAIL");
        } else {
            System.out.println("--- Skenario MySQL dilewati (SKIP): jalankan dengan --mysql atau DB_MYSQL=1 ---");
        }
        System.out.println();

        int totalGagal = gagalModel + gagalService + gagal;
        System.out.println("=== Rekap: model=" + gagalModel + " gagal, service/storage=" + gagalService
                + " gagal, integrasi+MySQL=" + gagal + " gagal; total skenario PASS=" + lulus + " ===");
        if (totalGagal > 0) {
            System.out.println("HASIL: GAGAL");
            System.exit(1);
        }
        System.out.println("HASIL: SEMUA LULUS");
    }

    private static void jalankan(String id, String nama, Skenario skenario) {
        try {
            skenario.jalan();
            lulus++;
            System.out.println("PASS " + id + " " + nama);
        } catch (Throwable e) {
            gagal++;
            System.out.println("FAIL " + id + " " + nama + " -> " + e);
            e.printStackTrace(System.out);
        }
    }

    private static void pastikan(boolean syarat, String pesan) {
        if (!syarat) {
            throw new AssertionError(pesan);
        }
    }

    // ---------------- Skenario integrasi (berkas) ----------------

    private static BankDarahService layananBaru(Path folder) throws Exception {
        Files.createDirectories(folder);
        return BankDarahService.buka(new SerialisasiStorage(folder), JAM_TETAP);
    }

    /** Layanan dengan keadaan awal kosong (tanpa seed) agar skenario mengendalikan antrean sendiri. */
    private static BankDarahService layananKosong(Path folder) throws Exception {
        Files.createDirectories(folder);
        return new BankDarahService(new SerialisasiStorage(folder), JAM_TETAP, new BankDarah());
    }

    private static BankDarahService layananKosongMySql(MySqlStorage storage) {
        return new BankDarahService(storage, JAM_TETAP, new BankDarah());
    }

    private static void i01AlurUjungKeUjung() throws Exception {
        Path folder = Files.createTempDirectory("d17-i01");
        BankDarahService service = layananKosong(folder);
        service.daftarPendonor(new Pendonor("P100", "Integrasi Satu",
                HARI.minusYears(30), 60, GolonganDarah.O, Rhesus.POSITIF));
        service.buatJadwal("J100", "P100", HARI.atTime(9, 0), "UDD Uji");
        service.terimaDonasi("J100", new WholeBlood("K100", "P100",
                GolonganDarah.O, Rhesus.POSITIF, HARI, 4.0));
        service.daftarRumahSakit("RS100", "RS Uji Integrasi", "Jl. Uji No. 1");
        service.ajukanPermintaan("REQ100", "RS100", Prioritas.MENDESAK,
                JenisKomponen.WHOLE_BLOOD, GolonganDarah.O, Rhesus.POSITIF, 1);
        DistribusiDarah hasil = service.prosesDistribusi();
        pastikan(hasil.getKantong().size() == 1
                        && hasil.getKantong().get(0).getKode().equals("K100"),
                "Distribusi harus mengeluarkan K100");
        BankDarah s = service.getSnapshot();
        pastikan(s.cariKantong("K100").orElseThrow().getStatus() == StatusKantong.TERDISTRIBUSI,
                "K100 harus TERDISTRIBUSI");
        pastikan(s.cariPermintaan("REQ100").orElseThrow().getStatus() == StatusPermintaan.TERPENUHI,
                "REQ100 harus TERPENUHI");
        pastikan(s.cariJadwal("J100").orElseThrow().isSelesai(), "Jadwal J100 harus selesai");
        pastikan(s.cariPendonor("P100").orElseThrow().getDonasiTerakhir().equals(HARI),
                "Donasi terakhir P100 harus tercatat");
        pastikan(s.getRiwayatDistribusi().size() == 1, "Riwayat harus berisi satu distribusi");
        pastikan(s.lihatBerikutnya().isEmpty(), "Antrean harus kosong setelah distribusi");
    }

    private static void i02SnapshotTerisolasi() throws Exception {
        Path folder = Files.createTempDirectory("d17-i02");
        BankDarahService service = layananBaru(folder);
        BankDarah snapshot = service.getSnapshot();
        int stokAwal = service.getSnapshot().getSemuaStok().size();
        // Ubah snapshot secara langsung (hanya mungkin pada salinan, bukan keadaan aktif).
        snapshot.tambahPendonor(new Pendonor("P999", "Tidak Boleh Bocor",
                HARI.minusYears(25), 55, GolonganDarah.A, Rhesus.NEGATIF));
        pastikan(service.getSnapshot().cariPendonor("P999").isEmpty(),
                "Perubahan snapshot tidak boleh memengaruhi service");
        pastikan(service.getSnapshot().getSemuaStok().size() == stokAwal, "Stok aktif tetap");
    }

    private static void i03BukaUlang() throws Exception {
        Path folder = Files.createTempDirectory("d17-i03");
        BankDarahService service = layananBaru(folder);
        service.daftarRumahSakit("RS200", "RS Buka Ulang", "Jl. Uji");
        service.ajukanPermintaan("REQ200", "RS200", Prioritas.REGULER,
                JenisKomponen.PLASMA, GolonganDarah.A, Rhesus.POSITIF, 1);
        // Buka ulang dari berkas yang sama, seperti menutup lalu membuka aplikasi.
        BankDarahService lagi = BankDarahService.buka(new SerialisasiStorage(folder), JAM_TETAP);
        BankDarah s = lagi.getSnapshot();
        pastikan(s.cariPermintaan("REQ200").isPresent(), "Permintaan harus kembali");
        pastikan(s.cariPermintaan("REQ200").orElseThrow().getStatus() == StatusPermintaan.MENUNGGU,
                "REQ200 kembali MENUNGGU");
        boolean adaDiAntrean = false;
        for (PermintaanDarah p : s.daftarAntreanTerurut()) {
            if (p.getId().equals("REQ200")) {
                adaDiAntrean = true;
            }
        }
        pastikan(adaDiAntrean, "REQ200 harus masuk antrean kembali");
        pastikan(s.lihatBerikutnya().isPresent()
                        && s.lihatBerikutnya().get().getId().equals("REQ-0002"),
                "Kepala antrean seed (DARURAT_KRITIS) harus tetap REQ-0002");
        pastikan(s.getSemuaPendonor().size() >= 8, "Seed pendonor harus kembali");
    }

    private static void i04Pembatalan() throws Exception {
        Path folder = Files.createTempDirectory("d17-i04");
        BankDarahService service = layananKosong(folder);
        service.daftarRumahSakit("RS300", "RS Batal", "Jl. Uji");
        service.ajukanPermintaan("REQ300", "RS300", Prioritas.DARURAT_KRITIS,
                JenisKomponen.WHOLE_BLOOD, GolonganDarah.O, Rhesus.POSITIF, 1);
        int stokAwal = service.getSnapshot().getSemuaStok().size();
        service.batalkanPermintaan("REQ300", "Uji pembatalan integrasi");
        BankDarah s = service.getSnapshot();
        pastikan(s.cariPermintaan("REQ300").orElseThrow().getStatus() == StatusPermintaan.DIBATALKAN,
                "Status harus DIBATALKAN");
        pastikan(s.cariPermintaan("REQ300").orElseThrow().getCatatanStatus()
                .equals("Uji pembatalan integrasi"), "Alasan harus tercatat");
        pastikan(s.lihatBerikutnya().isEmpty(), "Permintaan batal harus keluar antrean");
        pastikan(s.getSemuaStok().size() == stokAwal, "Pembatalan tidak mengubah stok");
        boolean ditolak = false;
        try {
            service.batalkanPermintaan("REQ300");
        } catch (PermintaanTidakDapatDibatalkanException e) {
            ditolak = true;
        }
        pastikan(ditolak, "Pembatalan kedua harus ditolak");
    }

    private static void i05GagalDistribusi() throws Exception {
        Path folder = Files.createTempDirectory("d17-i05");
        BankDarahService service = layananKosong(folder);
        service.daftarRumahSakit("RS400", "RS Gagal", "Jl. Uji");
        // Tidak ada stok sama sekali; permintaan harus gagal tanpa mengubah apa pun.
        service.ajukanPermintaan("REQ400", "RS400", Prioritas.DARURAT_KRITIS,
                JenisKomponen.PLASMA, GolonganDarah.B, Rhesus.NEGATIF, 99);
        BankDarah sebelum = service.getSnapshot();
        boolean ditolak = false;
        try {
            service.prosesDistribusi();
        } catch (StokDarahTidakCukupException | exception.GolonganDarahTidakCocokException e) {
            ditolak = true;
        }
        pastikan(ditolak, "Distribusi tanpa stok cocok harus ditolak");
        BankDarah sesudah = service.getSnapshot();
        pastikan(sesudah.lihatBerikutnya().get().getId().equals("REQ400"),
                "Kepala antrean tetap REQ400");
        pastikan(sesudah.getSemuaStok().size() == sebelum.getSemuaStok().size(), "Jumlah stok tetap");
        for (KomponenDarah k : sesudah.getSemuaStok()) {
            pastikan(k.getStatus() == sebelum.cariKantong(k.getKode()).orElseThrow().getStatus(),
                    "Status kantong " + k.getKode() + " tetap");
        }
        pastikan(sesudah.getRiwayatDistribusi().isEmpty(), "Tidak ada riwayat baru");
    }

    private static void i06FilterStok() throws Exception {
        Path folder = Files.createTempDirectory("d17-i06");
        BankDarahService service = layananBaru(folder);
        List<KomponenDarah> wbO = service.cariStok(JenisKomponen.WHOLE_BLOOD,
                GolonganDarah.O, Rhesus.POSITIF, true);
        for (KomponenDarah k : wbO) {
            pastikan(k.getJenis() == JenisKomponen.WHOLE_BLOOD
                            && k.getGolongan() == GolonganDarah.O && k.getRhesus() == Rhesus.POSITIF,
                    "Filter identitas harus sesuai");
            pastikan(k.cekKelayakanDistribusi(HARI), "hanyaLayak harus menyaring yang layak");
        }
        pastikan(!service.cariStok("K001").isEmpty(), "Pencarian kata kunci kode harus menemukan K001");
        pastikan(!service.cariStok("D002").isEmpty(), "Pencarian kata kunci donor harus menemukan stok D002");
        pastikan(service.cariStok("TIDAK-ADA").isEmpty(), "Kata kunci tanpa hasil harus kosong");
        List<KomponenDarah> semua = service.cariStok(null, null, null, false);
        pastikan(semua.size() == service.getSnapshot().getSemuaStok().size(),
                "Filter null harus mengembalikan semua stok");
    }

    // ---------------- Skenario MySQL ----------------

    private static MySqlStorage penyimpananUji() throws Exception {
        // Basis data uji terpisah agar data aplikasi tidak tersentuh skenario.
        KoneksiDb cfgUji = KoneksiDb.dariKonfigurasi().denganNamaDb("bank_darah_d17_uji");
        try (Connection c = bukaDenganBuatDb(cfgUji); Statement s = c.createStatement()) {
            // Bersihkan tabel uji (urutan anak -> induk).
            String[] tabel = {"distribusi_kantong", "distribusi", "item_permintaan", "permintaan",
                    "kantong", "jadwal_donor", "rumah_sakit", "pendonor", "meta_bank"};
            for (String t : tabel) {
                s.executeUpdate("DROP TABLE IF EXISTS " + t);
            }
        }
        return new MySqlStorage(cfgUji);
    }

    /** Membuka koneksi ke server; membuat basis data uji bila belum ada. */
    private static Connection bukaDenganBuatDb(KoneksiDb cfgUji) throws Exception {
        KoneksiDb cfgServer = KoneksiDb.dariKonfigurasi();
        try (Connection c = cfgServer.bukaKoneksi(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + cfgUji.getNamaDb()
                    + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
        }
        return cfgUji.bukaKoneksi();
    }

    private static void m01SeedSekali() throws Exception {
        MySqlStorage storage = penyimpananUji();
        pastikan(!storage.adaData(), "Basis data uji kosong: adaData harus false");
        BankDarahService service = BankDarahService.buka(storage, JAM_TETAP);
        pastikan(storage.adaData(), "Setelah seed tersimpan: adaData harus true");
        int jumlahPendonor = service.getSnapshot().getSemuaPendonor().size();
        // Buka lagi: seed tidak boleh dibentuk ulang atau menimpa data.
        BankDarahService lagi = BankDarahService.buka(storage, JAM_TETAP);
        pastikan(lagi.getSnapshot().getSemuaPendonor().size() == jumlahPendonor,
                "Buka ulang tidak menambah/mengganti seed");
        pastikan(lagi.getSnapshot().getSemuaStok().size()
                        == service.getSnapshot().getSemuaStok().size(),
                "Stok hasil seed tetap sama");
    }

    private static void m02SimpanMuat() throws Exception {
        MySqlStorage storage = penyimpananUji();
        BankDarahService service = BankDarahService.buka(storage, JAM_TETAP);
        service.daftarPendonor(new Pendonor("PM01", "Donor MySQL",
                HARI.minusYears(28), 62, GolonganDarah.B, Rhesus.POSITIF));
        service.buatJadwal("JM01", "PM01", HARI.atTime(10, 0), "UDD MySQL");
        service.terimaDonasi("JM01", new Trombosit("TM01", "PM01",
                GolonganDarah.B, Rhesus.POSITIF, HARI, 22.0, true));
        service.daftarRumahSakit("RSM01", "RS MySQL", "Jl. Database No. 17");
        service.ajukanPermintaan("REQM01", "RSM01", Prioritas.MENDESAK,
                JenisKomponen.WHOLE_BLOOD, GolonganDarah.O, Rhesus.POSITIF, 1);

        BankDarah sebelum = service.getSnapshot();
        BankDarah hasil = storage.muat();
        pastikan(hasil.getSemuaPendonor().size() == sebelum.getSemuaPendonor().size(),
                "Jumlah pendonor kembali");
        pastikan(hasil.getSemuaStok().size() == sebelum.getSemuaStok().size(), "Jumlah stok kembali");
        KomponenDarah tm = hasil.cariKantong("TM01").orElseThrow();
        pastikan(tm instanceof Trombosit t && t.isAgitasiAktif() && t.getSuhu() == 22.0,
                "Trombosit kembali dengan jenis, suhu, dan agitasi benar");
        pastikan(tm.getStatus() == StatusKantong.TERSEDIA, "Status kantong kembali");
        pastikan(hasil.cariJadwal("JM01").orElseThrow().isSelesai(), "Jadwal selesai kembali");
        pastikan(hasil.cariPendonor("PM01").orElseThrow().getDonasiTerakhir().equals(HARI),
                "Donasi terakhir kembali");
        pastikan(hasil.cariPendonor("D005").orElseThrow().getDonasiTerakhir() != null,
                "Donasi terakhir seed kembali");
        pastikan(hasil.cariKantong("K002").orElseThrow().getStatus() == StatusKantong.TERDISTRIBUSI,
                "Kantong terdistribusi seed kembali dengan status benar");
        pastikan(hasil.getRiwayatDistribusi().size() == sebelum.getRiwayatDistribusi().size(),
                "Riwayat seed kembali");
        pastikan(hasil.lihatBerikutnya().isPresent(), "Antrean kembali");
        List<PermintaanDarah> antrean = hasil.daftarAntreanTerurut();
        List<PermintaanDarah> antreanAsli = sebelum.daftarAntreanTerurut();
        pastikan(antrean.size() == antreanAsli.size(), "Ukuran antrean kembali");
        for (int i = 0; i < antrean.size(); i++) {
            pastikan(antrean.get(i).getId().equals(antreanAsli.get(i).getId()),
                    "Urutan antrean kembali sama pada posisi " + i);
        }
        // Kantong kedaluwarsa seed tetap kedaluwarsa setelah dimuat.
        pastikan(hasil.cariKantong("K004").orElseThrow().isKedaluwarsa(HARI),
                "K004 tetap kedaluwarsa setelah dimuat");
    }

    private static void m03DistribusiBertahan() throws Exception {
        MySqlStorage storage = penyimpananUji();
        // Keadaan awal kosong agar kepala antrean dan FEFO dapat dipastikan tepat.
        BankDarahService service = layananKosongMySql(storage);
        String[][] donor = {{"DM1", "Donor M1"}, {"DM2", "Donor M2"}, {"DM3", "Donor M3"}};
        int[] umurAmbil = {10, 20, 5}; // hari sebelum HARI; FEFO: -20, -10, -5
        for (int i = 0; i < donor.length; i++) {
            service.daftarPendonor(new Pendonor(donor[i][0], donor[i][1],
                    HARI.minusYears(30), 60, GolonganDarah.O, Rhesus.POSITIF));
            service.buatJadwal("JM3" + i, donor[i][0], HARI.minusDays(umurAmbil[i]).atTime(9, 0), "UDD");
            service.terimaDonasi("JM3" + i, new WholeBlood("KM3" + i, donor[i][0],
                    GolonganDarah.O, Rhesus.POSITIF, HARI.minusDays(umurAmbil[i]), 4.0));
        }
        service.daftarRumahSakit("RSM02", "RS Distribusi MySQL", "Jl. Uji");
        service.ajukanPermintaan("REQM02", "RSM02", Prioritas.DARURAT_KRITIS,
                JenisKomponen.WHOLE_BLOOD, GolonganDarah.O, Rhesus.POSITIF, 2);
        DistribusiDarah hasil = service.prosesDistribusi();
        List<String> kodeKeluar = new ArrayList<>();
        for (KomponenDarah k : hasil.getKantong()) {
            kodeKeluar.add(k.getKode());
        }
        pastikan(kodeKeluar.equals(List.of("KM31", "KM30")),
                "FEFO harus memilih KM31 (ambil -20) lalu KM30 (ambil -10), got " + kodeKeluar);

        // Buka ulang layanan dari MySQL: distribusi, status, dan riwayat harus bertahan.
        BankDarahService lagi = BankDarahService.buka(storage, JAM_TETAP);
        BankDarah s = lagi.getSnapshot();
        pastikan(s.getRiwayatDistribusi().size() == 1, "Riwayat distribusi bertahan");
        DistribusiDarah riwayat = s.getRiwayatDistribusi().get(0);
        pastikan(riwayat.getId().equals(hasil.getId()), "ID distribusi bertahan");
        List<String> kodeRiwayat = new ArrayList<>();
        for (KomponenDarah k : riwayat.getKantong()) {
            kodeRiwayat.add(k.getKode());
            pastikan(k.getStatus() == StatusKantong.TERDISTRIBUSI,
                    "Kantong riwayat harus TERDISTRIBUSI setelah dimuat");
        }
        pastikan(kodeRiwayat.equals(kodeKeluar), "Kantong dan urutan FEFO tercatat pada riwayat");
        pastikan(s.cariPermintaan("REQM02").orElseThrow().getStatus() == StatusPermintaan.TERPENUHI,
                "Status TERPENUHI bertahan");
        // Distribusi berikutnya melanjutkan penomoran DIST-0002.
        lagi.ajukanPermintaan("REQM03", "RSM02", Prioritas.REGULER,
                JenisKomponen.WHOLE_BLOOD, GolonganDarah.O, Rhesus.POSITIF, 1);
        DistribusiDarah kedua = lagi.prosesDistribusi();
        pastikan(kedua.getId().equals("DIST-0002"), "Counter distribusi berlanjut setelah dimuat");
        pastikan(kedua.getKantong().get(0).getKode().equals("KM32"), "Sisa kantong KM32 keluar terakhir");
    }

    private static void m04GagalSimpanRollback() throws Exception {
        MySqlStorage storage = penyimpananUji();
        BankDarahService service = BankDarahService.buka(storage, JAM_TETAP);
        BankDarah sebelum = service.getSnapshot();
        // Suntik kegagalan di tengah transaksi: trigger menolak INSERT item_permintaan.
        // Skema tetap utuh sehingga pastikanSkema tidak memperbaikinya; kegagalan baru
        // muncul saat batch INSERT berjalan, setelah DELETE, untuk menguji rollback.
        KoneksiDb cfgUji = storage.getKoneksi();
        try (Connection c = cfgUji.bukaKoneksi(); Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TRIGGER tolak_item_uji BEFORE INSERT ON item_permintaan "
                    + "FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Suntikan gagal simpan (uji M04)'");
        }
        boolean gagalSimpan = false;
        try {
            service.daftarRumahSakit("RSM04", "RS Gagal Simpan", "Jl. Uji");
        } catch (PenyimpananException e) {
            gagalSimpan = true;
        }
        pastikan(gagalSimpan, "Simpan dengan trigger penolak harus melempar PenyimpananException");
        // Keadaan aktif tidak berubah (RS baru tidak boleh muncul).
        pastikan(service.getSnapshot().cariRumahSakit("RSM04").isEmpty(),
                "Keadaan aktif tetap setelah gagal simpan");
        pastikan(service.getSnapshot().getSemuaStok().size() == sebelum.getSemuaStok().size(),
                "Stok aktif tetap setelah gagal simpan");
        // Isi basis data tetap seperti sebelum transaksi gagal (rollback).
        BankDarah diDb = storage.muat();
        pastikan(diDb.cariRumahSakit("RSM04").isEmpty(), "Basis data tidak berisi perubahan gagal");
        pastikan(diDb.getSemuaStok().size() == sebelum.getSemuaStok().size(),
                "Isi basis data tetap utuh setelah rollback");
        pastikan(diDb.getSemuaPermintaan().size() == sebelum.getSemuaPermintaan().size(),
                "Permintaan di basis data tetap utuh setelah rollback");
        try (Connection c = cfgUji.bukaKoneksi(); Statement s = c.createStatement()) {
            s.executeUpdate("DROP TRIGGER IF EXISTS tolak_item_uji");
        }
    }

    private static void m05StatusHistoris() throws Exception {
        MySqlStorage storage = penyimpananUji();
        BankDarahService service = layananKosongMySql(storage);
        service.daftarPendonor(new Pendonor("DM5", "Donor Plasma",
                HARI.minusYears(29), 58, GolonganDarah.A, Rhesus.NEGATIF));
        service.buatJadwal("JM5", "DM5", HARI.minusDays(8).atTime(9, 0), "UDD");
        service.terimaDonasi("JM5", new PlasmaDarah("PM5", "DM5",
                GolonganDarah.A, Rhesus.NEGATIF, HARI.minusDays(8), -25.0));
        service.daftarRumahSakit("RSM05", "RS Historis", "Jl. Uji");
        service.ajukanPermintaan("REQM05A", "RSM05", Prioritas.REGULER,
                JenisKomponen.WHOLE_BLOOD, GolonganDarah.O, Rhesus.POSITIF, 1);
        service.ajukanPermintaan("REQM05B", "RSM05", Prioritas.MENDESAK,
                JenisKomponen.PLASMA, GolonganDarah.A, Rhesus.NEGATIF, 1);
        service.batalkanPermintaan("REQM05A", "Batal uji MySQL");
        service.prosesDistribusi(); // memenuhi REQM05B (satu-satunya MENUNGGU)
        BankDarah hasil = storage.muat();
        pastikan(hasil.cariPermintaan("REQM05A").orElseThrow().getStatus() == StatusPermintaan.DIBATALKAN,
                "DIBATALKAN kembali benar");
        pastikan(hasil.cariPermintaan("REQM05A").orElseThrow().getCatatanStatus()
                .equals("Batal uji MySQL"), "Catatan pembatalan kembali");
        pastikan(hasil.cariPermintaan("REQM05B").orElseThrow().getStatus() == StatusPermintaan.TERPENUHI,
                "TERPENUHI kembali benar");
        pastikan(hasil.lihatBerikutnya().isEmpty(),
                "Permintaan selesai/batal tidak masuk antrean saat dimuat");
        pastikan(hasil.getRiwayatDistribusi().size() == 1, "Riwayat tetap satu");
        pastikan(hasil.cariKantong("PM5").orElseThrow().getStatus() == StatusKantong.TERDISTRIBUSI,
                "Kantong plasma terdistribusi kembali dengan status benar");
    }
}
