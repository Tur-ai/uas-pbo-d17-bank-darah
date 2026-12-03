package storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;

/**
 * Konfigurasi dan pembuka koneksi JDBC MySQL untuk lapisan penyimpanan.
 *
 * Sumber konfigurasi (urutan prioritas):
 * 1. Variabel lingkungan DB_HOST, DB_PORT, DB_NAME, DB_USER, DB_PASSWORD.
 * 2. Berkas db.properties pada direktori kerja (kunci db.host, db.port, db.name,
 *    db.user, db.password).
 * 3. Nilai bawaan: localhost:3306, basis data bank_darah_d17, pengguna bankdarah.
 *
 * Koneksi dibuka per operasi lalu ditutup kembali (try-with-resources pada pemanggil),
 * sesuai skala aplikasi desktop satu proses. Driver JDBC (mysql-connector-j) harus
 * berada pada classpath; kegagalan pemuatan driver dilaporkan dengan pesan yang jelas.
 */
public final class KoneksiDb {
    public static final String HOST_BAWAAN = "localhost";
    public static final int PORT_BAWAAN = 3306;
    public static final String NAMA_DB_BAWAAN = "bank_darah_d17";
    public static final String USER_BAWAAN = "bankdarah";
    public static final String PASSWORD_BAWAAN = "bankdarah123";

    private final String host;
    private final int port;
    private final String namaDb;
    private final String user;
    private final String password;

    public KoneksiDb(String host, int port, String namaDb, String user, String password) {
        this.host = Objects.requireNonNull(host, "Host wajib diisi");
        this.port = port;
        this.namaDb = Objects.requireNonNull(namaDb, "Nama basis data wajib diisi");
        this.user = Objects.requireNonNull(user, "User wajib diisi");
        this.password = password == null ? "" : password;
    }

    /** Membaca konfigurasi dari lingkungan, lalu db.properties, lalu nilai bawaan. */
    public static KoneksiDb dariKonfigurasi() {
        return dariKonfigurasi(Paths.get("db.properties"));
    }

    public static KoneksiDb dariKonfigurasi(Path berkasProperti) {
        Properties prop = new Properties();
        if (berkasProperti != null && Files.isRegularFile(berkasProperti)) {
            try (InputStream in = Files.newInputStream(berkasProperti)) {
                prop.load(in);
            } catch (IOException e) {
                throw new IllegalStateException(
                        "Gagal membaca " + berkasProperti + ": " + e.getMessage(), e);
            }
        }
        String host = pilih("DB_HOST", prop, "db.host", HOST_BAWAAN);
        int port;
        try {
            port = Integer.parseInt(pilih("DB_PORT", prop, "db.port", String.valueOf(PORT_BAWAAN)));
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Nilai db.port bukan angka: "
                    + pilih("DB_PORT", prop, "db.port", ""), e);
        }
        String namaDb = pilih("DB_NAME", prop, "db.name", NAMA_DB_BAWAAN);
        String user = pilih("DB_USER", prop, "db.user", USER_BAWAAN);
        String password = pilih("DB_PASSWORD", prop, "db.password", PASSWORD_BAWAAN);
        return new KoneksiDb(host, port, namaDb, user, password);
    }

    private static String pilih(String env, Properties prop, String kunci, String bawaan) {
        String nilai = System.getenv(env);
        if (nilai == null || nilai.isBlank()) {
            nilai = prop.getProperty(kunci);
        }
        return (nilai == null || nilai.isBlank()) ? bawaan : nilai.trim();
    }

    /** URL JDBC dengan parameter yang aman untuk MySQL 5.7/8.x dan MariaDB. */
    public String urlJdbc() {
        return "jdbc:mysql://" + host + ":" + port + "/" + namaDb
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
                + "&characterEncoding=UTF-8&rewriteBatchedStatements=true"
                + "&connectTimeout=5000&socketTimeout=30000";
    }

    /**
     * Membuka koneksi baru. Pemanggil wajib menutupnya.
     * SQLException diteruskan agar lapisan penyimpanan menerjemahkannya menjadi
     * PenyimpananException dengan konteks operasi.
     */
    public Connection bukaKoneksi() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver MySQL (mysql-connector-j) tidak ditemukan di classpath. "
                    + "Pastikan lib/mysql-connector-j-8.0.33.jar ikut pada classpath "
                    + "(skrip run/test sudah menambahkannya).", e);
        }
        return DriverManager.getConnection(urlJdbc(), user, password);
    }

    /** Salinan konfigurasi dengan nama basis data berbeda (dipakai runner untuk DB uji). */
    public KoneksiDb denganNamaDb(String namaBaru) {
        return new KoneksiDb(host, port, namaBaru, user, password);
    }

    public String getHost() { return host; }
    public int getPort() { return port; }
    public String getNamaDb() { return namaDb; }
    public String getUser() { return user; }

    /** Deskripsi singkat untuk ditampilkan GUI, tanpa kata sandi. */
    public String deskripsi() {
        return "MySQL " + user + "@" + host + ":" + port + "/" + namaDb;
    }
}
