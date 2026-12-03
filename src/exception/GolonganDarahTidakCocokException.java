package exception;

/**
 * Dilempar ketika tidak ada stok komponen yang diminta yang cocok dengan golongan darah
 * dan rhesus permintaan. Stok, antrean, dan riwayat aktif tidak berubah.
 */
public class GolonganDarahTidakCocokException extends Exception {
    private static final long serialVersionUID = 1L;

    public GolonganDarahTidakCocokException(String pesan) {
        super(pesan);
    }
}
