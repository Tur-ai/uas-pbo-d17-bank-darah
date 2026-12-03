package test;

import exception.DarahKedaluwarsaException;
import exception.DataTidakValidException;
import exception.GolonganDarahTidakCocokException;
import exception.PendonorTidakLayakException;
import exception.PenyimpananException;
import exception.PermintaanTidakDapatDibatalkanException;
import exception.StokDarahTidakCukupException;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import model.*;
import service.BankDarahService;
import service.KompatibilitasDarah;
import storage.Penyimpanan;
import storage.SerialisasiStorage;

/**
 * Uji modul Anggota 2: permintaan, prioritas, FEFO, pembatalan, penyimpanan, dan seed.
 * Mencakup kasus U05-U12 dan U14 pada rencana pengujian, bagian service dari U13,
 * serta uji integritas transaksi (NF01), overloading pencarian stok, dan bootstrap seed.
 * Runner sederhana tanpa JUnit; keluar dengan kode 1 jika ada yang gagal.
 * Anggota 3 dapat memanggil DistribusiStorageTest.jalankan() dari SistemBankDarahTest.
 */
public class DistribusiStorageTest {
    private static int lulus = 0;
    private static int gagal = 0;

    private static final LocalDate HARI = LocalDate.of(2026, 6, 1);
    private static final ZoneId ZONA = ZoneId.of("Asia/Jakarta");
    private static final GolonganDarah O = GolonganDarah.O;
    private static final GolonganDarah A = GolonganDarah.A;
    private static final GolonganDarah B = GolonganDarah.B;
    private static final GolonganDarah AB = GolonganDarah.AB;
    private static final Rhesus POSITIF = Rhesus.POSITIF;
    private static final Rhesus NEGATIF = Rhesus.NEGATIF;
    private static final JenisKomponen WB = JenisKomponen.WHOLE_BLOOD;
    private static final JenisKomponen TROMBOSIT = JenisKomponen.TROMBOSIT;
    private static final JenisKomponen PLASMA = JenisKomponen.PLASMA;

    private interface Skenario {
        void jalankan() throws Exception;
    }

    private static void cek(String id, String nama, boolean kondisi) {
        if (kondisi) {
            lulus++;
            System.out.println("PASS " + id + " " + nama);
        } else {
            gagal++;
            System.out.println("FAIL " + id + " " + nama);
        }
    }

    private static void jalankan(String id, Skenario skenario) {
        try {
            skenario.jalankan();
        } catch (Throwable e) {
            gagal++;
            System.out.println("FAIL " + id + " skenario melempar exception: " + e);
        }
    }

    /** Menjalankan aksi dan mengembalikan exception yang diharapkan, atau null jika tidak dilempar. */
    private static <T extends Throwable> T tangkap(Class<T> jenis, Skenario skenario) {
        try {
            skenario.jalankan();
        } catch (Throwable e) {
            if (jenis.isInstance(e)) {
                return jenis.cast(e);
            }
            throw new IllegalStateException("Diharapkan " + jenis.getSimpleName() + " tetapi mendapat " + e, e);
        }
        return null;
    }

    public static int jalankan() {
        lulus = 0;
        gagal = 0;
        jalankan("U05", DistribusiStorageTest::u05UrutanAntrean);
        jalankan("U06", DistribusiStorageTest::u06Fefo);
        jalankan("U07", DistribusiStorageTest::u07KompatibilitasWholeBlood);
        jalankan("U08", DistribusiStorageTest::u08KompatibilitasPlasmaTrombosit);
        jalankan("U09", DistribusiStorageTest::u09StokKurang);
        jalankan("U10", DistribusiStorageTest::u10TidakCocokDanKedaluwarsa);
        jalankan("U11", DistribusiStorageTest::u11SimpanMuat);
        jalankan("U12", DistribusiStorageTest::u12GagalSimpanDanBerkasKorup);
        jalankan("U13", DistribusiStorageTest::u13TerimaDonasi);
        jalankan("U14", DistribusiStorageTest::u14Pembatalan);
        jalankan("NF01", DistribusiStorageTest::nf01IntegritasTransaksi);
        jalankan("PBO", DistribusiStorageTest::pboOverloadingDanSnapshot);
        jalankan("SEED", DistribusiStorageTest::seedDanBootstrap);
        System.out.println("Distribusi/storage: " + lulus + " PASS, " + gagal + " FAIL");
        return gagal;
    }

    public static void main(String[] args) {
        System.exit(jalankan() == 0 ? 0 : 1);
    }

    // ---------------- U05: urutan prioritas, waktu, ID ----------------

