package exception;

import model.StatusPermintaan;

/**
 * Dilempar ketika pembatalan diminta untuk permintaan yang bukan berstatus MENUNGGU.
 * Permintaan yang sudah terpenuhi atau sudah dibatalkan tetap tersimpan sebagai catatan.
 */
public class PermintaanTidakDapatDibatalkanException extends Exception {
    private static final long serialVersionUID = 1L;

    public PermintaanTidakDapatDibatalkanException(String id, StatusPermintaan status) {
        super("Permintaan " + id + " tidak dapat dibatalkan karena berstatus " + status
                + "; hanya permintaan MENUNGGU yang dapat dibatalkan.");
    }
}
