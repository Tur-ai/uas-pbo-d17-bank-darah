package model;

import exception.DataTidakValidException;
import exception.PendonorTidakLayakException;
import exception.PermintaanTidakDapatDibatalkanException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Aggregate BankDarah: satu-satunya pemilik keadaan pendonor, jadwal, stok kantong,
 * rumah sakit, permintaan, antrean prioritas, dan riwayat distribusi.
 *
 * Antrean adalah PriorityQueue yang hanya berisi permintaan berstatus MENUNGGU dan
 * diurutkan oleh PermintaanDarah.compareTo (urgensi, waktu masuk, lalu ID).
 * Stok kantong, pendonor, dan rumah sakit diikat oleh aggregate ini (aggregation).
 *
 * Aggregate ini tidak menulis berkas. BankDarahService membuat salinan keadaan
 * (salin()), mengubah salinan, menyimpan salinan, lalu mempublikasikannya, sehingga
 * keadaan aktif tidak pernah berubah setengah jalan.
 */
public class BankDarah implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Map<String, Pendonor> pendonor = new LinkedHashMap<>();
    private final Map<String, JadwalDonor> jadwal = new LinkedHashMap<>();
    private final Map<String, KomponenDarah> stok = new LinkedHashMap<>();
    private final Map<String, RumahSakit> rumahSakit = new LinkedHashMap<>();
    private final Map<String, PermintaanDarah> permintaan = new LinkedHashMap<>();
    private final PriorityQueue<PermintaanDarah> antrean = new PriorityQueue<>();
    private final List<DistribusiDarah> riwayat = new ArrayList<>();
    private int counterDistribusi = 0;

    // ---------------- Pendonor dan jadwal ----------------

    public void tambahPendonor(Pendonor p) throws DataTidakValidException {
        if (p == null) {
            throw new DataTidakValidException("Pendonor wajib diisi.");
        }
        if (pendonor.containsKey(p.getId())) {
            throw new DataTidakValidException("ID pendonor sudah terdaftar: " + p.getId());
        }
        pendonor.put(p.getId(), p);
    }

    public void ubahPendonor(String id, String nama, double berat) throws DataTidakValidException {
        Pendonor p = pendonor.get(id);
        if (p == null) {
            throw new DataTidakValidException("Pendonor tidak ditemukan: " + id);
        }
        try {
            p.ubahData(nama, berat);
        } catch (IllegalArgumentException e) {
            throw new DataTidakValidException(e.getMessage());
        }
    }

    public void buatJadwal(JadwalDonor j) throws DataTidakValidException {
        if (j == null) {
            throw new DataTidakValidException("Jadwal wajib diisi.");
        }
        if (!pendonor.containsKey(j.getIdDonor())) {
            throw new DataTidakValidException("Pendonor belum terdaftar: " + j.getIdDonor());
        }
        if (jadwal.containsKey(j.getId())) {
            throw new DataTidakValidException("ID jadwal sudah dipakai: " + j.getId());
        }
        jadwal.put(j.getId(), j);
    }

    /**
     * Skrining ulang dan penerimaan donasi: memeriksa jadwal, kecocokan identitas kantong
     * dengan pendonor, lalu kelayakan donor (usia, berat, jeda donor) sebelum menambah stok.
     */
    public void terimaDonasi(String idJadwal, KomponenDarah kantong)
            throws DataTidakValidException, PendonorTidakLayakException {
        if (kantong == null) {
            throw new DataTidakValidException("Kantong wajib diisi.");
        }
        JadwalDonor j = jadwal.get(idJadwal);
        if (j == null) {
            throw new DataTidakValidException("Jadwal tidak ditemukan: " + idJadwal);
        }
        if (j.isSelesai()) {
            throw new DataTidakValidException("Jadwal " + idJadwal
                    + " sudah selesai; donasi tidak dapat diterima dua kali.");
        }
        Pendonor p = pendonor.get(j.getIdDonor());
        if (p == null) {
            throw new DataTidakValidException("Pendonor tidak ditemukan: " + j.getIdDonor());
        }
        if (!p.getId().equals(kantong.getIdDonor())) {
            throw new DataTidakValidException("Kantong " + kantong.getKode() + " berasal dari donor "
                    + kantong.getIdDonor() + ", tidak sesuai dengan pendonor jadwal " + p.getId() + ".");
        }
        if (p.getGolongan() != kantong.getGolongan() || p.getRhesus() != kantong.getRhesus()) {
            throw new DataTidakValidException("Identitas darah kantong " + kantong.getKode() + " ("
                    + kantong.getGolongan() + " " + kantong.getRhesus() + ") tidak sesuai dengan pendonor "
                    + p.getId() + " (" + p.getGolongan() + " " + p.getRhesus() + ").");
        }
        if (stok.containsKey(kantong.getKode())) {
            throw new DataTidakValidException("Kode kantong sudah dipakai: " + kantong.getKode());
        }
        if (kantong.getStatus() != StatusKantong.TERSEDIA) {
            throw new DataTidakValidException("Kantong " + kantong.getKode() + " berstatus "
                    + kantong.getStatus() + "; hanya kantong TERSEDIA yang dapat diterima.");
        }
        Validasi.pastikanLayakDonor(p, kantong.getTanggalAmbil());
        stok.put(kantong.getKode(), kantong);
        j.tandaiSelesai();
        p.catatDonasi(kantong.getTanggalAmbil());
    }

    // ---------------- Inventaris ----------------

    public void ubahKondisi(String kode, double suhu, boolean agitasi, boolean karantina)
            throws DataTidakValidException {
        KomponenDarah k = stok.get(kode);
        if (k == null) {
            throw new DataTidakValidException("Kantong tidak ditemukan: " + kode);
        }
        try {
            k.ubahKondisi(suhu, agitasi, karantina);
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new DataTidakValidException(e.getMessage());
        }
    }

    // ---------------- Rumah sakit dan permintaan ----------------

    public void daftarRumahSakit(RumahSakit rs) throws DataTidakValidException {
        if (rs == null) {
            throw new DataTidakValidException("Rumah sakit wajib diisi.");
        }
        if (rumahSakit.containsKey(rs.getId())) {
            throw new DataTidakValidException("ID rumah sakit sudah terdaftar: " + rs.getId());
        }
        rumahSakit.put(rs.getId(), rs);
    }

    /** Permintaan baru masuk ke daftar dan ke antrean prioritas dengan status MENUNGGU. */
    public void ajukanPermintaan(PermintaanDarah p) throws DataTidakValidException {
        if (p == null) {
            throw new DataTidakValidException("Permintaan wajib diisi.");
        }
        if (!rumahSakit.containsKey(p.getRumahSakit().getId())) {
            throw new DataTidakValidException("Rumah sakit belum terdaftar: " + p.getRumahSakit().getId());
        }
        if (permintaan.containsKey(p.getId())) {
            throw new DataTidakValidException("ID permintaan sudah dipakai: " + p.getId());
        }
        permintaan.put(p.getId(), p);
        antrean.add(p);
    }

    /** Pembatalan mengeluarkan permintaan dari antrean tanpa mengeluarkan kantong. */
    public void batalkan(String id, String alasan)
            throws DataTidakValidException, PermintaanTidakDapatDibatalkanException {
        PermintaanDarah p = permintaan.get(id);
        if (p == null) {
            throw new DataTidakValidException("Permintaan tidak ditemukan: " + id);
        }
        p.batalkan(alasan);
        antrean.remove(p);
    }

    /**
     * Menyelesaikan satu permintaan yang seluruh kebutuhannya sudah dipilih oleh service.
     * Kantong ditandai terdistribusi, permintaan menjadi TERPENUHI dan keluar dari antrean,
     * lalu dicatat pada riwayat.
     */
    public DistribusiDarah penuhi(PermintaanDarah p, List<KomponenDarah> kantong, LocalDateTime waktu) {
        if (permintaan.get(p.getId()) != p || p.getStatus() != StatusPermintaan.MENUNGGU) {
            throw new IllegalStateException("Permintaan " + p.getId() + " bukan permintaan MENUNGGU yang aktif.");
        }
        if (kantong == null || kantong.isEmpty()) {
            throw new IllegalStateException("Distribusi harus mengeluarkan minimal satu kantong.");
        }
        for (KomponenDarah k : kantong) {
            if (stok.get(k.getKode()) != k || k.getStatus() != StatusKantong.TERSEDIA) {
                throw new IllegalStateException("Kantong " + k.getKode()
                        + " bukan kantong TERSEDIA milik stok bank.");
            }
        }
        for (KomponenDarah k : kantong) {
            k.tandaiTerdistribusi();
        }
        p.tandaiTerpenuhi("Terpenuhi dengan " + kantong.size() + " kantong");
        antrean.remove(p);
        DistribusiDarah distribusi = new DistribusiDarah(
                String.format("DIST-%04d", counterDistribusi + 1), p, waktu, kantong);
        counterDistribusi++;
        riwayat.add(distribusi);
        return distribusi;
    }

    // ---------------- Pencarian dan daftar ----------------

    public Optional<Pendonor> cariPendonor(String id) { return Optional.ofNullable(pendonor.get(id)); }

    public Optional<JadwalDonor> cariJadwal(String id) { return Optional.ofNullable(jadwal.get(id)); }

    public Optional<KomponenDarah> cariKantong(String kode) { return Optional.ofNullable(stok.get(kode)); }

    public Optional<RumahSakit> cariRumahSakit(String id) { return Optional.ofNullable(rumahSakit.get(id)); }

    public Optional<PermintaanDarah> cariPermintaan(String id) { return Optional.ofNullable(permintaan.get(id)); }

    /** Kepala antrean: permintaan MENUNGGU dengan prioritas tertinggi. */
    public Optional<PermintaanDarah> lihatBerikutnya() { return Optional.ofNullable(antrean.peek()); }

    /** Isi antrean diurutkan dari prioritas tertinggi; iteration PriorityQueue tidak berurutan. */
    public List<PermintaanDarah> daftarAntreanTerurut() {
        List<PermintaanDarah> salinan = new ArrayList<>(antrean);
        Collections.sort(salinan);
        return Collections.unmodifiableList(salinan);
    }

    public List<Pendonor> getSemuaPendonor() { return semua(pendonor.values()); }

    public List<JadwalDonor> getSemuaJadwal() { return semua(jadwal.values()); }

    public List<KomponenDarah> getSemuaStok() { return semua(stok.values()); }

    public List<RumahSakit> getSemuaRumahSakit() { return semua(rumahSakit.values()); }

    /** Semua permintaan, termasuk yang sudah terpenuhi atau dibatalkan. */
    public List<PermintaanDarah> getSemuaPermintaan() { return semua(permintaan.values()); }

    public List<DistribusiDarah> getRiwayatDistribusi() { return semua(riwayat); }

    /** Kantong yang belum terdistribusi dan sudah melewati tanggal kedaluwarsa. */
    public List<KomponenDarah> getStokKedaluwarsa(LocalDate hari) {
        Validasi.wajibAda(hari, "Tanggal cek");
        List<KomponenDarah> hasil = new ArrayList<>();
        for (KomponenDarah k : stok.values()) {
            if (k.getStatus() != StatusKantong.TERDISTRIBUSI && k.isKedaluwarsa(hari)) {
                hasil.add(k);
            }
        }
        return Collections.unmodifiableList(hasil);
    }

    /** Kantong yang belum kedaluwarsa tetapi akan kedaluwarsa dalam batasHari ke depan. */
    public List<KomponenDarah> getStokSegeraKedaluwarsa(LocalDate hari, int batasHari) {
        Validasi.wajibAda(hari, "Tanggal cek");
        LocalDate batas = hari.plusDays(batasHari);
        List<KomponenDarah> hasil = new ArrayList<>();
        for (KomponenDarah k : stok.values()) {
            if (k.getStatus() != StatusKantong.TERDISTRIBUSI
                    && !k.isKedaluwarsa(hari)
                    && !k.hitungMasaKedaluwarsa().isAfter(batas)) {
                hasil.add(k);
            }
        }
        return Collections.unmodifiableList(hasil);
    }

    private static <T> List<T> semua(java.util.Collection<T> nilai) {
        return Collections.unmodifiableList(new ArrayList<>(nilai));
    }

    // ---------------- Pemulihan keadaan tersimpan ----------------

    /**
     * Membangun kembali keadaan dari data yang sudah tersimpan (dipakai lapisan
     * penyimpanan, misalnya MySqlStorage.muat). Berbeda dengan jalur perubahan biasa,
     * pabrik ini TIDAK menjalankan ulang validasi bisnis (skrining donor, jeda donasi,
     * dan sejenisnya) karena data berasal dari penyimpanan milik aplikasi sendiri dan
     * harus kembali apa adanya, termasuk data historis.
     *
     * Antrean prioritas dibentuk ulang hanya dari permintaan berstatus MENUNGGU;
     * permintaan TERPENUHI/DIBATALKAN tetap tersimpan sebagai catatan tanpa masuk antrean.
     * Jangan memakai metode ini untuk masukan baru dari GUI; gunakan metode bisnis biasa.
     *
     * Ekstensi kontrak integrasi Anggota 3 (lihat docs/KONTRAK_INTEGRASI.md bagian
     * "Ekstensi kontrak: penyimpanan MySQL (integrasi Anggota 3)").
     */
    public static BankDarah pulihkan(List<Pendonor> daftarPendonor, List<JadwalDonor> daftarJadwal,
                                     List<KomponenDarah> daftarStok, List<RumahSakit> daftarRumahSakit,
                                     List<PermintaanDarah> daftarPermintaan,
                                     List<DistribusiDarah> daftarRiwayat, int counterDistribusi) {
        BankDarah bank = new BankDarah();
        for (Pendonor p : daftarPendonor) {
            wajibBaru(bank.pendonor.put(p.getId(), p) == null, "ID pendonor ganda: " + p.getId());
        }
        for (JadwalDonor j : daftarJadwal) {
            wajibBaru(bank.pendonor.containsKey(j.getIdDonor()),
                    "Jadwal " + j.getId() + " menunjuk pendonor yang tidak ada: " + j.getIdDonor());
            wajibBaru(bank.jadwal.put(j.getId(), j) == null, "ID jadwal ganda: " + j.getId());
        }
        for (KomponenDarah k : daftarStok) {
            wajibBaru(bank.pendonor.containsKey(k.getIdDonor()),
                    "Kantong " + k.getKode() + " menunjuk pendonor yang tidak ada: " + k.getIdDonor());
            wajibBaru(bank.stok.put(k.getKode(), k) == null, "Kode kantong ganda: " + k.getKode());
        }
        for (RumahSakit rs : daftarRumahSakit) {
            wajibBaru(bank.rumahSakit.put(rs.getId(), rs) == null, "ID rumah sakit ganda: " + rs.getId());
        }
        for (PermintaanDarah p : daftarPermintaan) {
            wajibBaru(bank.rumahSakit.containsKey(p.getRumahSakit().getId()),
                    "Permintaan " + p.getId() + " menunjuk rumah sakit yang tidak ada: "
                            + p.getRumahSakit().getId());
            wajibBaru(bank.permintaan.put(p.getId(), p) == null, "ID permintaan ganda: " + p.getId());
            if (p.getStatus() == StatusPermintaan.MENUNGGU) {
                bank.antrean.add(p);
            }
        }
        for (DistribusiDarah d : daftarRiwayat) {
            wajibBaru(bank.permintaan.containsKey(d.getPermintaan().getId()),
                    "Distribusi " + d.getId() + " menunjuk permintaan yang tidak ada: "
                            + d.getPermintaan().getId());
            bank.riwayat.add(d);
        }
        wajibBaru(counterDistribusi >= daftarRiwayat.size(),
                "Counter distribusi lebih kecil daripada jumlah riwayat.");
        bank.counterDistribusi = counterDistribusi;
        return bank;
    }

    private static void wajibBaru(boolean syarat, String pesan) {
        if (!syarat) {
            throw new IllegalArgumentException("Data tersimpan tidak konsisten: " + pesan);
        }
    }

    // ---------------- Salinan keadaan ----------------

    /**
     * Salinan dalam (deep copy) seluruh keadaan. Dipakai untuk snapshot GUI dan untuk
     * pola transaksi service: keadaan aktif tidak pernah diubah langsung.
     * Salinan dibuat lewat serialisasi ke memori, sehingga relasi antarobjek tetap terjaga.
     */
    public BankDarah salin() {
        try (ByteArrayOutputStream buffer = new ByteArrayOutputStream();
             ObjectOutputStream keluar = new ObjectOutputStream(buffer)) {
            keluar.writeObject(this);
            keluar.flush();
            try (ObjectInputStream masuk = new ObjectInputStream(new ByteArrayInputStream(buffer.toByteArray()))) {
                return (BankDarah) masuk.readObject();
            }
        } catch (IOException | ClassNotFoundException e) {
            throw new IllegalStateException("Gagal menyalin keadaan BankDarah: " + e.getMessage(), e);
        }
    }
}