    private static void u05UrutanAntrean() throws Exception {
        JamUji jam = new JamUji(HARI.atTime(9, 0));
        BankDarahService s = layananBaru(new PenyimpananMemori(), jam);
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        ajukan(s, jam, "REQ-001", Prioritas.DARURAT_KRITIS, HARI.atTime(9, 10));
        ajukan(s, jam, "REQ-002", Prioritas.DARURAT_KRITIS, HARI.atTime(9, 5));
        ajukan(s, jam, "REQ-003", Prioritas.DARURAT_KRITIS, HARI.atTime(9, 5));
        ajukan(s, jam, "REQ-004", Prioritas.MENDESAK, HARI.atTime(9, 0));
        ajukan(s, jam, "REQ-005", Prioritas.REGULER, HARI.atTime(9, 0));

        BankDarah bank = s.getSnapshot();
        cek("U05", "urgensi, waktu, lalu ID mengurutkan antrean",
                idAntrean(bank).equals(List.of("REQ-002", "REQ-003", "REQ-001", "REQ-004", "REQ-005")));
        cek("U05", "kepala antrean adalah permintaan paling mendesak",
                bank.lihatBerikutnya().orElseThrow().getId().equals("REQ-002"));
        cek("U05", "urgensi dan waktu sama diurutkan menurut ID",
                bank.cariPermintaan("REQ-002").orElseThrow()
                        .compareTo(bank.cariPermintaan("REQ-003").orElseThrow()) < 0);
    }

    // ---------------- U06: FEFO ----------------

    private static void u06Fefo() throws Exception {
        BankDarahService s = layananBaru(new PenyimpananMemori(), new JamUji(HARI.atTime(9, 0)));
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        donasi(s, "K1", "D1", O, POSITIF, HARI.minusDays(10), 4.0);
        donasi(s, "K2", "D2", O, POSITIF, HARI.minusDays(20), 4.0);
        donasi(s, "K3", "D3", O, POSITIF, HARI.minusDays(40), 4.0);
        donasi(s, "K4", "D4", O, POSITIF, HARI.minusDays(5), 4.0);
        donasi(s, "K5", "D5", O, POSITIF, HARI.minusDays(20), 4.0);
        s.ajukanPermintaan("REQ-1", "RS1", Prioritas.REGULER, WB, O, POSITIF, 2);

        DistribusiDarah d = s.prosesDistribusi();
        cek("U06", "FEFO memilih kedaluwarsa terdekat di antara stok layak",
                kodeKantong(d.getKantong()).equals(List.of("K2", "K5")));
        BankDarah bank = s.getSnapshot();
        cek("U06", "kantong kedaluwarsa tidak dipilih dan tetap TERSEDIA",
                bank.cariKantong("K3").orElseThrow().getStatus() == StatusKantong.TERSEDIA);
        cek("U06", "kantong terpilih menjadi TERDISTRIBUSI dan permintaan TERPENUHI",
                bank.cariKantong("K2").orElseThrow().getStatus() == StatusKantong.TERDISTRIBUSI
                        && bank.cariKantong("K5").orElseThrow().getStatus() == StatusKantong.TERDISTRIBUSI
                        && bank.cariPermintaan("REQ-1").orElseThrow().getStatus() == StatusPermintaan.TERPENUHI);
        cek("U06", "kantong yang tidak terpilih tetap TERSEDIA",
                bank.cariKantong("K1").orElseThrow().getStatus() == StatusKantong.TERSEDIA
                        && bank.cariKantong("K4").orElseThrow().getStatus() == StatusKantong.TERSEDIA);

        List<KomponenDarah> campuran = new ArrayList<>();
        campuran.add(new WholeBlood("W1", "D1", O, POSITIF, HARI.minusDays(35), 4.0));
        campuran.add(new Trombosit("T1", "D1", O, POSITIF, HARI.minusDays(5), 22.0, true));
        campuran.add(new WholeBlood("W0", "D1", O, POSITIF, HARI.minusDays(35), 4.0));
        campuran.sort(BankDarahService.URUTAN_FEFO);
        cek("U06", "urutan FEFO: kedaluwarsa, tanggal ambil, lalu kode",
                kodeKantong(campuran).equals(List.of("W0", "W1", "T1")));
    }

    // ---------------- U07: kompatibilitas whole blood ----------------

    private static void u07KompatibilitasWholeBlood() throws Exception {
        GolonganDarah[] gol = {O, A, B, AB};
        boolean[][] harap = {
            {true, true, true, true},
            {false, true, false, true},
            {false, false, true, true},
            {false, false, false, true}
        };
        boolean semua = true;
        for (int d = 0; d < gol.length; d++) {
            for (int r = 0; r < gol.length; r++) {
                semua &= KompatibilitasDarah.cocokABO(WB, gol[d], gol[r]) == harap[d][r];
            }
        }
        cek("U07", "16 pasangan ABO whole blood sesuai model eritrosit", semua);
        cek("U07", "rhesus donor negatif cocok untuk resipien positif dan negatif",
                KompatibilitasDarah.cocokRhesus(WB, NEGATIF, POSITIF)
                        && KompatibilitasDarah.cocokRhesus(WB, NEGATIF, NEGATIF));
        cek("U07", "rhesus donor positif hanya cocok untuk resipien positif",
                KompatibilitasDarah.cocokRhesus(WB, POSITIF, POSITIF)
                        && !KompatibilitasDarah.cocokRhesus(WB, POSITIF, NEGATIF));

        BankDarahService s = layananBaru(new PenyimpananMemori(), new JamUji(HARI.atTime(9, 0)));
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        donasi(s, "K1", "D1", O, POSITIF, HARI.minusDays(10), 4.0);
        donasi(s, "K2", "D2", A, NEGATIF, HARI.minusDays(10), 4.0);
        s.ajukanPermintaan("REQ-1", "RS1", Prioritas.REGULER, WB, A, POSITIF, 1);
        cek("U07", "kantong O+ dipilih untuk resipien A+",
                kodeKantong(s.prosesDistribusi().getKantong()).equals(List.of("K1")));
        s.ajukanPermintaan("REQ-2", "RS1", Prioritas.REGULER, WB, A, NEGATIF, 1);
        cek("U07", "kantong A- dipilih untuk resipien A-",
                kodeKantong(s.prosesDistribusi().getKantong()).equals(List.of("K2")));
    }

