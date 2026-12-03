package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import model.BankDarah;
import service.BankDarahService;

/**
 * Jendela utama dengan lima tab sesuai kontrak Anggota 3:
 * Dashboard, Pendonor & Jadwal, Inventaris, Permintaan & Distribusi, Riwayat.
 *
 * MainFrame hanya merangkai tab dan menyegarkan tampilan. Seluruh perubahan data
 * diproses melalui BankDarahService pada masing-masing panel; GUI tidak menghitung
 * prioritas maupun FEFO sendiri. Setelah aksi berhasil, semua tab dimuat ulang
 * dari snapshot service agar tampilan selalu konsisten dengan keadaan aktif.
 */
public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    /** Kontrak tab yang dapat dimuat ulang dari snapshot service. */
    public interface TabBank {
        void muatUlang();
    }

    private final transient BankDarahService service;
    private final JTabbedPane tab = new JTabbedPane();
    private final JLabel statusBar = new JLabel();
    private final transient TabBank[] panelTab;

    public MainFrame(BankDarahService service, String deskripsiPenyimpanan) {
        super("Smart Blood Donation & Distribution System - D17");
        this.service = service;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1150, 740);
        setLocationRelativeTo(null);

        PanelDashboard dashboard = new PanelDashboard(service);
        PanelPendonor pendonor = new PanelPendonor(service, this::muatUlangSemua);
        PanelInventaris inventaris = new PanelInventaris(service, this::muatUlangSemua);
        PanelPermintaan permintaan = new PanelPermintaan(service, this::muatUlangSemua);
        PanelRiwayat riwayat = new PanelRiwayat(service);
        panelTab = new TabBank[]{dashboard, pendonor, inventaris, permintaan, riwayat};

        tab.addTab("Dashboard", dashboard);
        tab.addTab("Pendonor & Jadwal", pendonor);
        tab.addTab("Inventaris", inventaris);
        tab.addTab("Permintaan & Distribusi", permintaan);
        tab.addTab("Riwayat", riwayat);
        tab.addChangeListener(e -> panelTab[tab.getSelectedIndex()].muatUlang());

        JPanel atas = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton tombolSegarkan = new JButton("Muat Ulang Semua Tab");
        tombolSegarkan.addActionListener(e -> muatUlangSemua());
        atas.add(tombolSegarkan);
        atas.add(new JLabel("Penyimpanan: " + deskripsiPenyimpanan));

        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        statusBar.setHorizontalAlignment(SwingConstants.LEFT);

        setLayout(new BorderLayout());
        add(atas, BorderLayout.NORTH);
        add(tab, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
        muatUlangSemua();
    }

    /** Memuat ulang seluruh tab dari satu snapshot yang sama agar antar-tab konsisten. */
    public void muatUlangSemua() {
        for (TabBank panel : panelTab) {
            panel.muatUlang();
        }
        BankDarah snapshot = service.getSnapshot();
        LocalDate hari = LocalDate.now();
        int kedaluwarsa = snapshot.getStokKedaluwarsa(hari).size();
        int segera = snapshot.getStokSegeraKedaluwarsa(hari, 7).size();
        int antre = snapshot.daftarAntreanTerurut().size();
        statusBar.setText("Hari ini " + UiUtil.teks(hari) + "  |  Antrean menunggu: " + antre
                + "  |  Kantong kedaluwarsa: " + kedaluwarsa
                + "  |  Segera kedaluwarsa (<=7 hari): " + segera);
    }
}
