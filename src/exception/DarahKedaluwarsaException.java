package exception;

/**
 * Dilempar ketika seluruh stok yang cocok dan masih tersedia sudah kedaluwarsa,
 * sehingga tidak ada kantong yang layak didistribusikan.
 * Stok, antrean, dan riwayat aktif tidak berubah.
 */
public class DarahKedaluwarsaException extends Exception {
    private static final long serialVersionUID = 1L;

    public DarahKedaluwarsaException(String pesan) {
        super(pesan);
    }
}
