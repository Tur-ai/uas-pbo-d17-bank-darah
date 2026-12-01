package model;

import exception.PendonorTidakLayakException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Kumpulan aturan validasi dan batas donor. Dipakai model dan service. */
public final class Validasi {
    public static final int USIA_MIN = 17;
    public static final int USIA_MAX = 60;
    public static final double BERAT_MIN = 45.0;
    public static final int JEDA_MIN_HARI = 60;

    private Validasi() { }

    public static String wajibIsi(String nilai, String namaField) {
        if (nilai == null || nilai.isBlank()) {
            throw new IllegalArgumentException(namaField + " wajib diisi.");
        }
        return nilai.trim();
    }

    public static <T> T wajibAda(T nilai, String namaField) {
        if (nilai == null) {
            throw new IllegalArgumentException(namaField + " wajib diisi.");
        }
        return nilai;
    }

    public static double beratValid(double berat) {
        if (Double.isNaN(berat) || Double.isInfinite(berat) || berat <= 0) {
            throw new IllegalArgumentException("Berat badan harus lebih dari 0 kg.");
        }
        return berat;
    }

    public static double suhuValid(double suhu) {
        if (Double.isNaN(suhu) || Double.isInfinite(suhu)) {
            throw new IllegalArgumentException("Suhu harus berupa angka yang valid.");
        }
        return suhu;
    }

    /** Memeriksa usia, berat, dan interval donor pada tanggal tertentu. */
    public static void pastikanLayakDonor(Pendonor p, LocalDate tanggal)
            throws PendonorTidakLayakException {
        wajibAda(p, "Pendonor");
        wajibAda(tanggal, "Tanggal pemeriksaan");
        int usia = p.hitungUsia(tanggal);
        if (usia < USIA_MIN || usia > USIA_MAX) {
            throw new PendonorTidakLayakException("Usia pendonor " + usia
                    + " tahun, harus " + USIA_MIN + " sampai " + USIA_MAX + " tahun.");
        }
        if (p.getBerat() < BERAT_MIN) {
            throw new PendonorTidakLayakException("Berat badan " + p.getBerat()
                    + " kg, minimal " + BERAT_MIN + " kg.");
        }
        LocalDate terakhir = p.getDonasiTerakhir();
        if (terakhir != null) {
            long jeda = ChronoUnit.DAYS.between(terakhir, tanggal);
            if (jeda < JEDA_MIN_HARI) {
                throw new PendonorTidakLayakException("Jeda sejak donor terakhir "
                        + jeda + " hari, minimal " + JEDA_MIN_HARI + " hari.");
            }
        }
    }
}
