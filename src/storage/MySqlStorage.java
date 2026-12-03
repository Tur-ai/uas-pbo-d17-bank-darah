package storage;

import exception.PenyimpananException;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import model.BankDarah;
import model.DistribusiDarah;
import model.GolonganDarah;
import model.ItemPermintaan;
import model.JadwalDonor;
import model.JenisKomponen;
import model.KomponenDarah;
import model.Pendonor;
import model.PermintaanDarah;
import model.PlasmaDarah;
import model.Prioritas;
import model.Rhesus;
import model.RumahSakit;
import model.StatusKantong;
import model.StatusPermintaan;
import model.Trombosit;
import model.WholeBlood;

/**
 * Penyimpanan keadaan BankDarah langsung ke basis data MySQL melalui JDBC.
 *
 * Skema relasional (dibuat otomatis saat penyimpanan pertama):
 * pendonor, jadwal_donor, kantong, rumah_sakit, permintaan, item_permintaan,
 * distribusi, distribusi_kantong, dan meta_bank. Kunci asing menjaga integritas
 * referensi (jadwal/kantong ke pendonor, permintaan ke RS, item ke permintaan,
 * distribusi ke permintaan dan kantong).
 *
 * Pola transaksi mengikuti kontrak service: satu simpan = satu transaksi.
 * Seluruh isi tabel diganti dengan keadaan salinan secara atomik (DELETE lalu
 * INSERT batch, diakhiri COMMIT). Jika ada kegagalan, ROLLBACK dijalankan dan
 * isi basis data tetap seperti semula, sehingga keadaan aktif layanan tidak pernah
 * berubah setengah jalan. Skala data tugas (puluhan-ratusan baris) membuat strategi
 * snapshot penuh ini sederhana dan aman; tidak ada pemenuhan parsial.
 *
 * Pemuatan membangun kembali objek model melalui konstruktor dan metode publiknya,
 * lalu memanggil BankDarah.pulihkan tanpa menjalankan ulang validasi bisnis,
 * sehingga data historis (donasi lama, permintaan selesai) kembali apa adanya.
 *
 * Penanda meta_bank('inisialisasi','1') membedakan "basis data kosong" (seed perlu
 * dibentuk) dari "sudah ada data". Kegagalan koneksi saat pemeriksaan dilaporkan
 * sebagai IllegalStateException karena kontrak adaData() tidak melempar checked
 * exception; GUI menangkap dan menampilkannya sebagai pesan kesalahan.
 */
public class MySqlStorage implements Penyimpanan {
    public static final String VERSI_SKEMA = "1";
    private static final String KUNCI_INISIALISASI = "inisialisasi";
    private static final String KUNCI_COUNTER = "counter_distribusi";
    private static final String KUNCI_VERSI = "versi_skema";
    private static final String KUNCI_TERAKHIR_SIMPAN = "terakhir_simpan";

    private final KoneksiDb koneksi;

    public MySqlStorage(KoneksiDb koneksi) {
        this.koneksi = Objects.requireNonNull(koneksi, "Konfigurasi koneksi wajib diisi");
    }

    /** Penyimpanan dengan konfigurasi dari lingkungan/db.properties/nilai bawaan. */
    public static MySqlStorage dariKonfigurasi() {
        return new MySqlStorage(KoneksiDb.dariKonfigurasi());
    }

    public KoneksiDb getKoneksi() {
        return koneksi;
    }

    // ---------------- Kontrak Penyimpanan ----------------

    @Override
    public boolean adaData() {
        try (Connection c = koneksi.bukaKoneksi()) {
            if (!tabelAda(c, "meta_bank")) {
                return false;
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT nilai FROM meta_bank WHERE kunci = ?")) {
                ps.setString(1, KUNCI_INISIALISASI);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && "1".equals(rs.getString(1));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Tidak dapat memeriksa data pada " + koneksi.deskripsi()
                    + ": " + e.getMessage()
                    + ". Pastikan server MySQL berjalan dan konfigurasi db.properties benar.", e);
        }
    }

