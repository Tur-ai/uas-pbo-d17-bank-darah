package exception;

/**
 * Dilempar ketika stok kantong yang layak dan cocok tidak mencukupi jumlah permintaan.
 * Stok, antrean, dan riwayat aktif tidak berubah.
 */
public class StokDarahTidakCukupException extends Exception {
    private static final long serialVersionUID = 1L;

    public StokDarahTidakCukupException(String pesan) {
        super(pesan);
    }
}
