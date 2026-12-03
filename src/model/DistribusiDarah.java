package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Catatan satu proses distribusi yang berhasil: permintaan yang dipenuhi dan kantong
 * yang dikeluarkan. Objek ini tidak dapat diubah dan menjadi isi riwayat distribusi.
 */
public class DistribusiDarah implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final PermintaanDarah permintaan;
    private final LocalDateTime waktu;
    private final List<KomponenDarah> kantong;

    public DistribusiDarah(String id, PermintaanDarah permintaan, LocalDateTime waktu,
                           List<KomponenDarah> kantong) {
        this.id = Validasi.wajibIsi(id, "ID distribusi");
        this.permintaan = Validasi.wajibAda(permintaan, "Permintaan");
        this.waktu = Validasi.wajibAda(waktu, "Waktu distribusi");
        if (kantong == null || kantong.isEmpty()) {
            throw new IllegalArgumentException("Distribusi harus mengeluarkan minimal satu kantong.");
        }
        for (KomponenDarah k : kantong) {
            Validasi.wajibAda(k, "Kantong");
        }
        this.kantong = List.copyOf(kantong);
    }

    public String getId() { return id; }
    public PermintaanDarah getPermintaan() { return permintaan; }
    public LocalDateTime getWaktu() { return waktu; }

    /** Kantong yang dikeluarkan; daftar ini tidak dapat diubah. */
    public List<KomponenDarah> getKantong() { return kantong; }

    public int getJumlahKantong() { return kantong.size(); }

    @Override
    public String toString() {
        return id + " - " + permintaan.getId() + " (" + getJumlahKantong() + " kantong, " + waktu + ")";
    }
}
