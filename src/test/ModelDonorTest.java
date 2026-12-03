package test;

import exception.PendonorTidakLayakException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import model.*;

/**
 * Uji unit modul Anggota 1 (kasus U01-U04 dan bagian model dari U13).
 * Runner sederhana tanpa JUnit; keluar dengan kode 1 jika ada yang gagal.
 * Anggota 3 dapat memanggil ModelDonorTest.jalankan() dari SistemBankDarahTest.
 */
public class ModelDonorTest {
    private static int lulus = 0;
    private static int gagal = 0;

    private static void cek(String id, String nama, boolean kondisi) {
        if (kondisi) { lulus++; System.out.println("PASS " + id + " " + nama); }
        else { gagal++; System.out.println("FAIL " + id + " " + nama); }
    }

    private static final LocalDate AMBIL = LocalDate.of(2026, 1, 1);

    public static int jalankan() {
        u01WholeBlood();
        u02Trombosit();
        u03Plasma();
        u04BatasDonor();
        u13JadwalDanPolimorfisme();
        System.out.println("Model: " + lulus + " PASS, " + gagal + " FAIL");
        return gagal;
    }

    private static void u01WholeBlood() {
        WholeBlood w = new WholeBlood("K1", "D1", GolonganDarah.O, Rhesus.POSITIF, AMBIL, 4.0);
        cek("U01", "WB kedaluwarsa = ambil + 35 hari", w.hitungMasaKedaluwarsa().equals(AMBIL.plusDays(35)));
        cek("U01", "WB layak sehari sebelum kedaluwarsa", w.cekKelayakanDistribusi(AMBIL.plusDays(34)));
        cek("U01", "WB tidak layak tepat pada kedaluwarsa (eksklusif)", !w.cekKelayakanDistribusi(AMBIL.plusDays(35)));
        cek("U01", "WB tidak layak sebelum tanggal ambil", !w.cekKelayakanDistribusi(AMBIL.minusDays(1)));
        for (double[] kasus : new double[][]{{2.0, 1}, {6.0, 1}, {1.9, 0}, {6.1, 0}}) {
            WholeBlood x = new WholeBlood("K2", "D1", GolonganDarah.A, Rhesus.NEGATIF, AMBIL, kasus[0]);
            cek("U01", "WB suhu " + kasus[0], x.cekKelayakanDistribusi(AMBIL) == (kasus[1] == 1));
        }
    }

    private static void u02Trombosit() {
        Trombosit t = new Trombosit("T1", "D1", GolonganDarah.B, Rhesus.POSITIF, AMBIL, 22.0, true);
        cek("U02", "Trombosit kedaluwarsa = ambil + 5 hari", t.hitungMasaKedaluwarsa().equals(AMBIL.plusDays(5)));
        cek("U02", "Trombosit layak hari ke-4", t.cekKelayakanDistribusi(AMBIL.plusDays(4)));
        cek("U02", "Trombosit tidak layak hari ke-5", !t.cekKelayakanDistribusi(AMBIL.plusDays(5)));
        t.ubahKondisi(22.0, false, false);
        cek("U02", "Trombosit tidak layak saat agitasi mati", !t.cekKelayakanDistribusi(AMBIL));
        t.ubahKondisi(22.0, true, false);
        cek("U02", "Trombosit layak lagi saat agitasi aktif", t.cekKelayakanDistribusi(AMBIL));
        for (double[] kasus : new double[][]{{20.0, 1}, {24.0, 1}, {19.9, 0}, {24.1, 0}}) {
            Trombosit x = new Trombosit("T2", "D1", GolonganDarah.B, Rhesus.POSITIF, AMBIL, kasus[0], true);
            cek("U02", "Trombosit suhu " + kasus[0], x.cekKelayakanDistribusi(AMBIL) == (kasus[1] == 1));
        }
    }

    private static void u03Plasma() {
        PlasmaDarah p = new PlasmaDarah("P1", "D1", GolonganDarah.AB, Rhesus.POSITIF, AMBIL, -25.0);
        cek("U03", "Plasma kedaluwarsa = ambil + 365 hari", p.hitungMasaKedaluwarsa().equals(AMBIL.plusDays(365)));
        cek("U03", "Plasma layak hari ke-364", p.cekKelayakanDistribusi(AMBIL.plusDays(364)));
        cek("U03", "Plasma tidak layak hari ke-365", !p.cekKelayakanDistribusi(AMBIL.plusDays(365)));
        for (double[] kasus : new double[][]{{-30.0, 1}, {-18.0, 1}, {-30.1, 0}, {-17.9, 0}}) {
            PlasmaDarah x = new PlasmaDarah("P2", "D1", GolonganDarah.AB, Rhesus.POSITIF, AMBIL, kasus[0]);
            cek("U03", "Plasma suhu " + kasus[0], x.cekKelayakanDistribusi(AMBIL) == (kasus[1] == 1));
        }
    }

