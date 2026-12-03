package service;

import exception.DarahKedaluwarsaException;
import exception.DataTidakValidException;
import exception.GolonganDarahTidakCocokException;
import exception.PendonorTidakLayakException;
import exception.PenyimpananException;
import exception.PermintaanTidakDapatDibatalkanException;
import exception.StokDarahTidakCukupException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;
import model.BankDarah;
import model.DistribusiDarah;
import model.GolonganDarah;
import model.ItemPermintaan;
import model.JadwalDonor;
import model.JenisKomponen;
import model.KomponenDarah;
import model.Pendonor;
import model.PermintaanDarah;
import model.Prioritas;
import model.Rhesus;
import model.RumahSakit;
import model.StatusKantong;
import storage.Penyimpanan;
import storage.SeedData;

/**
 * Layanan utama yang dipakai GUI. Semua perubahan keadaan dilakukan dengan pola
 * salin -> validasi -> ubah salinan -> simpan -> publikasikan: keadaan aktif hanya
 * diganti setelah salinan berhasil disimpan. Jika validasi atau penyimpanan gagal,
 * stok, antrean, dan riwayat aktif tetap.
 *
 * Distribusi selalu memproses kepala antrean, memilih kantong layak dan cocok dengan
 * FEFO, dan memenuhi permintaan seluruhnya atau tidak sama sekali.
 */
public class BankDarahService {
    /** Urutan FEFO: kedaluwarsa terdekat, tanggal ambil, lalu kode kantong. */
    public static final Comparator<KomponenDarah> URUTAN_FEFO =
            Comparator.comparing(KomponenDarah::hitungMasaKedaluwarsa)
                      .thenComparing(KomponenDarah::getTanggalAmbil)
                      .thenComparing(KomponenDarah::getKode);

    private final Penyimpanan penyimpanan;
    private final Clock clock;
    private BankDarah aktif;

    /**
     * Membuat service dengan keadaan awal tertentu. Dipakai pengujian dan bootstrap
     * yang sudah memuat keadaan sendiri.
     */
    public BankDarahService(Penyimpanan penyimpanan, Clock clock, BankDarah keadaanAwal) {
        this.penyimpanan = Objects.requireNonNull(penyimpanan, "Penyimpanan wajib diisi");
        this.clock = Objects.requireNonNull(clock, "Clock wajib diisi");
        this.aktif = Objects.requireNonNull(keadaanAwal, "Keadaan awal wajib diisi");
    }

    /**
     * Membuka layanan: memuat berkas data jika ada, atau membentuk dan menyimpan seed
     * awal jika berkas belum ada. Berkas yang rusak tidak ditimpa seed.
     */
    public static BankDarahService buka(Penyimpanan penyimpanan) throws PenyimpananException {
        return buka(penyimpanan, Clock.systemDefaultZone());
    }

    public static BankDarahService buka(Penyimpanan penyimpanan, Clock clock) throws PenyimpananException {
        Objects.requireNonNull(penyimpanan, "Penyimpanan wajib diisi");
        Objects.requireNonNull(clock, "Clock wajib diisi");
        BankDarah keadaan;
        if (penyimpanan.adaData()) {
            keadaan = penyimpanan.muat();
        } else {
            keadaan = SeedData.buatSeed(LocalDate.now(clock));
            penyimpanan.simpan(keadaan);
        }
        return new BankDarahService(penyimpanan, clock, keadaan);
    }

    // ---------------- Snapshot dan pencarian ----------------

    /** Salinan keadaan aktif untuk ditampilkan GUI; perubahan pada salinan tidak memengaruhi layanan. */
    public BankDarah getSnapshot() {
        return aktif.salin();
    }

    /** Pencarian stok berdasarkan kode kantong atau ID pendonor (kata kunci boleh kosong). */
    public List<KomponenDarah> cariStok(String kataKunci) {
        String kunci = kataKunci == null ? "" : kataKunci.trim().toLowerCase(Locale.ROOT);
        List<KomponenDarah> hasil = new ArrayList<>();
        for (KomponenDarah k : aktif.salin().getSemuaStok()) {
            if (kunci.isEmpty()
                    || k.getKode().toLowerCase(Locale.ROOT).contains(kunci)
                    || k.getIdDonor().toLowerCase(Locale.ROOT).contains(kunci)) {
                hasil.add(k);
            }
        }
        return hasil;
    }

    /** Pencarian stok berdasarkan jenis, golongan, dan rhesus; nilai null berarti semua. */
    public List<KomponenDarah> cariStok(JenisKomponen jenis, GolonganDarah golongan, Rhesus rhesus) {
        return cariStok(jenis, golongan, rhesus, false);
    }

