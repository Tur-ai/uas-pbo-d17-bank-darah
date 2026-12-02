package exception;

/**
 * Dilempar saat data gagal disimpan atau dibaca dari file.
 * Sengaja unchecked agar bisa dipakai di dalam Runnable autosave.
 */
public class PenyimpananException extends RuntimeException {

    public PenyimpananException(String pesan) {
        super(pesan);
    }

    public PenyimpananException(String pesan, Throwable penyebab) {
        super(pesan, penyebab);
    }
}