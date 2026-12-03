package model;

/**
 * Tingkat urgensi permintaan darah. Urutan deklarasi enum dipakai sebagai kunci prioritas:
 * DARURAT_KRITIS diproses sebelum MENDESAK, lalu REGULER.
 */
public enum Prioritas {
    DARURAT_KRITIS, MENDESAK, REGULER
}
