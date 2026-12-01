package model;

import java.time.LocalDate;

/** Trombosit: simpan 5 hari pada suhu 20 sampai 24 derajat Celsius dengan agitasi aktif. */
public class Trombosit extends KomponenDarah {
    private static final long serialVersionUID = 1L;
    public static final int MASA_SIMPAN_HARI = 5;
    public static final double SUHU_MIN = 20.0;
    public static final double SUHU_MAX = 24.0;

    private boolean agitasiAktif;

    public Trombosit(String kode, String idDonor, GolonganDarah golongan,
                     Rhesus rhesus, LocalDate tanggalAmbil, double suhu, boolean agitasiAktif) {
        super(kode, idDonor, golongan, rhesus, tanggalAmbil, suhu);
        this.agitasiAktif = agitasiAktif;
    }

    public boolean isAgitasiAktif() { return agitasiAktif; }

    @Override
    protected void terapkanAgitasi(boolean agitasi) { this.agitasiAktif = agitasi; }

    @Override
    public LocalDate hitungMasaKedaluwarsa() {
        return getTanggalAmbil().plusDays(MASA_SIMPAN_HARI);
    }

    @Override
    public boolean cekKelayakanDistribusi(LocalDate tanggalCek) {
        return agitasiAktif && layakDasar(tanggalCek, SUHU_MIN, SUHU_MAX);
    }

    @Override
    public String getRingkasanAturanSimpan() {
        return "Trombosit: simpan " + MASA_SIMPAN_HARI + " hari, suhu "
                + SUHU_MIN + " sampai " + SUHU_MAX + " °C, agitasi harus aktif";
    }

    @Override
    public JenisKomponen getJenis() { return JenisKomponen.TROMBOSIT; }
}
