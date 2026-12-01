package model;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Kelas abstrak komponen darah. Subclass menentukan masa simpan, rentang suhu,
 * dan syarat tambahan kelayakan (polimorfisme lewat overriding).
 */
public abstract class KomponenDarah implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String kode;
    private final String idDonor;
    private final GolonganDarah golongan;
    private final Rhesus rhesus;
    private final LocalDate tanggalAmbil;
    private double suhu;
    private StatusKantong status;

    protected KomponenDarah(String kode, String idDonor, GolonganDarah golongan,
                            Rhesus rhesus, LocalDate tanggalAmbil, double suhu) {
        this.kode = Validasi.wajibIsi(kode, "Kode kantong");
        this.idDonor = Validasi.wajibIsi(idDonor, "ID pendonor");
        this.golongan = Validasi.wajibAda(golongan, "Golongan darah");
        this.rhesus = Validasi.wajibAda(rhesus, "Rhesus");
        this.tanggalAmbil = Validasi.wajibAda(tanggalAmbil, "Tanggal ambil");
        this.suhu = Validasi.suhuValid(suhu);
        this.status = StatusKantong.TERSEDIA;
    }

    // ---- kontrak yang di-override subclass ----
    public abstract LocalDate hitungMasaKedaluwarsa();
    public abstract boolean cekKelayakanDistribusi(LocalDate tanggalCek);
    public abstract String getRingkasanAturanSimpan();
    public abstract JenisKomponen getJenis();

    /** Hook agitasi. Default tidak berlaku; hanya Trombosit yang menggunakannya. */
    protected void terapkanAgitasi(boolean agitasi) { }

    // ---- getter ----
    public String getKode() { return kode; }
    public String getIdDonor() { return idDonor; }
    public GolonganDarah getGolongan() { return golongan; }
    public Rhesus getRhesus() { return rhesus; }
    public LocalDate getTanggalAmbil() { return tanggalAmbil; }
    public double getSuhu() { return suhu; }
    public StatusKantong getStatus() { return status; }

    /** Tanggal kedaluwarsa adalah batas eksklusif: pada tanggal itu sudah tidak layak. */
    public final boolean isKedaluwarsa(LocalDate tanggalCek) {
        Validasi.wajibAda(tanggalCek, "Tanggal cek");
        return !tanggalCek.isBefore(hitungMasaKedaluwarsa());
    }

    /** Pemeriksaan dasar yang dipakai semua subclass, ditambah rentang suhu masing-masing. */
    protected final boolean layakDasar(LocalDate tanggalCek, double suhuMin, double suhuMax) {
        Validasi.wajibAda(tanggalCek, "Tanggal cek");
        return status == StatusKantong.TERSEDIA
                && !tanggalCek.isBefore(tanggalAmbil)
                && tanggalCek.isBefore(hitungMasaKedaluwarsa())
                && suhu >= suhuMin && suhu <= suhuMax;
    }

    /** Mengubah kondisi penyimpanan. Kantong yang sudah terdistribusi tidak dapat diubah. */
    public void ubahKondisi(double suhuBaru, boolean agitasi, boolean karantina) {
        if (status == StatusKantong.TERDISTRIBUSI) {
            throw new IllegalStateException("Kantong " + kode + " sudah terdistribusi.");
        }
        double s = Validasi.suhuValid(suhuBaru);
        this.suhu = s;
        terapkanAgitasi(agitasi);
        this.status = karantina ? StatusKantong.KARANTINA : StatusKantong.TERSEDIA;
    }

    /** Dipanggil service setelah distribusi berhasil. Hanya kantong TERSEDIA yang boleh keluar. */
    public void tandaiTerdistribusi() {
        if (status != StatusKantong.TERSEDIA) {
            throw new IllegalStateException("Kantong " + kode + " berstatus " + status
                    + " dan tidak dapat didistribusikan.");
        }
        this.status = StatusKantong.TERDISTRIBUSI;
    }
}
