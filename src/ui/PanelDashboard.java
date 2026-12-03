package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import model.BankDarah;
import model.JadwalDonor;
import model.KomponenDarah;
import model.PermintaanDarah;
import model.StatusKantong;
import service.BankDarahService;

/**
 * Tab Dashboard: ringkasan keadaan bank, peringatan kedaluwarsa (sudah lewat dan
 * <=7 hari ke depan), kepala antrean, serta ringkasan aturan simpan komponen.
 * Semua angka dibaca dari snapshot service, bukan dihitung ulang dari tabel GUI.
 */
public class PanelDashboard extends JPanel implements MainFrame.TabBank {
    private static final long serialVersionUID = 1L;

    private final transient BankDarahService service;
    private final JLabel[] kartu = new JLabel[8];
    private final JTable tabelPeringatan = UiUtil.tabelBacaSaja(
            new String[]{"Kode", "Jenis", "Gol/Rh", "Tanggal Ambil", "Kedaluwarsa", "Status", "Peringatan"});
    private final JLabel kepalaAntrean = new JLabel();

    private static final String[] JUDUL_KARTU = {
            "Pendonor", "Jadwal Belum Selesai", "Kantong Tersedia", "Total Kantong",
            "Antrean Menunggu", "Riwayat Distribusi", "Kedaluwarsa", "Segera (<=7 hari)"
    };

    public PanelDashboard(BankDarahService service) {
        this.service = service;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel gridKartu = new JPanel(new GridLayout(2, 4, 8, 8));
        for (int i = 0; i < kartu.length; i++) {
            kartu[i] = new JLabel("-", SwingConstants.CENTER);
            kartu[i].setFont(kartu[i].getFont().deriveFont(Font.BOLD, 20f));
            JPanel pembungkus = new JPanel(new BorderLayout());
            pembungkus.setBorder(BorderFactory.createTitledBorder(JUDUL_KARTU[i]));
            pembungkus.add(kartu[i], BorderLayout.CENTER);
            gridKartu.add(pembungkus);
        }
        add(gridKartu, BorderLayout.NORTH);

        JPanel tengah = UiUtil.panelBerjudul("Peringatan kedaluwarsa stok (belum terdistribusi)");
        tabelPeringatan.setDefaultRenderer(Object.class, new RendererPeringatan());
        tengah.add(UiUtil.gulung(tabelPeringatan), BorderLayout.CENTER);
        JPanel bawah = new JPanel(new BorderLayout(4, 4));
        kepalaAntrean.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        bawah.add(kepalaAntrean, BorderLayout.NORTH);
        JLabel aturan = new JLabel("<html><b>Aturan simpan:</b> "
                + "WholeBlood 35 hari (2-6 °C) | Trombosit 5 hari (20-24 °C, agitasi aktif) | "
                + "Plasma 365 hari (-30 s.d. -18 °C). Tanggal kedaluwarsa bersifat eksklusif.</html>");
        aturan.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        bawah.add(aturan, BorderLayout.SOUTH);
        tengah.add(bawah, BorderLayout.SOUTH);
        add(tengah, BorderLayout.CENTER);
    }

    @Override
    public void muatUlang() {
        BankDarah s = service.getSnapshot();
        LocalDate hari = LocalDate.now();
        long jadwalAktif = 0;
        for (JadwalDonor j : s.getSemuaJadwal()) {
            if (!j.isSelesai()) {
                jadwalAktif++;
            }
        }
        long tersedia = 0;
        for (KomponenDarah k : s.getSemuaStok()) {
            if (k.getStatus() == StatusKantong.TERSEDIA) {
                tersedia++;
            }
        }
        List<KomponenDarah> kedaluwarsa = s.getStokKedaluwarsa(hari);
        List<KomponenDarah> segera = s.getStokSegeraKedaluwarsa(hari, 7);

        kartu[0].setText(String.valueOf(s.getSemuaPendonor().size()));
        kartu[1].setText(String.valueOf(jadwalAktif));
        kartu[2].setText(String.valueOf(tersedia));
        kartu[3].setText(String.valueOf(s.getSemuaStok().size()));
        kartu[4].setText(String.valueOf(s.daftarAntreanTerurut().size()));
        kartu[5].setText(String.valueOf(s.getRiwayatDistribusi().size()));
        kartu[6].setText(String.valueOf(kedaluwarsa.size()));
        kartu[6].setForeground(kedaluwarsa.isEmpty() ? Color.BLACK : new Color(0xC62828));
        kartu[7].setText(String.valueOf(segera.size()));
        kartu[7].setForeground(segera.isEmpty() ? Color.BLACK : new Color(0xEF6C00));

        List<Object[]> baris = new ArrayList<>();
        for (KomponenDarah k : kedaluwarsa) {
            baris.add(barisPeringatan(k, "KEDALUWARSA"));
        }
        for (KomponenDarah k : segera) {
            baris.add(barisPeringatan(k, "Segera kedaluwarsa"));
        }
        UiUtil.isiBaris(tabelPeringatan, baris);

        PermintaanDarah kepala = s.lihatBerikutnya().orElse(null);
        if (kepala == null) {
            kepalaAntrean.setText("Kepala antrean: tidak ada permintaan MENUNGGU.");
        } else {
            kepalaAntrean.setText("Kepala antrean berikutnya: " + kepala.getId() + " - "
                    + kepala.getRumahSakit().getNama() + " (" + kepala.getPrioritas() + ", "
                    + kepala.getJumlahTotal() + " kantong, masuk " + UiUtil.teks(kepala.getWaktuMasuk()) + ").");
        }
    }

    private static Object[] barisPeringatan(KomponenDarah k, String peringatan) {
        return new Object[]{k.getKode(), k.getJenis(), k.getGolongan() + " " + k.getRhesus(),
                UiUtil.teks(k.getTanggalAmbil()), UiUtil.teks(k.hitungMasaKedaluwarsa()),
                k.getStatus(), peringatan};
    }

    /** Pewarnaan baris peringatan: merah untuk kedaluwarsa, oranye untuk segera. */
    private static final class RendererPeringatan extends DefaultTableCellRenderer {
    private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean terpilih,
                boolean fokus, int baris, int kolom) {
            Component c = super.getTableCellRendererComponent(tabel, nilai, terpilih, fokus, baris, kolom);
            if (!terpilih) {
                Object jenisPeringatan = tabel.getValueAt(baris, 6);
                if ("KEDALUWARSA".equals(jenisPeringatan)) {
                    c.setBackground(new Color(0xFFCDD2));
                } else {
                    c.setBackground(new Color(0xFFE0B2));
                }
            }
            return c;
        }
    }
}
