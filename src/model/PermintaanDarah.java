package model;

import exception.PermintaanTidakDapatDibatalkanException;
import java.time.LocalDateTime;
import java.util.Comparator;

public class PermintaanDarah implements Comparable<PermintaanDarah> {
    private static final Comparator<PermintaanDarah> URUTAN =
            Comparator.comparing(PermintaanDarah::getPrioritas)
                      .thenComparing(PermintaanDarah::getWaktuMasuk)
                      .thenComparing(PermintaanDarah::getId);

    private final String id;
    private final RumahSakit rumahSakit;
    private final String jenisKomponen;   // TODO: sesuaikan dengan kontrak Anggota 1
    private final String golongan;        // TODO: ganti ke GolonganDarah
    private final int jumlah;
    private final PrioritasPermintaan prioritas;
    private final LocalDateTime waktuMasuk;
    private StatusPermintaan status = StatusPermintaan.MENUNGGU;
    private String catatanStatus = "";

    public PermintaanDarah(String id, RumahSakit rumahSakit, String jenisKomponen,
                           String golongan, int jumlah, PrioritasPermintaan prioritas,
                           LocalDateTime waktuMasuk) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("ID wajib diisi");
        if (rumahSakit == null) throw new IllegalArgumentException("Rumah sakit wajib diisi");
        if (jenisKomponen == null || jenisKomponen.isBlank()) throw new IllegalArgumentException("Jenis komponen wajib diisi");
        if (golongan == null || golongan.isBlank()) throw new IllegalArgumentException("Golongan wajib diisi");
        if (jumlah <= 0) throw new IllegalArgumentException("Jumlah harus lebih dari 0");
        if (prioritas == null) throw new IllegalArgumentException("Prioritas wajib diisi");
        if (waktuMasuk == null) throw new IllegalArgumentException("Waktu masuk wajib diisi");
        this.id = id;
        this.rumahSakit = rumahSakit;
        this.jenisKomponen = jenisKomponen;
        this.golongan = golongan;
        this.jumlah = jumlah;
        this.prioritas = prioritas;
        this.waktuMasuk = waktuMasuk;
    }

    public String getId() { return id; }
    public RumahSakit getRumahSakit() { return rumahSakit; }
    public String getJenisKomponen() { return jenisKomponen; }
    public String getGolongan() { return golongan; }
    public int getJumlah() { return jumlah; }
    public PrioritasPermintaan getPrioritas() { return prioritas; }
    public LocalDateTime getWaktuMasuk() { return waktuMasuk; }
    public StatusPermintaan getStatus() { return status; }
    public String getCatatanStatus() { return catatanStatus; }

    public void batalkan(String alasan) {
        if (status != StatusPermintaan.MENUNGGU) {
            throw new PermintaanTidakDapatDibatalkanException(id, status);
        }
        status = StatusPermintaan.DIBATALKAN;
        catatanStatus = alasan == null ? "" : alasan;
    }

    public void tandaiTerpenuhi(String catatan) {
        if (status != StatusPermintaan.MENUNGGU) {
            throw new IllegalStateException("Permintaan " + id + " tidak berstatus MENUNGGU");
        }
        status = StatusPermintaan.TERPENUHI;
        catatanStatus = catatan == null ? "" : catatan;
    }
    /**
     * Dipakai PermintaanStorage saat memuat data dari file.
     * Tidak memvalidasi transisi status karena data berasal dari file yang sudah valid.
     */
    public void pulihkanStatus(StatusPermintaan status, String catatan) {
        this.status = status;
        this.catatanStatus = catatan;
    }
    @Override
    public int compareTo(PermintaanDarah o) { return URUTAN.compare(this, o); }
}