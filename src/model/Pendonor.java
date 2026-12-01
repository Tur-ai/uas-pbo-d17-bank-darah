package model;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.Period;

/** Data pendonor. ID, tanggal lahir, golongan, dan rhesus tidak dapat diubah. */
public class Pendonor implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String nama;
    private final LocalDate tanggalLahir;
    private double berat;
    private final GolonganDarah golongan;
    private final Rhesus rhesus;
    private LocalDate donasiTerakhir;

    public Pendonor(String id, String nama, LocalDate tanggalLahir, double berat,
                    GolonganDarah golongan, Rhesus rhesus) {
        this(id, nama, tanggalLahir, berat, golongan, rhesus, null);
    }

    public Pendonor(String id, String nama, LocalDate tanggalLahir, double berat,
                    GolonganDarah golongan, Rhesus rhesus, LocalDate donasiTerakhir) {
        this.id = Validasi.wajibIsi(id, "ID pendonor");
        this.nama = Validasi.wajibIsi(nama, "Nama pendonor");
        this.tanggalLahir = Validasi.wajibAda(tanggalLahir, "Tanggal lahir");
        this.berat = Validasi.beratValid(berat);
        this.golongan = Validasi.wajibAda(golongan, "Golongan darah");
        this.rhesus = Validasi.wajibAda(rhesus, "Rhesus");
        this.donasiTerakhir = donasiTerakhir;
    }

    public String getId() { return id; }
    public String getNama() { return nama; }
    public LocalDate getTanggalLahir() { return tanggalLahir; }
    public double getBerat() { return berat; }
    public GolonganDarah getGolongan() { return golongan; }
    public Rhesus getRhesus() { return rhesus; }
    public LocalDate getDonasiTerakhir() { return donasiTerakhir; }

    public int hitungUsia(LocalDate pada) {
        Validasi.wajibAda(pada, "Tanggal");
        return Period.between(tanggalLahir, pada).getYears();
    }

    /** Perubahan terkontrol: hanya nama dan berat yang boleh diubah. */
    public void ubahData(String namaBaru, double beratBaru) {
        String n = Validasi.wajibIsi(namaBaru, "Nama pendonor");
        double b = Validasi.beratValid(beratBaru);
        this.nama = n;
        this.berat = b;
    }

    /** Dicatat setelah donasi berhasil diterima. */
    public void catatDonasi(LocalDate tanggal) {
        Validasi.wajibAda(tanggal, "Tanggal donasi");
        if (donasiTerakhir != null && tanggal.isBefore(donasiTerakhir)) {
            throw new IllegalArgumentException(
                    "Tanggal donasi tidak boleh sebelum donasi terakhir.");
        }
        this.donasiTerakhir = tanggal;
    }
}
