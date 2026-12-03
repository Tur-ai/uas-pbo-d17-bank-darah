package ui;

import exception.PenyimpananException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import service.BankDarahService;
import storage.MySqlStorage;
import storage.Penyimpanan;
import storage.SerialisasiStorage;

/**
 * Titik masuk aplikasi GUI (kontrak kelompok: main class ui.Main).
 *
 * Pemilihan penyimpanan:
 * - Argumen --mysql  : paksa MySQL (bawaan).
 * - Argumen --file   : paksa berkas serialisasi data/bank-darah.ser (mode luring).
 * - Tanpa argumen    : kunci "storage" pada db.properties (mysql/file); bawaan mysql.
 *
 * Konfigurasi MySQL dibaca oleh storage.KoneksiDb (lingkungan DB_*, db.properties,
 * lalu nilai bawaan localhost:3306/bank_darah_d17). Skema tabel dibuat otomatis pada
 * penyimpanan pertama; seed awal hanya dibentuk bila basis data belum berisi data.
 */
public final class Main {
    private Main() { }

    public static void main(String[] args) {
        String mode = tentukanMode(args);
        System.out.println("Smart Blood Donation & Distribution System - D17");
        System.out.println("Java: " + System.getProperty("java.version")
                + " | Mode penyimpanan: " + mode);

        Penyimpanan penyimpanan;
        String deskripsi;
        if (mode.equals("file")) {
            SerialisasiStorage berkas = new SerialisasiStorage("data");
            penyimpanan = berkas;
            deskripsi = "Berkas lokal " + berkas.getBerkas();
        } else {
            MySqlStorage mysql = MySqlStorage.dariKonfigurasi();
            penyimpanan = mysql;
            deskripsi = mysql.getKoneksi().deskripsi();
        }

        BankDarahService service;
        try {
            service = BankDarahService.buka(penyimpanan);
        } catch (PenyimpananException | IllegalStateException e) {
            gagalBuka(mode, deskripsi, e);
            return;
        }

        System.out.println("Penyimpanan aktif: " + deskripsi);
        pasangLookAndFeel();
        SwingUtilities.invokeLater(() -> new MainFrame(service, deskripsi).setVisible(true));
    }

    private static String tentukanMode(String[] args) {
        for (String arg : args) {
            if (arg.equalsIgnoreCase("--file")) {
                return "file";
            }
            if (arg.equalsIgnoreCase("--mysql")) {
                return "mysql";
            }
        }
        Path properti = Paths.get("db.properties");
        if (Files.isRegularFile(properti)) {
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(properti)) {
                p.load(in);
            } catch (IOException e) {
                System.err.println("Peringatan: gagal membaca db.properties: " + e.getMessage());
            }
            String nilai = p.getProperty("storage", "mysql").trim().toLowerCase();
            if (nilai.equals("file") || nilai.equals("mysql")) {
                return nilai;
            }
            System.err.println("Peringatan: nilai storage='" + nilai
                    + "' tidak dikenal; memakai mysql.");
        }
        return "mysql";
    }

    private static void pasangLookAndFeel() {
        try {
            for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    UIManager.setLookAndFeel(info.getClassName());
                    return;
                }
            }
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            System.err.println("Peringatan: memakai LookAndFeel bawaan (" + e.getMessage() + ").");
        }
    }

    private static void gagalBuka(String mode, String deskripsi, Exception e) {
        String pesan = "Aplikasi tidak dapat dibuka.\n\n" + e.getMessage();
        if (mode.equals("mysql")) {
            pesan += "\n\nLangkah pemeriksaan:\n"
                    + "1. Pastikan server MySQL berjalan (mis. XAMPP: start MySQL).\n"
                    + "2. Buat basis data dan pengguna sekali dengan sql/setup.sql\n"
                    + "   (phpMyAdmin atau: mysql -u root -p < sql/setup.sql).\n"
                    + "3. Sesuaikan db.properties bila host/port/user berbeda.\n"
                    + "4. Alternatif tanpa MySQL: jalankan dengan argumen --file.";
        }
        System.err.println(pesan);
        if (!GraphicsEnvironment.isHeadless()) {
            JOptionPane.showMessageDialog(null, pesan, "Gagal membuka penyimpanan",
                    JOptionPane.ERROR_MESSAGE);
        }
        System.exit(1);
    }
}