    @Override
    public void simpan(BankDarah bank) throws PenyimpananException {
        Objects.requireNonNull(bank, "BankDarah wajib diisi");
        try (Connection c = koneksi.bukaKoneksi()) {
            boolean autoCommitLama = c.getAutoCommit();
            try {
                pastikanSkema(c);
                c.setAutoCommit(false);
                hapusSemuaIsi(c);
                tulisPendonor(c, bank.getSemuaPendonor());
                tulisJadwal(c, bank.getSemuaJadwal());
                tulisKantong(c, bank.getSemuaStok());
                tulisRumahSakit(c, bank.getSemuaRumahSakit());
                tulisPermintaan(c, bank.getSemuaPermintaan());
                tulisDistribusi(c, bank.getRiwayatDistribusi());
                // Invarian aggregate: setiap distribusi menaikkan counter tepat sekali dan
                // riwayat tidak pernah dihapus, sehingga counter == jumlah riwayat.
                tulisMeta(c, bank.getRiwayatDistribusi().size());
                c.commit();
            } catch (SQLException e) {
                cobaRollback(c);
                throw new PenyimpananException("Gagal menyimpan keadaan ke " + koneksi.deskripsi()
                        + ": " + e.getMessage() + ". Transaksi di-rollback; data lama tetap utuh.", e);
            } finally {
                cobaAutoCommit(c, autoCommitLama);
            }
        } catch (SQLException e) {
            throw new PenyimpananException("Gagal membuka koneksi ke " + koneksi.deskripsi()
                    + ": " + e.getMessage(), e);
        }
    }