    // ---------------- U08: plasma, trombosit, dan jenis berbeda ----------------

    private static void u08KompatibilitasPlasmaTrombosit() throws Exception {
        cek("U08", "plasma AB cocok untuk semua resipien",
                KompatibilitasDarah.cocokABO(PLASMA, AB, O) && KompatibilitasDarah.cocokABO(PLASMA, AB, A)
                        && KompatibilitasDarah.cocokABO(PLASMA, AB, B) && KompatibilitasDarah.cocokABO(PLASMA, AB, AB));
        cek("U08", "plasma O hanya cocok untuk resipien O",
                KompatibilitasDarah.cocokABO(PLASMA, O, O) && !KompatibilitasDarah.cocokABO(PLASMA, O, A)
                        && !KompatibilitasDarah.cocokABO(PLASMA, O, B) && !KompatibilitasDarah.cocokABO(PLASMA, O, AB));
        cek("U08", "plasma A cocok untuk resipien O dan A",
                KompatibilitasDarah.cocokABO(PLASMA, A, O) && KompatibilitasDarah.cocokABO(PLASMA, A, A)
                        && !KompatibilitasDarah.cocokABO(PLASMA, A, B) && !KompatibilitasDarah.cocokABO(PLASMA, A, AB));
        cek("U08", "trombosit harus identik ABO dan rhesus",
                KompatibilitasDarah.cocokABO(TROMBOSIT, A, A) && !KompatibilitasDarah.cocokABO(TROMBOSIT, A, O)
                        && KompatibilitasDarah.cocokRhesus(TROMBOSIT, POSITIF, POSITIF)
                        && !KompatibilitasDarah.cocokRhesus(TROMBOSIT, POSITIF, NEGATIF)
                        && !KompatibilitasDarah.cocokRhesus(TROMBOSIT, NEGATIF, POSITIF));

        WholeBlood wb = new WholeBlood("K1", "D1", O, POSITIF, HARI, 4.0);
        cek("U08", "jenis berbeda tidak pernah cocok",
                !KompatibilitasDarah.cocok(wb, TROMBOSIT, O, POSITIF)
                        && !KompatibilitasDarah.cocok(wb, PLASMA, O, POSITIF));

        BankDarahService s = layananBaru(new PenyimpananMemori(), new JamUji(HARI.atTime(9, 0)));
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        donasi(s, "K1", "D1", O, POSITIF, HARI.minusDays(10), 4.0);
        donasiTrombosit(s, "T1", "D2", O, POSITIF, HARI.minusDays(1));
        s.ajukanPermintaan("REQ-1", "RS1", Prioritas.REGULER, PLASMA, O, POSITIF, 1);
        cek("U08", "permintaan plasma tanpa stok plasma ditolak",
                tangkap(StokDarahTidakCukupException.class, s::prosesDistribusi) != null);
        s.ajukanPermintaan("REQ-2", "RS1", Prioritas.MENDESAK, TROMBOSIT, A, POSITIF, 1);
        cek("U08", "trombosit O+ tidak dipakai untuk resipien A+",
                tangkap(GolonganDarahTidakCocokException.class, s::prosesDistribusi) != null);
    }

    // ---------------- U09: stok tidak cukup ----------------

    private static void u09StokKurang() throws Exception {
        BankDarahService s = layananBaru(new PenyimpananMemori(), new JamUji(HARI.atTime(9, 0)));
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        donasi(s, "K1", "D1", O, POSITIF, HARI.minusDays(10), 4.0);
        donasi(s, "K2", "D2", O, POSITIF, HARI.minusDays(12), 4.0);
        donasi(s, "K3", "D3", O, POSITIF, HARI.minusDays(45), 4.0);
        s.ajukanPermintaan("REQ-1", "RS1", Prioritas.DARURAT_KRITIS, WB, O, POSITIF, 3);
        s.ajukanPermintaan("REQ-2", "RS1", Prioritas.REGULER, WB, O, POSITIF, 1);
        String sebelum = ringkasan(s.getSnapshot());

        StokDarahTidakCukupException e = tangkap(StokDarahTidakCukupException.class, s::prosesDistribusi);
        cek("U09", "permintaan melebihi stok layak kompatibel ditolak", e != null);
        cek("U09", "pesan menjelaskan jumlah diminta dan stok layak",
                e != null && e.getMessage().contains("diminta 3") && e.getMessage().contains("layak 2"));
        cek("U09", "stok, antrean, dan riwayat aktif tetap", ringkasan(s.getSnapshot()).equals(sebelum));
        cek("U09", "kekurangan stok tidak melompati kepala antrean",
                s.getSnapshot().lihatBerikutnya().orElseThrow().getId().equals("REQ-1"));
    }