    /** Pencarian stok berdasarkan jenis, golongan, dan rhesus, dengan pilihan hanya stok layak. */
    public List<KomponenDarah> cariStok(JenisKomponen jenis, GolonganDarah golongan, Rhesus rhesus,
                                        boolean hanyaLayak) {
        LocalDate hari = LocalDate.now(clock);
        List<KomponenDarah> hasil = new ArrayList<>();
        for (KomponenDarah k : aktif.salin().getSemuaStok()) {
            boolean sesuai = (jenis == null || k.getJenis() == jenis)
                    && (golongan == null || k.getGolongan() == golongan)
                    && (rhesus == null || k.getRhesus() == rhesus)
                    && (!hanyaLayak || k.cekKelayakanDistribusi(hari));
            if (sesuai) {
                hasil.add(k);
            }
        }
        return hasil;
    }

    // ---------------- Pendonor dan jadwal ----------------

    public void daftarPendonor(Pendonor p) throws DataTidakValidException, PenyimpananException {
        BankDarah calon = aktif.salin();
        calon.tambahPendonor(p);
        simpanDanPublikasikan(calon);
    }

    public void ubahPendonor(String id, String nama, double berat)
            throws DataTidakValidException, PenyimpananException {
        BankDarah calon = aktif.salin();
        calon.ubahPendonor(id, nama, berat);
        simpanDanPublikasikan(calon);
    }

    public void buatJadwal(String id, String idDonor, LocalDateTime waktu, String lokasi)
            throws DataTidakValidException, PenyimpananException {
        JadwalDonor jadwal = bangun(() -> new JadwalDonor(id, idDonor, waktu, lokasi));
        BankDarah calon = aktif.salin();
        calon.buatJadwal(jadwal);
        simpanDanPublikasikan(calon);
    }

    public void terimaDonasi(String idJadwal, KomponenDarah kantong)
            throws DataTidakValidException, PendonorTidakLayakException, PenyimpananException {
        BankDarah calon = aktif.salin();
        calon.terimaDonasi(idJadwal, kantong);
        simpanDanPublikasikan(calon);
    }

    // ---------------- Inventaris ----------------

    public void ubahKondisi(String kode, double suhu, boolean agitasi, boolean karantina)
            throws DataTidakValidException, PenyimpananException {
        BankDarah calon = aktif.salin();
        calon.ubahKondisi(kode, suhu, agitasi, karantina);
        simpanDanPublikasikan(calon);
    }

    // ---------------- Rumah sakit dan permintaan ----------------

    public void daftarRumahSakit(String id, String nama, String alamat)
            throws DataTidakValidException, PenyimpananException {
        RumahSakit rs = bangun(() -> new RumahSakit(id, nama, alamat));
        BankDarah calon = aktif.salin();
        calon.daftarRumahSakit(rs);
        simpanDanPublikasikan(calon);
    }

    public void ajukanPermintaan(String id, String idRs, Prioritas prioritas, JenisKomponen jenis,
                                 GolonganDarah gol, Rhesus rh, int jumlah)
            throws DataTidakValidException, PenyimpananException {
        BankDarah calon = aktif.salin();
        // Rumah sakit diambil dari salinan agar permintaan dan daftar RS pada keadaan
        // yang sama menunjuk objek yang sama.
        RumahSakit rs = calon.cariRumahSakit(idRs)
                .orElseThrow(() -> new DataTidakValidException("Rumah sakit belum terdaftar: " + idRs));
        LocalDateTime waktuMasuk = LocalDateTime.now(clock);
        PermintaanDarah permintaan = bangun(() -> new PermintaanDarah(
                id, rs, prioritas, waktuMasuk, new ItemPermintaan(jenis, gol, rh, jumlah)));
        calon.ajukanPermintaan(permintaan);
        simpanDanPublikasikan(calon);
    }

    public void batalkanPermintaan(String id)
            throws DataTidakValidException, PermintaanTidakDapatDibatalkanException, PenyimpananException {
        batalkanPermintaan(id, "Dibatalkan oleh petugas");
    }

    public void batalkanPermintaan(String id, String alasan)
            throws DataTidakValidException, PermintaanTidakDapatDibatalkanException, PenyimpananException {
        BankDarah calon = aktif.salin();
        calon.batalkan(id, alasan);
        simpanDanPublikasikan(calon);
    }

