package model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Rumah sakit yang dapat mengajukan permintaan darah.
 * Identitas rumah sakit tidak dapat diubah setelah dibuat.
 */
public class RumahSakit implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final String nama;
    private final String alamat;

    public RumahSakit(String id, String nama, String alamat) {
        this.id = Validasi.wajibIsi(id, "ID rumah sakit");
        this.nama = Validasi.wajibIsi(nama, "Nama rumah sakit");
        this.alamat = alamat == null ? "" : alamat.trim();
    }

    public String getId() { return id; }
    public String getNama() { return nama; }
    public String getAlamat() { return alamat; }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof RumahSakit lain)) {
            return false;
        }
        return id.equals(lain.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return nama + " (" + id + ")";
    }
}