    // ---------------- U10: darah tidak cocok dan darah kedaluwarsa ----------------

    private static void u10TidakCocokDanKedaluwarsa() throws Exception {
        BankDarahService s = layananBaru(new PenyimpananMemori(), new JamUji(HARI.atTime(9, 0)));
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        donasi(s, "K1", "D1", A, POSITIF, HARI.minusDays(10), 4.0);
        donasi(s, "K2", "D2", A, POSITIF, HARI.minusDays(12), 4.0);
        s.ajukanPermintaan("REQ-1", "RS1", Prioritas.REGULER, WB, B, POSITIF, 1);
        String sebelum = ringkasan(s.getSnapshot());
        cek("U10", "stok ada tetapi darah tidak cocok ditolak",
                tangkap(GolonganDarahTidakCocokException.class, s::prosesDistribusi) != null);
        cek("U10", "keadaan aktif tetap saat darah tidak cocok", ringkasan(s.getSnapshot()).equals(sebelum));

        BankDarahService t = layananBaru(new PenyimpananMemori(), new JamUji(HARI.atTime(9, 0)));
        t.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        donasi(t, "K1", "D1", O, POSITIF, HARI.minusDays(40), 4.0);
        donasi(t, "K2", "D2", O, POSITIF, HARI.minusDays(50), 4.0);
        t.ajukanPermintaan("REQ-1", "RS1", Prioritas.REGULER, WB, O, POSITIF, 1);
        String sebelumKedaluwarsa = ringkasan(t.getSnapshot());
        DarahKedaluwarsaException k = tangkap(DarahKedaluwarsaException.class, t::prosesDistribusi);
        cek("U10", "seluruh stok kompatibel kedaluwarsa ditolak", k != null);
        cek("U10", "pesan menjelaskan bahwa stok kedaluwarsa",
                k != null && k.getMessage().contains("kedaluwarsa"));
        cek("U10", "keadaan aktif tetap saat stok kedaluwarsa",
                ringkasan(t.getSnapshot()).equals(sebelumKedaluwarsa));
    }

    // ---------------- U11: simpan lalu muat ----------------

    private static void u11SimpanMuat() throws Exception {
        Path dir = Files.createTempDirectory("bank-darah-uji");
        try {
            JamUji jam = new JamUji(HARI.atTime(9, 0));
            BankDarahService s = new BankDarahService(new SerialisasiStorage(dir), jam, new BankDarah());
            s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
            s.daftarRumahSakit("RS2", "RS B", "Jl. Uji 2");
            donasi(s, "K1", "D1", O, POSITIF, HARI.minusDays(10), 4.0);
            donasi(s, "K2", "D2", A, POSITIF, HARI.minusDays(12), 4.0);
            donasiTrombosit(s, "T1", "D3", AB, POSITIF, HARI.minusDays(1));
            s.ubahKondisi("K2", 5.0, false, true);
            s.ajukanPermintaan("REQ-1", "RS1", Prioritas.DARURAT_KRITIS, WB, O, POSITIF, 1);
            s.ajukanPermintaan("REQ-2", "RS2", Prioritas.REGULER, WB, A, POSITIF, 1);
            s.ajukanPermintaan("REQ-3", "RS1", Prioritas.MENDESAK, TROMBOSIT, AB, POSITIF, 1);
            s.prosesDistribusi();
            s.batalkanPermintaan("REQ-2", "uji batal");
            String sebelum = ringkasan(s.getSnapshot());

            BankDarahService t = BankDarahService.buka(new SerialisasiStorage(dir), jam);
            cek("U11", "pendonor, jadwal, stok, RS, permintaan, antrean, dan riwayat kembali sama",
                    sebelum.equals(ringkasan(t.getSnapshot())));
            cek("U11", "antrean hasil muat hanya berisi permintaan MENUNGGU",
                    idAntrean(t.getSnapshot()).equals(List.of("REQ-3")));
            cek("U11", "status, catatan, dan item permintaan kembali sama",
                    t.getSnapshot().cariPermintaan("REQ-2").orElseThrow().getStatus() == StatusPermintaan.DIBATALKAN
                            && t.getSnapshot().cariPermintaan("REQ-2").orElseThrow().getCatatanStatus().equals("uji batal")
                            && t.getSnapshot().cariPermintaan("REQ-1").orElseThrow().getStatus() == StatusPermintaan.TERPENUHI);
            cek("U11", "layanan hasil muat dapat melanjutkan distribusi",
                    t.prosesDistribusi().getPermintaan().getId().equals("REQ-3"));
        } finally {
            hapusFolder(dir);
        }
    }

    // ---------------- U12: gagal simpan dan berkas korup ----------------

