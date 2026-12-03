package storage;

import exception.DataTidakValidException;
import exception.PendonorTidakLayakException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import model.BankDarah;
import model.GolonganDarah;
import model.ItemPermintaan;
import model.JadwalDonor;
import model.JenisKomponen;
import model.KomponenDarah;
import model.Pendonor;
import model.PermintaanDarah;
import model.PlasmaDarah;
import model.Prioritas;
import model.Rhesus;
import model.RumahSakit;
import model.Trombosit;
import model.WholeBlood;

/**
 * Data awal demo. Seed hanya dibentuk saat berkas data belum ada; berkas yang rusak
 * tidak pernah ditimpa seed.
 *
 * Tanggal stok dan permintaan relatif terhadap tanggal acuan, sehingga data demo selalu
 * bermakna: ada kantong yang masih layak, hampir kedaluwarsa, dan sudah kedaluwarsa.
 */
public final class SeedData {
    private SeedData() { }

    public static BankDarah buatSeed() {
        return buatSeed(LocalDate.now());
    }

    public static BankDarah buatSeed(LocalDate acuan) {
        Objects.requireNonNull(acuan, "Tanggal acuan wajib diisi");
        BankDarah bank = new BankDarah();
        try {
            bank.tambahPendonor(pendonor("D001", "Siti Aminah", 30, 54, GolonganDarah.O, Rhesus.POSITIF, acuan));
            bank.tambahPendonor(pendonor("D002", "Budi Santoso", 38, 70, GolonganDarah.A, Rhesus.POSITIF, acuan));
            bank.tambahPendonor(pendonor("D003", "Dewi Lestari", 27, 48, GolonganDarah.B, Rhesus.NEGATIF, acuan));
            bank.tambahPendonor(pendonor("D004", "Andi Pratama", 51, 65, GolonganDarah.AB, Rhesus.POSITIF, acuan));
            bank.tambahPendonor(pendonor("D005", "Rina Kartika", 34, 58, GolonganDarah.O, Rhesus.NEGATIF, acuan));
            bank.tambahPendonor(pendonor("D006", "Hendra Wijaya", 41, 75, GolonganDarah.A, Rhesus.NEGATIF, acuan));
            bank.tambahPendonor(pendonor("D007", "Fajar Nugroho", 36, 62, GolonganDarah.O, Rhesus.POSITIF, acuan));
            bank.tambahPendonor(pendonor("D008", "Maya Sari", 26, 50, GolonganDarah.A, Rhesus.POSITIF, acuan));

            // Donasi yang sudah diterima: K003 hampir kedaluwarsa, K004 sudah kedaluwarsa.
            donasi(bank, "J101", new WholeBlood("K001", "D001", GolonganDarah.O, Rhesus.POSITIF,
                    acuan.minusDays(12), 4.0));
            donasi(bank, "J102", new WholeBlood("K002", "D002", GolonganDarah.A, Rhesus.POSITIF,
                    acuan.minusDays(20), 3.5));
            donasi(bank, "J103", new WholeBlood("K003", "D003", GolonganDarah.B, Rhesus.NEGATIF,
                    acuan.minusDays(30), 5.0));
            donasi(bank, "J104", new Trombosit("T001", "D004", GolonganDarah.AB, Rhesus.POSITIF,
                    acuan.minusDays(3), 22.0, true));
            donasi(bank, "J105", new WholeBlood("K004", "D005", GolonganDarah.O, Rhesus.NEGATIF,
                    acuan.minusDays(40), 2.5));
            donasi(bank, "J106", new PlasmaDarah("P001", "D006", GolonganDarah.A, Rhesus.NEGATIF,
                    acuan.minusDays(8), -25.0));
            donasi(bank, "J107", new WholeBlood("K005", "D007", GolonganDarah.O, Rhesus.POSITIF,
                    acuan.minusDays(25), 6.0));

            // Jadwal yang belum selesai, siap dicoba pada tab Pendonor & Jadwal.
            bank.buatJadwal(new JadwalDonor("J201", "D008", acuan.plusDays(1).atTime(9, 0), "UDD Kota"));

            bank.daftarRumahSakit(new RumahSakit("RS001", "RSUD Kota", "Jl. Merdeka No. 10"));
            bank.daftarRumahSakit(new RumahSakit("RS002", "RS Siloam", "Jl. Ahmad Yani No. 25"));
            bank.daftarRumahSakit(new RumahSakit("RS003", "RSUD Kabupaten", "Jl. Raya No. 5"));
            RumahSakit rs1 = bank.cariRumahSakit("RS001").orElseThrow();
            RumahSakit rs2 = bank.cariRumahSakit("RS002").orElseThrow();
            RumahSakit rs3 = bank.cariRumahSakit("RS003").orElseThrow();

            // Satu permintaan yang sudah terpenuhi agar tab Riwayat tidak kosong.
            PermintaanDarah terpenuhi = new PermintaanDarah("REQ-0001", rs2, Prioritas.REGULER,
                    acuan.minusDays(19).atTime(10, 0),
                    new ItemPermintaan(JenisKomponen.WHOLE_BLOOD, GolonganDarah.A, Rhesus.POSITIF, 1));
            bank.ajukanPermintaan(terpenuhi);
            bank.penuhi(terpenuhi, List.of(bank.cariKantong("K002").orElseThrow()),
                    acuan.minusDays(19).atTime(11, 0));

            // Permintaan yang masih menunggu, dengan prioritas berbeda.
            bank.ajukanPermintaan(new PermintaanDarah("REQ-0002", rs1, Prioritas.DARURAT_KRITIS,
                    acuan.minusDays(1).atTime(14, 0),
                    new ItemPermintaan(JenisKomponen.WHOLE_BLOOD, GolonganDarah.O, Rhesus.POSITIF, 2)));
            bank.ajukanPermintaan(new PermintaanDarah("REQ-0003", rs2, Prioritas.MENDESAK,
                    acuan.minusDays(1).atTime(15, 30),
                    new ItemPermintaan(JenisKomponen.TROMBOSIT, GolonganDarah.AB, Rhesus.POSITIF, 1)));
            bank.ajukanPermintaan(new PermintaanDarah("REQ-0004", rs3, Prioritas.REGULER,
                    acuan.minusDays(1).atTime(16, 45),
                    new ItemPermintaan(JenisKomponen.PLASMA, GolonganDarah.A, Rhesus.POSITIF, 1)));
        } catch (DataTidakValidException | PendonorTidakLayakException e) {
            throw new IllegalStateException("Data seed tidak valid: " + e.getMessage(), e);
        }
        return bank;
    }

    private static Pendonor pendonor(String id, String nama, int usia, double berat,
                                     GolonganDarah gol, Rhesus rh, LocalDate acuan) {
        return new Pendonor(id, nama, acuan.minusYears(usia).minusDays(1), berat, gol, rh);
    }

    private static void donasi(BankDarah bank, String idJadwal, KomponenDarah kantong)
            throws DataTidakValidException, PendonorTidakLayakException {
        bank.buatJadwal(new JadwalDonor(idJadwal, kantong.getIdDonor(),
                kantong.getTanggalAmbil().atTime(9, 0), "UDD Kota"));
        bank.terimaDonasi(idJadwal, kantong);
    }
}
