package model;

import java.time.LocalDate;

/** Darah utuh: simpan 35 hari pada suhu 2 sampai 6 derajat Celsius. */
public class WholeBlood extends KomponenDarah {
    private static final long serialVersionUID = 1L;
    public static final int MASA_SIMPAN_HARI = 35;
    public static final double SUHU_MIN = 2.0;
    public static final double SUHU_MAX = 6.0;

    public WholeBlood(String kode, String idDonor, GolonganDarah golongan,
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
        return "Whole blood: simpan " + MASA_SIMPAN_HARI + " hari, suhu "
                + SUHU_MIN + " sampai " + SUHU_MAX + " °C";
    }

    @Override
    public JenisKomponen getJenis() { return JenisKomponen.WHOLE_BLOOD; }
}