    private static void u12GagalSimpanDanBerkasKorup() throws Exception {
        PenyimpananMemori memori = new PenyimpananMemori();
        BankDarahService s = layananBaru(memori, new JamUji(HARI.atTime(9, 0)));
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        String sebelum = ringkasan(s.getSnapshot());
        memori.gagalSimpan = true;
        cek("U12", "gagal simpan melempar PenyimpananException",
                tangkap(PenyimpananException.class,
                        () -> s.ajukanPermintaan("REQ-1", "RS1", Prioritas.REGULER, WB, O, POSITIF, 1)) != null);
        cek("U12", "keadaan aktif tidak berubah saat simpan gagal", ringkasan(s.getSnapshot()).equals(sebelum));
        memori.gagalSimpan = false;
        s.ajukanPermintaan("REQ-1", "RS1", Prioritas.REGULER, WB, O, POSITIF, 1);
        cek("U12", "perubahan tersimpan setelah penyimpanan pulih",
                memori.jumlahSimpan == 2 && s.getSnapshot().cariPermintaan("REQ-1").isPresent());

        Path bukanFolder = Files.createTempFile("bukan-folder", ".txt");
        try {
            cek("U12", "SerialisasiStorage melempar PenyimpananException saat gagal menulis",
                    tangkap(PenyimpananException.class,
                            () -> new SerialisasiStorage(bukanFolder).simpan(new BankDarah())) != null);
        } finally {
            Files.deleteIfExists(bukanFolder);
        }

        Path dir = Files.createTempDirectory("bank-darah-korup");
        try {
            Path berkas = dir.resolve("bank-darah.ser");
            byte[] isi = "ini bukan data serialisasi".getBytes(StandardCharsets.UTF_8);
            Files.write(berkas, isi);
            cek("U12", "berkas korup ditolak saat dimuat",
                    tangkap(PenyimpananException.class,
                            () -> BankDarahService.buka(new SerialisasiStorage(dir),
                                    new JamUji(HARI.atTime(9, 0)))) != null);
            cek("U12", "berkas korup tidak ditimpa seed", Arrays.equals(Files.readAllBytes(berkas), isi));
        } finally {
            hapusFolder(dir);
        }
    }

    // ---------------- U13: skrining dan penerimaan donasi ----------------

    private static void u13TerimaDonasi() throws Exception {
        BankDarahService s = layananBaru(new PenyimpananMemori(), new JamUji(HARI.atTime(9, 0)));
        s.daftarPendonor(new Pendonor("D1", "Layak", HARI.minusYears(30), 60, O, POSITIF));
        s.buatJadwal("J1", "D1", HARI.atTime(8, 0), "UDD Uji");
        s.terimaDonasi("J1", new WholeBlood("K1", "D1", O, POSITIF, HARI, 4.0));
        BankDarah bank = s.getSnapshot();
        cek("U13", "stok bertambah tepat sekali", bank.getSemuaStok().size() == 1);
        cek("U13", "jadwal selesai dan donasi terakhir tercatat",
                bank.cariJadwal("J1").orElseThrow().isSelesai()
                        && HARI.equals(bank.cariPendonor("D1").orElseThrow().getDonasiTerakhir()));
        cek("U13", "penerimaan ulang ditolak",
                tangkap(DataTidakValidException.class,
                        () -> s.terimaDonasi("J1", new WholeBlood("K2", "D1", O, POSITIF, HARI, 4.0))) != null);
        cek("U13", "stok tidak bertambah setelah penolakan", s.getSnapshot().getSemuaStok().size() == 1);

        s.daftarPendonor(new Pendonor("D2", "Muda", HARI.minusYears(16), 60, A, POSITIF));
        s.buatJadwal("J2", "D2", HARI.atTime(8, 0), "UDD Uji");
        cek("U13", "pendonor tidak layak ditolak dengan PendonorTidakLayakException",
                tangkap(PendonorTidakLayakException.class,
                        () -> s.terimaDonasi("J2", new WholeBlood("K3", "D2", A, POSITIF, HARI, 4.0))) != null);
        cek("U13", "jadwal dan stok tetap setelah penolakan skrining",
                !s.getSnapshot().cariJadwal("J2").orElseThrow().isSelesai()
                        && s.getSnapshot().getSemuaStok().size() == 1);

        s.daftarPendonor(new Pendonor("D3", "Lain", HARI.minusYears(30), 60, B, NEGATIF));
        s.buatJadwal("J3", "D3", HARI.atTime(8, 0), "UDD Uji");
        cek("U13", "kantong dari donor lain ditolak",
                tangkap(DataTidakValidException.class,
                        () -> s.terimaDonasi("J3", new WholeBlood("K4", "D1", B, NEGATIF, HARI, 4.0))) != null);
        cek("U13", "golongan kantong tidak sesuai pendonor ditolak",
                tangkap(DataTidakValidException.class,
                        () -> s.terimaDonasi("J3", new WholeBlood("K5", "D3", A, POSITIF, HARI, 4.0))) != null);
    }

    // ---------------- U14: pembatalan permintaan ----------------

