package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/** Jadwal donor milik satu pendonor. Satu jadwal hanya dapat diselesaikan sekali. */
public class JadwalDonor implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String idDonor;
    private final LocalDateTime waktu;
    private final String lokasi;
    private boolean selesai;

    public JadwalDonor(String id, String idDonor, LocalDateTime waktu, String lokasi) {
        this.id = Validasi.wajibIsi(id, "ID jadwal");
        this.idDonor = Validasi.wajibIsi(idDonor, "ID pendonor");
        this.waktu = Validasi.wajibAda(waktu, "Waktu jadwal");
        this.lokasi = Validasi.wajibIsi(lokasi, "Lokasi");
    }

    public String getId() { return id; }
    public String getIdDonor() { return idDonor; }
    public LocalDateTime getWaktu() { return waktu; }
    public String getLokasi() { return lokasi; }
    public boolean isSelesai() { return selesai; }

    public void tandaiSelesai() {
        if (selesai) {
            throw new IllegalStateException("Jadwal " + id + " sudah diselesaikan.");
        }
        this.selesai = true;
    }
}
