package exception;

/**
 * Dilempar saat data masukan tidak valid, tidak ditemukan, atau melanggar aturan bisnis,
 * misalnya ID kosong, ID sudah dipakai, atau referensi belum terdaftar.
 * Checked exception supaya service dan GUI wajib menanganinya.
 */
public class DataTidakValidException extends Exception {
    private static final long serialVersionUID = 1L;

    public DataTidakValidException(String pesan) {
        super(pesan);
    }
}