    private static void u14Pembatalan() throws Exception {
        BankDarahService s = layananBaru(new PenyimpananMemori(), new JamUji(HARI.atTime(9, 0)));
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        donasi(s, "K1", "D1", O, POSITIF, HARI.minusDays(10), 4.0);
        s.ajukanPermintaan("REQ-1", "RS1", Prioritas.DARURAT_KRITIS, WB, O, POSITIF, 1);
        s.ajukanPermintaan("REQ-2", "RS1", Prioritas.REGULER, WB, O, POSITIF, 1);

        s.batalkanPermintaan("REQ-1", "pasien membaik");
        BankDarah bank = s.getSnapshot();
        PermintaanDarah batal = bank.cariPermintaan("REQ-1").orElseThrow();
        cek("U14", "status menjadi DIBATALKAN dan catatan disimpan",
                batal.getStatus() == StatusPermintaan.DIBATALKAN
                        && batal.getCatatanStatus().equals("pasien membaik"));
        cek("U14", "permintaan batal keluar dari antrean", idAntrean(bank).equals(List.of("REQ-2")));
        cek("U14", "pembatalan tidak mengeluarkan kantong",
                bank.getRiwayatDistribusi().isEmpty()
                        && bank.cariKantong("K1").orElseThrow().getStatus() == StatusKantong.TERSEDIA);
        cek("U14", "catatan permintaan batal tetap tersimpan", bank.getSemuaPermintaan().size() == 2);
        cek("U14", "ID permintaan tidak ada ditolak",
                tangkap(DataTidakValidException.class, () -> s.batalkanPermintaan("REQ-9")) != null);
        cek("U14", "pembatalan ulang permintaan yang sudah dibatalkan ditolak",
                tangkap(PermintaanTidakDapatDibatalkanException.class,
                        () -> s.batalkanPermintaan("REQ-1")) != null);

        s.prosesDistribusi();
        cek("U14", "pembatalan permintaan yang sudah terpenuhi ditolak",
                tangkap(PermintaanTidakDapatDibatalkanException.class,
                        () -> s.batalkanPermintaan("REQ-2")) != null);
    }

    // ---------------- NF01: integritas transaksi ----------------

    private static void nf01IntegritasTransaksi() throws Exception {
        JamUji jam = new JamUji(HARI.atTime(9, 0));
        BankDarahService s = layananBaru(new PenyimpananMemori(), jam);
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        donasi(s, "K1", "D1", O, POSITIF, HARI.minusDays(10), 4.0);
        donasi(s, "K2", "D2", O, POSITIF, HARI.minusDays(12), 4.0);
        donasiTrombosit(s, "T1", "D3", AB, POSITIF, HARI.minusDays(1));

        BankDarah awal = s.getSnapshot();
        RumahSakit rs = awal.cariRumahSakit("RS1").orElseThrow();
        awal.ajukanPermintaan(new PermintaanDarah("REQ-1", rs, Prioritas.DARURAT_KRITIS, HARI.atTime(8, 0),
                new ItemPermintaan(WB, O, POSITIF, 2), new ItemPermintaan(TROMBOSIT, AB, POSITIF, 1)));
        awal.ajukanPermintaan(new PermintaanDarah("REQ-2", rs, Prioritas.REGULER, HARI.atTime(8, 30),
                new ItemPermintaan(WB, O, POSITIF, 1)));
        BankDarahService t = new BankDarahService(new PenyimpananMemori(), jam, awal);
        DistribusiDarah d = t.prosesDistribusi();
        cek("NF01", "permintaan multi-item dipenuhi seluruhnya",
                d.getPermintaan().getId().equals("REQ-1") && d.getJumlahKantong() == 3);

        BankDarah awal2 = s.getSnapshot();
        awal2.ajukanPermintaan(new PermintaanDarah("REQ-3", rs, Prioritas.DARURAT_KRITIS, HARI.atTime(8, 0),
                new ItemPermintaan(WB, O, POSITIF, 1), new ItemPermintaan(TROMBOSIT, AB, POSITIF, 2)));
        BankDarahService u = new BankDarahService(new PenyimpananMemori(), jam, awal2);
        String sebelum = ringkasan(u.getSnapshot());
        cek("NF01", "pemenuhan parsial ditolak",
                tangkap(StokDarahTidakCukupException.class, u::prosesDistribusi) != null);
        cek("NF01", "tidak ada kantong yang keluar saat satu item kurang",
                ringkasan(u.getSnapshot()).equals(sebelum));
    }

    // ---------------- PBO: overloading, snapshot, dan validasi masukan ----------------

