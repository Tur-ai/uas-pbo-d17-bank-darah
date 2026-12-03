package model;

import java.time.LocalDate;

/** Plasma: simpan 365 hari pada suhu -30 sampai -18 derajat Celsius. */
public class PlasmaDarah extends KomponenDarah {
    private static final long serialVersionUID = 1L;
    public static final int MASA_SIMPAN_HARI = 365;
    public static final double SUHU_MIN = -30.0;
    public static final double SUHU_MAX = -18.0;

    public PlasmaDarah(String kode, String idDonor, GolonganDarah golongan,
                       Rhesus rhesus, LocalDate tanggalAmbil, double suhu) {
        super(kode, idDonor, golongan, rhesus, tanggalAmbil, suhu);
    }

    @Override
    public LocalDate hitungMasaKedaluwarsa() {
        return getTanggalAmbil().plusDays(MASA_SIMPAN_HARI);
    }

    @Override
    public boolean cekKelayakanDistribusi(LocalDate tanggalCek) {
        return layakDasar(tanggalCek, SUHU_MIN, SUHU_MAX);
    }

    @Override
    public String getRingkasanAturanSimpan() {
        return "Plasma: simpan " + MASA_SIMPAN_HARI + " hari, suhu "
                + SUHU_MIN + " sampai " + SUHU_MAX + " °C";
    }

    @Override
    public JenisKomponen getJenis() { return JenisKomponen.PLASMA; }
}