    @Override
    public BankDarah muat() throws PenyimpananException {
        try (Connection c = koneksi.bukaKoneksi()) {
            if (!tabelAda(c, "meta_bank") || !"1".equals(bacaMeta(c, KUNCI_INISIALISASI))) {
                throw new PenyimpananException("Belum ada data BankDarah pada " + koneksi.deskripsi()
                        + ". Jalankan aplikasi sekali agar seed awal dibentuk.");
            }
            String versi = bacaMeta(c, KUNCI_VERSI);
            if (versi != null && !VERSI_SKEMA.equals(versi)) {
                throw new PenyimpananException("Versi skema basis data " + versi
                        + " tidak dikenali aplikasi (didukung: " + VERSI_SKEMA + ").");
            }
            Map<String, Pendonor> pendonor = bacaPendonor(c);
            Map<String, JadwalDonor> jadwal = bacaJadwal(c);
            Map<String, KomponenDarah> kantong = bacaKantong(c);
            Map<String, RumahSakit> rs = bacaRumahSakit(c);
            Map<String, PermintaanDarah> permintaan = bacaPermintaan(c, rs);
            List<DistribusiDarah> riwayat = bacaDistribusi(c, permintaan, kantong);
            String nilaiCounter = bacaMeta(c, KUNCI_COUNTER);
            int counter;
            try {
                counter = Integer.parseInt(nilaiCounter);
            } catch (NumberFormatException e) {
                throw new PenyimpananException("Meta counter_distribusi pada " + koneksi.deskripsi()
                        + " rusak atau hilang: " + nilaiCounter);
            }
            try {
                return BankDarah.pulihkan(new ArrayList<>(pendonor.values()),
                        new ArrayList<>(jadwal.values()), new ArrayList<>(kantong.values()),
                        new ArrayList<>(rs.values()), new ArrayList<>(permintaan.values()),
                        riwayat, counter);
            } catch (IllegalArgumentException e) {
                throw new PenyimpananException("Data pada " + koneksi.deskripsi()
                        + " tidak konsisten dan tidak dapat dimuat: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new PenyimpananException("Gagal memuat data dari " + koneksi.deskripsi()
                    + ": " + e.getMessage(), e);
        }
    }

    // ---------------- Skema ----------------

    private void pastikanSkema(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.executeUpdate("CREATE TABLE IF NOT EXISTS meta_bank ("
                    + "kunci VARCHAR(50) PRIMARY KEY, nilai VARCHAR(255) NOT NULL"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS pendonor ("
                    + "id VARCHAR(30) PRIMARY KEY, nama VARCHAR(100) NOT NULL, "
                    + "tanggal_lahir DATE NOT NULL, berat DOUBLE NOT NULL, "
                    + "golongan VARCHAR(5) NOT NULL, rhesus VARCHAR(10) NOT NULL, "
                    + "donasi_terakhir DATE NULL"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS rumah_sakit ("
                    + "id VARCHAR(30) PRIMARY KEY, nama VARCHAR(100) NOT NULL, "
                    + "alamat VARCHAR(200) NOT NULL"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS jadwal_donor ("
                    + "id VARCHAR(30) PRIMARY KEY, id_donor VARCHAR(30) NOT NULL, "
                    + "waktu DATETIME NOT NULL, lokasi VARCHAR(150) NOT NULL, "
                    + "selesai TINYINT(1) NOT NULL DEFAULT 0, "
                    + "CONSTRAINT fk_jadwal_donor FOREIGN KEY (id_donor) REFERENCES pendonor(id)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS kantong ("
                    + "kode VARCHAR(30) PRIMARY KEY, id_donor VARCHAR(30) NOT NULL, "
                    + "jenis VARCHAR(15) NOT NULL, golongan VARCHAR(5) NOT NULL, "
                    + "rhesus VARCHAR(10) NOT NULL, tanggal_ambil DATE NOT NULL, "
                    + "suhu DOUBLE NOT NULL, agitasi TINYINT(1) NOT NULL DEFAULT 0, "
                    + "status VARCHAR(15) NOT NULL, "
                    + "CONSTRAINT fk_kantong_donor FOREIGN KEY (id_donor) REFERENCES pendonor(id)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS permintaan ("
                    + "id VARCHAR(30) PRIMARY KEY, id_rs VARCHAR(30) NOT NULL, "
                    + "prioritas VARCHAR(20) NOT NULL, waktu_masuk DATETIME NOT NULL, "
                    + "status VARCHAR(15) NOT NULL, catatan_status VARCHAR(255) NOT NULL, "
                    + "CONSTRAINT fk_permintaan_rs FOREIGN KEY (id_rs) REFERENCES rumah_sakit(id)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS item_permintaan ("
                    + "id_permintaan VARCHAR(30) NOT NULL, urutan INT NOT NULL, "
                    + "jenis VARCHAR(15) NOT NULL, golongan VARCHAR(5) NOT NULL, "
                    + "rhesus VARCHAR(10) NOT NULL, jumlah INT NOT NULL, "
                    + "PRIMARY KEY (id_permintaan, urutan), "
                    + "CONSTRAINT fk_item_permintaan FOREIGN KEY (id_permintaan) REFERENCES permintaan(id)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS distribusi ("
                    + "id VARCHAR(30) PRIMARY KEY, id_permintaan VARCHAR(30) NOT NULL, "
                    + "waktu DATETIME NOT NULL, "
                    + "CONSTRAINT fk_distribusi_permintaan FOREIGN KEY (id_permintaan) REFERENCES permintaan(id)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS distribusi_kantong ("
                    + "id_distribusi VARCHAR(30) NOT NULL, urutan INT NOT NULL, "
                    + "kode_kantong VARCHAR(30) NOT NULL, "
                    + "PRIMARY KEY (id_distribusi, urutan), "
                    + "CONSTRAINT fk_dk_distribusi FOREIGN KEY (id_distribusi) REFERENCES distribusi(id), "
                    + "CONSTRAINT fk_dk_kantong FOREIGN KEY (kode_kantong) REFERENCES kantong(kode)"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4");
        }
    }

    private static boolean tabelAda(Connection c, String nama) throws SQLException {
        try (ResultSet rs = c.getMetaData().getTables(c.getCatalog(), null, nama, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    // ---------------- Penulisan (satu transaksi) ----------------

    private static void hapusSemuaIsi(Connection c) throws SQLException {
        // Urutan anak -> induk agar kunci asing tidak menolak penghapusan.
        String[] tabel = {"distribusi_kantong", "distribusi", "item_permintaan", "permintaan",
                "kantong", "jadwal_donor", "rumah_sakit", "pendonor"};
        try (Statement s = c.createStatement()) {
            for (String t : tabel) {
                s.executeUpdate("DELETE FROM " + t);
            }
        }
    }

    private static void tulisPendonor(Connection c, List<Pendonor> daftar) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO pendonor (id, nama, tanggal_lahir, berat, golongan, rhesus, donasi_terakhir) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)")) {
            for (Pendonor p : daftar) {
                ps.setString(1, p.getId());
                ps.setString(2, p.getNama());
                ps.setDate(3, Date.valueOf(p.getTanggalLahir()));
                ps.setDouble(4, p.getBerat());
                ps.setString(5, p.getGolongan().name());
                ps.setString(6, p.getRhesus().name());
                if (p.getDonasiTerakhir() == null) {
                    ps.setNull(7, Types.DATE);
                } else {
                    ps.setDate(7, Date.valueOf(p.getDonasiTerakhir()));
                }
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void tulisJadwal(Connection c, List<JadwalDonor> daftar) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO jadwal_donor (id, id_donor, waktu, lokasi, selesai) VALUES (?, ?, ?, ?, ?)")) {
            for (JadwalDonor j : daftar) {
                ps.setString(1, j.getId());
                ps.setString(2, j.getIdDonor());
                ps.setTimestamp(3, Timestamp.valueOf(j.getWaktu()));
                ps.setString(4, j.getLokasi());
                ps.setInt(5, j.isSelesai() ? 1 : 0);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void tulisKantong(Connection c, List<KomponenDarah> daftar) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO kantong (kode, id_donor, jenis, golongan, rhesus, tanggal_ambil, suhu, agitasi, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            for (KomponenDarah k : daftar) {
                ps.setString(1, k.getKode());
                ps.setString(2, k.getIdDonor());
                ps.setString(3, k.getJenis().name());
                ps.setString(4, k.getGolongan().name());
                ps.setString(5, k.getRhesus().name());
                ps.setDate(6, Date.valueOf(k.getTanggalAmbil()));
                ps.setDouble(7, k.getSuhu());
                ps.setInt(8, (k instanceof Trombosit t && t.isAgitasiAktif()) ? 1 : 0);
                ps.setString(9, k.getStatus().name());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void tulisRumahSakit(Connection c, List<RumahSakit> daftar) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO rumah_sakit (id, nama, alamat) VALUES (?, ?, ?)")) {
            for (RumahSakit rs : daftar) {
                ps.setString(1, rs.getId());
                ps.setString(2, rs.getNama());
                ps.setString(3, rs.getAlamat());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private static void tulisPermintaan(Connection c, List<PermintaanDarah> daftar) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO permintaan (id, id_rs, prioritas, waktu_masuk, status, catatan_status) "
                        + "VALUES (?, ?, ?, ?, ?, ?)");
             PreparedStatement psi = c.prepareStatement(
                "INSERT INTO item_permintaan (id_permintaan, urutan, jenis, golongan, rhesus, jumlah) "
                        + "VALUES (?, ?, ?, ?, ?, ?)")) {
            for (PermintaanDarah p : daftar) {
                ps.setString(1, p.getId());
                ps.setString(2, p.getRumahSakit().getId());
                ps.setString(3, p.getPrioritas().name());
                ps.setTimestamp(4, Timestamp.valueOf(p.getWaktuMasuk()));
                ps.setString(5, p.getStatus().name());
                ps.setString(6, p.getCatatanStatus() == null ? "" : p.getCatatanStatus());
                ps.addBatch();
                int urutan = 0;
                for (ItemPermintaan item : p.getItems()) {
                    psi.setString(1, p.getId());
                    psi.setInt(2, urutan++);
                    psi.setString(3, item.getJenis().name());
                    psi.setString(4, item.getGolongan().name());
                    psi.setString(5, item.getRhesus().name());
                    psi.setInt(6, item.getJumlah());
                    psi.addBatch();
                }
            }
            ps.executeBatch();
            psi.executeBatch();
        }
    }

    private static void tulisDistribusi(Connection c, List<DistribusiDarah> daftar) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO distribusi (id, id_permintaan, waktu) VALUES (?, ?, ?)");
             PreparedStatement psk = c.prepareStatement(
                "INSERT INTO distribusi_kantong (id_distribusi, urutan, kode_kantong) VALUES (?, ?, ?)")) {
            for (DistribusiDarah d : daftar) {
                ps.setString(1, d.getId());
                ps.setString(2, d.getPermintaan().getId());
                ps.setTimestamp(3, Timestamp.valueOf(d.getWaktu()));
                ps.addBatch();
                int urutan = 0;
                for (KomponenDarah k : d.getKantong()) {
                    // Urutan FEFO saat distribusi ikut disimpan agar riwayat kembali sama.
                    psk.setString(1, d.getId());
                    psk.setInt(2, urutan++);
                    psk.setString(3, k.getKode());
                    psk.addBatch();
                }
            }
            ps.executeBatch();
            psk.executeBatch();
        }
    }

    private static void tulisMeta(Connection c, int counterDistribusi) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "REPLACE INTO meta_bank (kunci, nilai) VALUES (?, ?)")) {
            String[][] isi = {
                    {KUNCI_INISIALISASI, "1"},
                    {KUNCI_VERSI, VERSI_SKEMA},
                    {KUNCI_COUNTER, String.valueOf(counterDistribusi)},
                    {KUNCI_TERAKHIR_SIMPAN, LocalDateTime.now().toString()},
            };
            for (String[] baris : isi) {
                ps.setString(1, baris[0]);
                ps.setString(2, baris[1]);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    // ---------------- Pembacaan ----------------

    private static String bacaMeta(Connection c, String kunci) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT nilai FROM meta_bank WHERE kunci = ?")) {
            ps.setString(1, kunci);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private static Map<String, Pendonor> bacaPendonor(Connection c) throws SQLException {
        Map<String, Pendonor> hasil = new LinkedHashMap<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM pendonor ORDER BY id")) {
            while (rs.next()) {
                Date terakhir = rs.getDate("donasi_terakhir");
                Pendonor p = new Pendonor(rs.getString("id"), rs.getString("nama"),
                        rs.getDate("tanggal_lahir").toLocalDate(), rs.getDouble("berat"),
                        GolonganDarah.valueOf(rs.getString("golongan")),
                        Rhesus.valueOf(rs.getString("rhesus")),
                        terakhir == null ? null : terakhir.toLocalDate());
                hasil.put(p.getId(), p);
            }
        }
        return hasil;
    }

    private static Map<String, JadwalDonor> bacaJadwal(Connection c) throws SQLException {
        Map<String, JadwalDonor> hasil = new LinkedHashMap<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM jadwal_donor ORDER BY id")) {
            while (rs.next()) {
                JadwalDonor j = new JadwalDonor(rs.getString("id"), rs.getString("id_donor"),
                        rs.getTimestamp("waktu").toLocalDateTime(), rs.getString("lokasi"));
                if (rs.getInt("selesai") == 1) {
                    j.tandaiSelesai();
                }
                hasil.put(j.getId(), j);
            }
        }
        return hasil;
    }

    private static Map<String, KomponenDarah> bacaKantong(Connection c) throws SQLException {
        Map<String, KomponenDarah> hasil = new LinkedHashMap<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM kantong ORDER BY kode")) {
            while (rs.next()) {
                String kode = rs.getString("kode");
                String idDonor = rs.getString("id_donor");
                JenisKomponen jenis = JenisKomponen.valueOf(rs.getString("jenis"));
                GolonganDarah gol = GolonganDarah.valueOf(rs.getString("golongan"));
                Rhesus rh = Rhesus.valueOf(rs.getString("rhesus"));
                LocalDate ambil = rs.getDate("tanggal_ambil").toLocalDate();
                double suhu = rs.getDouble("suhu");
                boolean agitasi = rs.getInt("agitasi") == 1;
                StatusKantong status = StatusKantong.valueOf(rs.getString("status"));
                KomponenDarah k = switch (jenis) {
                    case WHOLE_BLOOD -> new WholeBlood(kode, idDonor, gol, rh, ambil, suhu);
                    case TROMBOSIT -> new Trombosit(kode, idDonor, gol, rh, ambil, suhu, agitasi);
                    case PLASMA -> new PlasmaDarah(kode, idDonor, gol, rh, ambil, suhu);
                };
                if (status == StatusKantong.KARANTINA) {
                    k.ubahKondisi(suhu, agitasi, true);
                } else if (status == StatusKantong.TERDISTRIBUSI) {
                    k.tandaiTerdistribusi();
                }
                hasil.put(kode, k);
            }
        }
        return hasil;
    }

    private static Map<String, RumahSakit> bacaRumahSakit(Connection c) throws SQLException {
        Map<String, RumahSakit> hasil = new LinkedHashMap<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM rumah_sakit ORDER BY id")) {
            while (rs.next()) {
                RumahSakit rsObj = new RumahSakit(rs.getString("id"), rs.getString("nama"),
                        rs.getString("alamat"));
                hasil.put(rsObj.getId(), rsObj);
            }
        }
        return hasil;
    }

    private static Map<String, PermintaanDarah> bacaPermintaan(Connection c, Map<String, RumahSakit> rsMap)
            throws SQLException {
        Map<String, List<ItemPermintaan>> items = new LinkedHashMap<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM item_permintaan ORDER BY id_permintaan, urutan")) {
            while (rs.next()) {
                items.computeIfAbsent(rs.getString("id_permintaan"), k -> new ArrayList<>())
                        .add(new ItemPermintaan(JenisKomponen.valueOf(rs.getString("jenis")),
                                GolonganDarah.valueOf(rs.getString("golongan")),
                                Rhesus.valueOf(rs.getString("rhesus")), rs.getInt("jumlah")));
            }
        }
        Map<String, PermintaanDarah> hasil = new LinkedHashMap<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM permintaan ORDER BY id")) {
            while (rs.next()) {
                String id = rs.getString("id");
                RumahSakit rsObj = rsMap.get(rs.getString("id_rs"));
                if (rsObj == null) {
                    throw new SQLException("Permintaan " + id + " menunjuk RS yang tidak ada.");
                }
                List<ItemPermintaan> daftarItem = items.get(id);
                if (daftarItem == null || daftarItem.isEmpty()) {
                    throw new SQLException("Permintaan " + id + " tidak memiliki item.");
                }
                PermintaanDarah p = new PermintaanDarah(id, rsObj,
                        Prioritas.valueOf(rs.getString("prioritas")),
                        rs.getTimestamp("waktu_masuk").toLocalDateTime(),
                        daftarItem.toArray(new ItemPermintaan[0]));
                StatusPermintaan status = StatusPermintaan.valueOf(rs.getString("status"));
                String catatan = rs.getString("catatan_status");
                if (status == StatusPermintaan.TERPENUHI) {
                    p.tandaiTerpenuhi(catatan);
                } else if (status == StatusPermintaan.DIBATALKAN) {
                    try {
                        // Objek baru selalu MENUNGGU, sehingga pembatalan pemulihan ini sah.
                        p.batalkan(catatan);
                    } catch (exception.PermintaanTidakDapatDibatalkanException e) {
                        throw new SQLException("Gagal memulihkan status DIBATALKAN permintaan " + id, e);
                    }
                }
                hasil.put(id, p);
            }
        }
        return hasil;
    }