    private static void pboOverloadingDanSnapshot() throws Exception {
        BankDarahService s = layananBaru(new PenyimpananMemori(), new JamUji(HARI.atTime(9, 0)));
        s.daftarRumahSakit("RS1", "RSUD Uji", "Jl. Uji");
        donasi(s, "K1", "D1", O, POSITIF, HARI.minusDays(10), 4.0);
        donasi(s, "K2", "D2", A, POSITIF, HARI.minusDays(40), 4.0);
        donasi(s, "K3", "D3", O, POSITIF, HARI.minusDays(5), 4.0);

        cek("PBO", "cariStok(kata kunci) mencari kode dan ID pendonor",
                kodeKantong(s.cariStok("k1")).equals(List.of("K1"))
                        && kodeKantong(s.cariStok("d3")).equals(List.of("K3")));
        cek("PBO", "cariStok(jenis, golongan, rhesus) menyaring dengan tepat",
                kodeKantong(s.cariStok(WB, O, POSITIF)).equals(List.of("K1", "K3")));
        cek("PBO", "cariStok(..., hanyaLayak) menyaring stok yang layak",
                kodeKantong(s.cariStok(WB, null, null, true)).equals(List.of("K1", "K3"))
                        && kodeKantong(s.cariStok(WB, null, null, false)).size() == 3);

        BankDarah snapshot = s.getSnapshot();
        snapshot.cariKantong("K1").orElseThrow().tandaiTerdistribusi();
        cek("PBO", "snapshot tidak menjadi jalur perubahan keadaan aktif",
                s.getSnapshot().cariKantong("K1").orElseThrow().getStatus() == StatusKantong.TERSEDIA);
        cek("PBO", "daftar pada snapshot tidak dapat diubah",
                tangkap(UnsupportedOperationException.class, () -> snapshot.getSemuaStok().clear()) != null);

        s.ajukanPermintaan("REQ-2", "RS1", Prioritas.REGULER, WB, O, POSITIF, 1);
        BankDarah keadaan = s.getSnapshot();
        cek("PBO", "permintaan menunjuk rumah sakit yang sama dengan daftar RS",
                keadaan.cariPermintaan("REQ-2").orElseThrow().getRumahSakit()
                        == keadaan.cariRumahSakit("RS1").orElseThrow());

        cek("PBO", "masukan tidak valid menjadi DataTidakValidException",
                tangkap(DataTidakValidException.class, () -> s.daftarRumahSakit("", "Tanpa ID", "x")) != null
                        && tangkap(DataTidakValidException.class,
                                () -> s.ajukanPermintaan("REQ-1", "RS1", Prioritas.REGULER, WB, O, POSITIF, 0)) != null
                        && tangkap(DataTidakValidException.class,
                                () -> s.buatJadwal("J1", "D1", null, "UDD Uji")) != null);
        cek("PBO", "rumah sakit belum terdaftar dan ID ganda ditolak",
                tangkap(DataTidakValidException.class,
                        () -> s.ajukanPermintaan("REQ-1", "RS9", Prioritas.REGULER, WB, O, POSITIF, 1)) != null
                        && tangkap(DataTidakValidException.class,
                                () -> s.daftarRumahSakit("RS1", "Ganda", "x")) != null);
    }

    // ---------------- SEED: bootstrap dan seed ----------------

    private static void seedDanBootstrap() throws Exception {
        Path dir = Files.createTempDirectory("bank-darah-seed");
        try {
            JamUji jam = new JamUji(HARI.atTime(9, 0));
            BankDarahService s = BankDarahService.buka(new SerialisasiStorage(dir), jam);
            BankDarah bank = s.getSnapshot();
            cek("SEED", "seed membentuk pendonor, stok, RS, dan permintaan",
                    !bank.getSemuaPendonor().isEmpty() && !bank.getSemuaStok().isEmpty()
                            && !bank.getSemuaRumahSakit().isEmpty() && !bank.getSemuaPermintaan().isEmpty());
            cek("SEED", "berkas seed tersimpan", Files.exists(dir.resolve("bank-darah.ser")));
            cek("SEED", "antrean seed terurut menurut prioritas",
                    idAntrean(bank).equals(List.of("REQ-0002", "REQ-0003", "REQ-0004")));
            cek("SEED", "seed memiliki stok kedaluwarsa dan hampir kedaluwarsa",
                    !bank.getStokKedaluwarsa(HARI).isEmpty()
                            && !bank.getStokSegeraKedaluwarsa(HARI, 7).isEmpty());

            s.ajukanPermintaan("REQ-0099", "RS001", Prioritas.REGULER, PLASMA, A, POSITIF, 1);
            BankDarahService t = BankDarahService.buka(new SerialisasiStorage(dir), jam);
            cek("SEED", "pembukaan kedua memuat berkas, bukan membentuk seed ulang",
                    t.getSnapshot().cariPermintaan("REQ-0099").isPresent());
            DistribusiDarah d = t.prosesDistribusi();
            cek("SEED", "distribusi pertama pada seed memenuhi permintaan darurat dengan FEFO",
                    d.getPermintaan().getId().equals("REQ-0002")
                            && kodeKantong(d.getKantong()).equals(List.of("K005", "K001")));
        } finally {
            hapusFolder(dir);
        }
    }

    // ---------------- Alat bantu ----------------

    /** Clock uji yang waktunya dapat diatur ulang. */
    private static final class JamUji extends Clock {
        private Instant sekarang;

        JamUji(LocalDateTime waktu) {
            this.sekarang = waktu.atZone(ZONA).toInstant();
        }

        void atur(LocalDateTime waktu) {
            this.sekarang = waktu.atZone(ZONA).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return ZONA;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return sekarang;
        }
    }

    /** Penyimpanan di memori untuk menguji service tanpa menyentuh berkas. */
    private static final class PenyimpananMemori implements Penyimpanan {
        private BankDarah data;
        boolean gagalSimpan;
        int jumlahSimpan;

        @Override
        public boolean adaData() {
            return data != null;
        }

        @Override
        public void simpan(BankDarah bank) throws PenyimpananException {
            if (gagalSimpan) {
                throw new PenyimpananException("Simulasi gagal menyimpan data.");
            }
            data = bank.salin();
            jumlahSimpan++;
        }

        @Override
        public BankDarah muat() throws PenyimpananException {
            if (data == null) {
                throw new PenyimpananException("Belum ada data tersimpan.");
            }
            return data.salin();
        }
    }

