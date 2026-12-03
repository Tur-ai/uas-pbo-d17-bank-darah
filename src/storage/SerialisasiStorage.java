package storage;

import exception.PenyimpananException;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Objects;
import model.BankDarah;

/**
 * Penyimpanan keadaan BankDarah dengan serialisasi Java ke berkas bank-darah.ser.
 *
 * Penulisan dilakukan ke berkas sementara lalu berkas sementara dipindahkan menggantikan
 * berkas utama, sehingga berkas utama tidak rusak jika proses berhenti di tengah penulisan.
 * Berkas sementara selalu dibersihkan pada finally.
 *
 * Ini adalah penyimpanan setelah perubahan berhasil, bukan pencadangan otomatis:
 * tidak ada salinan historis yang disimpan untuk pemulihan.
 */
public class SerialisasiStorage implements Penyimpanan {
    private static final String NAMA_BERKAS = "bank-darah.ser";
    private static final String NAMA_SEMENTARA = "bank-darah.tmp";

    private final Path folder;
    private final Path berkas;

    public SerialisasiStorage(Path folder) {
        this.folder = Objects.requireNonNull(folder, "Folder penyimpanan wajib diisi");
        this.berkas = folder.resolve(NAMA_BERKAS);
    }

    public SerialisasiStorage(String folder) {
        this(Paths.get(folder));
    }

    public Path getBerkas() {
        return berkas;
    }

    @Override
    public boolean adaData() {
        return Files.exists(berkas);
    }

    @Override
    public void simpan(BankDarah bank) throws PenyimpananException {
        Objects.requireNonNull(bank, "BankDarah wajib diisi");
        Path sementara = folder.resolve(NAMA_SEMENTARA);
        try {
            Files.createDirectories(folder);
            try (OutputStream out = new BufferedOutputStream(Files.newOutputStream(sementara));
                 ObjectOutputStream oos = new ObjectOutputStream(out)) {
                oos.writeObject(bank);
            }
            try {
                Files.move(sementara, berkas,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException | FileAlreadyExistsException e) {
                Files.move(sementara, berkas, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new PenyimpananException("Gagal menyimpan data ke " + berkas + ": " + e.getMessage(), e);
        } finally {
            try {
                Files.deleteIfExists(sementara);
            } catch (IOException ignored) {
                // Kegagalan membersihkan berkas sementara tidak mengubah berkas utama.
            }
        }
    }

    @Override
    public BankDarah muat() throws PenyimpananException {
        if (!adaData()) {
            throw new PenyimpananException("Berkas data tidak ditemukan: " + berkas);
        }
        try (InputStream in = new BufferedInputStream(Files.newInputStream(berkas));
             ObjectInputStream ois = new ObjectInputStream(in)) {
            Object isi = ois.readObject();
            if (!(isi instanceof BankDarah bank)) {
                throw new PenyimpananException("Isi berkas " + berkas + " bukan data BankDarah.");
            }
            return bank;
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            throw new PenyimpananException(
                    "Berkas data " + berkas + " rusak atau tidak dapat dibaca: " + e.getMessage(), e);
        }
    }
}
