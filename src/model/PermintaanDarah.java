package model;

import exception.PermintaanTidakDapatDibatalkanException;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Permintaan darah dari rumah sakit.
 * Permintaan memiliki satu atau lebih ItemPermintaan (composition): item dibuat oleh
 * permintaan dan tidak dapat diakses atau disimpan secara terpisah.
 * Urutan alami permintaan dipakai oleh PriorityQueue: urgensi, waktu masuk, lalu ID.
 */
public class PermintaanDarah implements Comparable<PermintaanDarah>, Serializable {
    private static final long serialVersionUID = 1L;

    /** Urutan antrean: urgensi, waktu masuk, lalu ID. */
    private static final Comparator<PermintaanDarah> URUTAN =
            Comparator.comparing(PermintaanDarah::getPrioritas)
                      .thenComparing(PermintaanDarah::getWaktuMasuk)
                      .thenComparing(PermintaanDarah::getId);

    private final String id;
    private final RumahSakit rumahSakit;
    private final List<ItemPermintaan> items;
    private final Prioritas prioritas;
    private final LocalDateTime waktuMasuk;
    private StatusPermintaan status = StatusPermintaan.MENUNGGU;
    private String catatanStatus = "";

    public PermintaanDarah(String id, RumahSakit rumahSakit, Prioritas prioritas,
                           LocalDateTime waktuMasuk, ItemPermintaan... items) {
        this.id = Validasi.wajibIsi(id, "ID permintaan");
        this.rumahSakit = Validasi.wajibAda(rumahSakit, "Rumah sakit");
        this.prioritas = Validasi.wajibAda(prioritas, "Prioritas");
        this.waktuMasuk = Validasi.wajibAda(waktuMasuk, "Waktu masuk");
        if (items == null || items.length == 0) {
            throw new IllegalArgumentException("Permintaan harus memiliki minimal satu item.");
        }
        for (ItemPermintaan item : items) {
            Validasi.wajibAda(item, "Item permintaan");
        }
        this.items = List.copyOf(Arrays.asList(items));
    }

    public String getId() { return id; }
    public RumahSakit getRumahSakit() { return rumahSakit; }

    /** Daftar item kebutuhan; daftar ini tidak dapat diubah. */
    public List<ItemPermintaan> getItems() { return items; }

    /** Jumlah kantong seluruh item. */
    public int getJumlahTotal() {
        int total = 0;
        for (ItemPermintaan item : items) {
            total += item.getJumlah();
        }
        return total;
    }

    public Prioritas getPrioritas() { return prioritas; }
    public LocalDateTime getWaktuMasuk() { return waktuMasuk; }
    public StatusPermintaan getStatus() { return status; }
    public String getCatatanStatus() { return catatanStatus; }

    /** Pembatalan hanya sah untuk permintaan yang masih MENUNGGU. */
    public void batalkan(String alasan) throws PermintaanTidakDapatDibatalkanException {
        if (status != StatusPermintaan.MENUNGGU) {
            throw new PermintaanTidakDapatDibatalkanException(id, status);
        }
        status = StatusPermintaan.DIBATALKAN;
        catatanStatus = alasan == null ? "" : alasan;
    }

    /** Dipanggil setelah seluruh kebutuhan permintaan terpenuhi. */
    public void tandaiTerpenuhi(String catatan) {
        if (status != StatusPermintaan.MENUNGGU) {
            throw new IllegalStateException("Permintaan " + id + " tidak berstatus MENUNGGU");
        }
        status = StatusPermintaan.TERPENUHI;
        catatanStatus = catatan == null ? "" : catatan;
    }

    @Override
    public int compareTo(PermintaanDarah lain) {
        return URUTAN.compare(this, lain);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PermintaanDarah lain)) {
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
        return id + " - " + rumahSakit.getNama() + " (" + prioritas + ", "
                + getJumlahTotal() + " kantong, " + status + ")";
    }
}