    private static BankDarahService layananBaru(Penyimpanan penyimpanan, Clock jam) {
        return new BankDarahService(penyimpanan, jam, new BankDarah());
    }

    private static void ajukan(BankDarahService s, JamUji jam, String id, Prioritas prioritas,
                               LocalDateTime waktu) throws Exception {
        jam.atur(waktu);
        s.ajukanPermintaan(id, "RS1", prioritas, WB, O, POSITIF, 1);
    }

    private static void donasi(BankDarahService s, String kode, String idDonor, GolonganDarah gol,
                               Rhesus rh, LocalDate ambil, double suhu) throws Exception {
        s.daftarPendonor(new Pendonor(idDonor, "Donor " + idDonor, HARI.minusYears(30), 60, gol, rh));
        s.buatJadwal("J-" + kode, idDonor, ambil.atTime(8, 0), "UDD Uji");
        s.terimaDonasi("J-" + kode, new WholeBlood(kode, idDonor, gol, rh, ambil, suhu));
    }

    private static void donasiTrombosit(BankDarahService s, String kode, String idDonor, GolonganDarah gol,
                                        Rhesus rh, LocalDate ambil) throws Exception {
        s.daftarPendonor(new Pendonor(idDonor, "Donor " + idDonor, HARI.minusYears(30), 60, gol, rh));
        s.buatJadwal("J-" + kode, idDonor, ambil.atTime(8, 0), "UDD Uji");
        s.terimaDonasi("J-" + kode, new Trombosit(kode, idDonor, gol, rh, ambil, 22.0, true));
    }

    private static List<String> kodeKantong(List<KomponenDarah> kantong) {
        List<String> hasil = new ArrayList<>();
        for (KomponenDarah k : kantong) {
            hasil.add(k.getKode());
        }
        return hasil;
    }

    private static List<String> idAntrean(BankDarah bank) {
        List<String> hasil = new ArrayList<>();
        for (PermintaanDarah p : bank.daftarAntreanTerurut()) {
            hasil.add(p.getId());
        }
        return hasil;
    }

    /** Ringkasan tekstual seluruh keadaan; dipakai untuk membandingkan keadaan sebelum dan sesudah. */
    private static String ringkasan(BankDarah bank) {
        StringBuilder sb = new StringBuilder();
        // String.valueOf dipakai untuk tipe objek agar teks ringkasan tidak bergantung
        // pada alamat memori objek hasil salinan.
        for (Pendonor p : bank.getSemuaPendonor()) {
            sb.append("P|").append(p.getId()).append('|').append(p.getNama()).append('|')
                    .append(p.getBerat()).append('|')
                    .append(String.valueOf(p.getDonasiTerakhir())).append('\n');
        }
        for (JadwalDonor j : bank.getSemuaJadwal()) {
            sb.append("J|").append(j.getId()).append('|').append(j.getIdDonor()).append('|')
                    .append(String.valueOf(j.getWaktu())).append('|').append(j.getLokasi()).append('|')
                    .append(j.isSelesai()).append('\n');
        }
        for (KomponenDarah k : bank.getSemuaStok()) {
            sb.append("K|").append(k.getKode()).append('|').append(k.getIdDonor()).append('|')
                    .append(String.valueOf(k.getJenis())).append('|')
                    .append(String.valueOf(k.getGolongan())).append('|')
                    .append(String.valueOf(k.getRhesus())).append('|')
                    .append(String.valueOf(k.getTanggalAmbil())).append('|')
                    .append(k.getSuhu()).append('|').append(String.valueOf(k.getStatus()));
            if (k instanceof Trombosit t) {
                sb.append("|agitasi=").append(t.isAgitasiAktif());
            }
            sb.append('\n');
        }
        for (RumahSakit r : bank.getSemuaRumahSakit()) {
            sb.append("R|").append(r.getId()).append('|').append(r.getNama()).append('|')
                    .append(r.getAlamat()).append('\n');
        }
        for (PermintaanDarah p : bank.getSemuaPermintaan()) {
            sb.append("Q|").append(p.getId()).append('|').append(p.getRumahSakit().getId()).append('|')
                    .append(String.valueOf(p.getPrioritas())).append('|')
                    .append(String.valueOf(p.getWaktuMasuk())).append('|')
                    .append(String.valueOf(p.getStatus())).append('|')
                    .append(String.valueOf(p.getCatatanStatus())).append('|')
                    .append(String.valueOf(p.getItems())).append('\n');
        }
        for (PermintaanDarah p : bank.daftarAntreanTerurut()) {
            sb.append("A|").append(String.valueOf(p.getId())).append('\n');
        }
        for (DistribusiDarah d : bank.getRiwayatDistribusi()) {
            sb.append("D|").append(String.valueOf(d.getId())).append('|')
                    .append(String.valueOf(d.getWaktu())).append('|')
                    .append(d.getPermintaan().getId()).append('|')
                    .append(String.valueOf(kodeKantong(d.getKantong()))).append('\n');
        }
        return sb.toString();
    }

    private static void hapusFolder(Path dir) throws IOException {
        File[] isi = dir.toFile().listFiles();
        if (isi != null) {
            for (File f : isi) {
                f.delete();
            }
        }
        Files.deleteIfExists(dir);
    }
}