    /**
     * Memproses kepala antrean: memilih kantong layak dan cocok dengan FEFO untuk setiap
     * item, memastikan seluruh kebutuhan tercukupi, lalu menyimpan dan mempublikasikan
     * keadaan baru. Jika gagal, permintaan tetap MENUNGGU di kepala antrean.
     */
    public DistribusiDarah prosesDistribusi()
            throws DataTidakValidException, StokDarahTidakCukupException,
            GolonganDarahTidakCocokException, DarahKedaluwarsaException, PenyimpananException {
        BankDarah calon = aktif.salin();
        PermintaanDarah kepala = calon.lihatBerikutnya()
                .orElseThrow(() -> new DataTidakValidException(
                        "Tidak ada permintaan berstatus MENUNGGU di antrean."));
        LocalDate hari = LocalDate.now(clock);
        List<KomponenDarah> terpilih = new ArrayList<>();
        for (ItemPermintaan item : kepala.getItems()) {
            terpilih.addAll(pilihKantongFefo(calon.getSemuaStok(), item, hari));
        }
        DistribusiDarah distribusi = calon.penuhi(kepala, terpilih, LocalDateTime.now(clock));
        simpanDanPublikasikan(calon);
        return distribusi;
    }

    // ---------------- Bagian internal ----------------

    private void simpanDanPublikasikan(BankDarah calon) throws PenyimpananException {
        penyimpanan.simpan(calon);
        aktif = calon;
    }

    /** Menerjemahkan pelanggaran validasi konstruktor model menjadi DataTidakValidException. */
    private static <T> T bangun(Supplier<T> pembangun) throws DataTidakValidException {
        try {
            return pembangun.get();
        } catch (IllegalArgumentException e) {
            throw new DataTidakValidException(e.getMessage());
        }
    }

    private static List<KomponenDarah> pilihKantongFefo(List<KomponenDarah> stok, ItemPermintaan item,
                                                        LocalDate hari)
            throws StokDarahTidakCukupException, GolonganDarahTidakCocokException,
            DarahKedaluwarsaException {
        String kebutuhan = item.getJenis() + " " + item.getGolongan() + " " + item.getRhesus();

        List<KomponenDarah> sejenis = new ArrayList<>();
        for (KomponenDarah k : stok) {
            if (k.getJenis() == item.getJenis()) {
                sejenis.add(k);
            }
        }
        if (sejenis.isEmpty()) {
            throw new StokDarahTidakCukupException("Tidak ada stok " + item.getJenis()
                    + " untuk memenuhi permintaan " + kebutuhan + ".");
        }

        List<KomponenDarah> cocok = new ArrayList<>();
        for (KomponenDarah k : sejenis) {
            if (KompatibilitasDarah.cocok(k, item.getJenis(), item.getGolongan(), item.getRhesus())) {
                cocok.add(k);
            }
        }
        if (cocok.isEmpty()) {
            throw new GolonganDarahTidakCocokException("Tidak ada stok " + item.getJenis()
                    + " yang cocok dengan " + kebutuhan + " (ada " + sejenis.size()
                    + " kantong " + item.getJenis() + " dengan golongan lain).");
        }

        List<KomponenDarah> tersedia = new ArrayList<>();
        List<KomponenDarah> layak = new ArrayList<>();
        for (KomponenDarah k : cocok) {
            if (k.getStatus() == StatusKantong.TERSEDIA) {
                tersedia.add(k);
                if (k.cekKelayakanDistribusi(hari)) {
                    layak.add(k);
                }
            }
        }
        if (layak.size() < item.getJumlah()) {
            if (layak.isEmpty() && !tersedia.isEmpty() && semuaKedaluwarsa(tersedia, hari)) {
                throw new DarahKedaluwarsaException("Seluruh stok " + kebutuhan
                        + " yang tersedia sudah kedaluwarsa pada " + hari
                        + " (" + tersedia.size() + " kantong).");
            }
            throw new StokDarahTidakCukupException("Stok layak " + kebutuhan + " tidak mencukupi: diminta "
                    + item.getJumlah() + " kantong, layak " + layak.size() + " (kedaluwarsa "
                    + hitungKedaluwarsa(cocok, hari) + ", karantina atau terdistribusi "
                    + (cocok.size() - tersedia.size()) + ").");
        }

        layak.sort(URUTAN_FEFO);
        return new ArrayList<>(layak.subList(0, item.getJumlah()));
    }

    private static boolean semuaKedaluwarsa(List<KomponenDarah> kantong, LocalDate hari) {
        for (KomponenDarah k : kantong) {
            if (!k.isKedaluwarsa(hari)) {
                return false;
            }
        }
        return true;
    }

    private static int hitungKedaluwarsa(List<KomponenDarah> kantong, LocalDate hari) {
        int jumlah = 0;
        for (KomponenDarah k : kantong) {
            if (k.isKedaluwarsa(hari)) {
                jumlah++;
            }
        }
        return jumlah;
    }
}
