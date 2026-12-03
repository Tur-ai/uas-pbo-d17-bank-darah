package model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Satu baris kebutuhan dalam permintaan darah: jenis komponen, golongan darah, rhesus,
 * dan jumlah kantong.
 * Item hanya hidup di dalam PermintaanDarah (composition) dan tidak mempunyai penyimpanan
 * sendiri. Semua atribut final sehingga item tidak dapat diubah setelah permintaan dibuat.
 */
public class ItemPermintaan implements Serializable {
    private static final long serialVersionUID = 1L;

    private final JenisKomponen jenis;
    private final GolonganDarah golongan;
    private final Rhesus rhesus;
    private final int jumlah;

    public ItemPermintaan(JenisKomponen jenis, GolonganDarah golongan, Rhesus rhesus, int jumlah) {
        this.jenis = Validasi.wajibAda(jenis, "Jenis komponen");
        this.golongan = Validasi.wajibAda(golongan, "Golongan darah");
        this.rhesus = Validasi.wajibAda(rhesus, "Rhesus");
        if (jumlah <= 0) {
            throw new IllegalArgumentException("Jumlah kantong harus lebih dari 0.");
        }
        this.jumlah = jumlah;
    }

    public JenisKomponen getJenis() { return jenis; }
    public GolonganDarah getGolongan() { return golongan; }
    public Rhesus getRhesus() { return rhesus; }
    public int getJumlah() { return jumlah; }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ItemPermintaan lain)) {
            return false;
        }
        return jumlah == lain.jumlah
                && jenis == lain.jenis
                && golongan == lain.golongan
                && rhesus == lain.rhesus;
    }

    @Override
    public int hashCode() {
        return Objects.hash(jenis, golongan, rhesus, jumlah);
    }

    @Override
    public String toString() {
        return jumlah + " kantong " + jenis + " " + golongan + " " + rhesus;
    }
}
