package storage;

import exception.PenyimpananException;
import model.BankDarah;

/**
 * Kontrak penyimpanan keadaan BankDarah. Implementasi menentukan format dan lokasi berkas.
 * Kegagalan simpan atau muat dilaporkan sebagai PenyimpananException.
 */
public interface Penyimpanan {
    /** True jika berkas data utama sudah ada. */
    boolean adaData();

    /** Menyimpan keadaan bank ke berkas utama. */
    void simpan(BankDarah bank) throws PenyimpananException;

    /** Memuat keadaan bank dari berkas utama; melempar jika berkas tidak ada atau rusak. */
    BankDarah muat() throws PenyimpananException;
}
