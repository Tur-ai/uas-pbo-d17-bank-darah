package exception;

/**
 * Dilempar ketika pendonor tidak memenuhi syarat usia, berat badan,
 * atau interval donor. Checked exception supaya service wajib menanganinya.
 */
public class PendonorTidakLayakException extends Exception {
    private static final long serialVersionUID = 1L;

    public PendonorTidakLayakException(String pesan) {
        super(pesan);
    }
}
