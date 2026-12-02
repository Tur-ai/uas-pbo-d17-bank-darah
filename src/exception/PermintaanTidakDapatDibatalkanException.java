package exception;

public class PermintaanTidakDapatDibatalkanException extends RuntimeException {
    public PermintaanTidakDapatDibatalkanException(String id, Object status) {
        super("Permintaan " + id + " tidak dapat dibatalkan karena berstatus " + status);
    }
}