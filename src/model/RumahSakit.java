package model;

public class RumahSakit {
    private final String id;
    private final String nama;
    private final String alamat;

    public RumahSakit(String id, String nama, String alamat) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("ID rumah sakit wajib diisi");
        if (nama == null || nama.isBlank()) throw new IllegalArgumentException("Nama rumah sakit wajib diisi");
        this.id = id.trim();
        this.nama = nama.trim();
        this.alamat = alamat == null ? "" : alamat.trim();
    }

    public String getId() { return id; }
    public String getNama() { return nama; }
    public String getAlamat() { return alamat; }

    @Override
    public String toString() { return nama + " (" + id + ")"; }
}