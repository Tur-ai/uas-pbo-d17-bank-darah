package exception;

/**
 * Dilempar saat data gagal disimpan ke berkas atau berkas tidak dapat dibaca,
 * misalnya karena rusak (korup) atau isinya bukan data BankDarah.
 * Checked exception supaya service dan GUI wajib menanganinya.
 */
public class PenyimpananException extends Exception {
    private static final long serialVersionUID = 1L;

    public PenyimpananException(String pesan) {
        super(pesan);
    }

    public PenyimpananException(String pesan, Throwable penyebab) {
        super(pesan, penyebab);
    }
}