    private static List<DistribusiDarah> bacaDistribusi(Connection c, Map<String, PermintaanDarah> permintaan,
                                                        Map<String, KomponenDarah> kantong) throws SQLException {
        Map<String, List<KomponenDarah>> kantongPerDistribusi = new LinkedHashMap<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM distribusi_kantong ORDER BY id_distribusi, urutan")) {
            while (rs.next()) {
                String kode = rs.getString("kode_kantong");
                KomponenDarah k = kantong.get(kode);
                if (k == null) {
                    throw new SQLException("Distribusi menunjuk kantong yang tidak ada: " + kode);
                }
                kantongPerDistribusi.computeIfAbsent(rs.getString("id_distribusi"), x -> new ArrayList<>()).add(k);
            }
        }
        List<DistribusiDarah> hasil = new ArrayList<>();
        try (Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT * FROM distribusi ORDER BY id")) {
            while (rs.next()) {
                String id = rs.getString("id");
                PermintaanDarah p = permintaan.get(rs.getString("id_permintaan"));
                List<KomponenDarah> daftarKantong = kantongPerDistribusi.get(id);
                if (p == null || daftarKantong == null || daftarKantong.isEmpty()) {
                    throw new SQLException("Distribusi " + id + " kehilangan permintaan atau kantongnya.");
                }
                hasil.add(new DistribusiDarah(id, p, rs.getTimestamp("waktu").toLocalDateTime(), daftarKantong));
            }
        }
        return hasil;
    }

    // ---------------- Utilitas transaksi ----------------

    private static void cobaRollback(Connection c) {
        try {
            c.rollback();
        } catch (SQLException diabaikan) {
            // Rollback gagal (mis. koneksi putus); pesan utama tetap dilaporkan pemanggil.
        }
    }

    private static void cobaAutoCommit(Connection c, boolean nilai) {
        try {
            c.setAutoCommit(nilai);
        } catch (SQLException diabaikan) {
            // Koneksi akan ditutup pemanggil; kegagalan pemulihan autoCommit tidak berbahaya.
        }
    }
}