    private static boolean layak(Pendonor p, LocalDate tgl) {
        try { Validasi.pastikanLayakDonor(p, tgl); return true; }
        catch (PendonorTidakLayakException e) { return false; }
    }

    private static void u04BatasDonor() {
        LocalDate hari = LocalDate.of(2026, 6, 1);
        cek("U04", "usia 17 diterima", layak(new Pendonor("D1", "A", hari.minusYears(17), 60, GolonganDarah.O, Rhesus.POSITIF), hari));
        cek("U04", "usia 16 ditolak", !layak(new Pendonor("D1", "A", hari.minusYears(16), 60, GolonganDarah.O, Rhesus.POSITIF), hari));
        cek("U04", "usia 60 diterima", layak(new Pendonor("D1", "A", hari.minusYears(60), 60, GolonganDarah.O, Rhesus.POSITIF), hari));
        cek("U04", "usia 61 ditolak", !layak(new Pendonor("D1", "A", hari.minusYears(61), 60, GolonganDarah.O, Rhesus.POSITIF), hari));
        cek("U04", "berat 45 diterima", layak(new Pendonor("D1", "A", hari.minusYears(30), 45.0, GolonganDarah.O, Rhesus.POSITIF), hari));
        cek("U04", "berat 44.9 ditolak", !layak(new Pendonor("D1", "A", hari.minusYears(30), 44.9, GolonganDarah.O, Rhesus.POSITIF), hari));
        cek("U04", "jeda 60 hari diterima", layak(new Pendonor("D1", "A", hari.minusYears(30), 60, GolonganDarah.O, Rhesus.POSITIF, hari.minusDays(60)), hari));
        cek("U04", "jeda 59 hari ditolak", !layak(new Pendonor("D1", "A", hari.minusYears(30), 60, GolonganDarah.O, Rhesus.POSITIF, hari.minusDays(59)), hari));
        cek("U04", "belum pernah donor diterima", layak(new Pendonor("D1", "A", hari.minusYears(30), 60, GolonganDarah.O, Rhesus.POSITIF), hari));
        boolean pesanAda = false;
        try {
            Validasi.pastikanLayakDonor(new Pendonor("D1", "A", hari.minusYears(16), 60, GolonganDarah.O, Rhesus.POSITIF), hari);
        } catch (PendonorTidakLayakException e) {
            pesanAda = e.getMessage() != null && e.getMessage().contains("Usia");
        }
        cek("U04", "pesan exception menjelaskan alasan", pesanAda);
    }

    private static void u13JadwalDanPolimorfisme() {
        JadwalDonor j = new JadwalDonor("J1", "D1", LocalDateTime.of(2026, 6, 2, 9, 0), "UDD Kota");
        j.tandaiSelesai();
        boolean ditolak = false;
        try { j.tandaiSelesai(); } catch (IllegalStateException e) { ditolak = true; }
        cek("U13", "jadwal tidak dapat diselesaikan dua kali", j.isSelesai() && ditolak);

        List<KomponenDarah> daftar = List.of(
                new WholeBlood("K1", "D1", GolonganDarah.O, Rhesus.POSITIF, AMBIL, 4.0),
                new Trombosit("T1", "D1", GolonganDarah.O, Rhesus.POSITIF, AMBIL, 22.0, true),
                new PlasmaDarah("P1", "D1", GolonganDarah.O, Rhesus.POSITIF, AMBIL, -25.0));
        long unik = daftar.stream().map(KomponenDarah::hitungMasaKedaluwarsa).distinct().count();
        cek("PBO", "polimorfisme: tiga komponen, tiga tanggal kedaluwarsa berbeda", unik == 3);

        WholeBlood w = new WholeBlood("K9", "D1", GolonganDarah.O, Rhesus.POSITIF, AMBIL, 4.0);
        w.tandaiTerdistribusi();
        boolean tolak = false;
        try { w.tandaiTerdistribusi(); } catch (IllegalStateException e) { tolak = true; }
        cek("U13", "kantong terdistribusi tidak dapat dikeluarkan lagi", tolak);

        WholeBlood k = new WholeBlood("K8", "D1", GolonganDarah.O, Rhesus.POSITIF, AMBIL, 4.0);
        k.ubahKondisi(4.0, false, true);
        cek("PBO", "kantong karantina tidak layak distribusi", !k.cekKelayakanDistribusi(AMBIL));
    }

    public static void main(String[] args) {
        System.exit(jalankan() == 0 ? 0 : 1);
    }
}
