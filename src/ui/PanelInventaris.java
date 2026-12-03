package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableCellRenderer;
import model.BankDarah;
import model.GolonganDarah;
import model.JenisKomponen;
import model.KomponenDarah;
import model.Rhesus;
import model.StatusKantong;
import model.Trombosit;
import service.BankDarahService;

/**
 * Tab Inventaris: daftar stok dengan filter (kata kunci, jenis, golongan, rhesus,
 * hanya layak) dan perubahan kondisi simpan. Kelayakan dihitung model melalui
 * service.cariStok(..., hanyaLayak); GUI hanya menyaring tampilan tambahan
 * berdasarkan kata kunci dan mewarnai baris kedaluwarsa/segera kedaluwarsa.
 */
public class PanelInventaris extends JPanel implements MainFrame.TabBank {
    private static final long serialVersionUID = 1L;

    private final transient BankDarahService service;
    private final transient Runnable setelahPerubahan;

    private final JTextField kataKunci = new JTextField(14);
    private final JComboBox<JenisKomponen> filterJenis = UiUtil.comboEnum(JenisKomponen.class, true);
    private final JComboBox<GolonganDarah> filterGol = UiUtil.comboEnum(GolonganDarah.class, true);
    private final JComboBox<Rhesus> filterRh = UiUtil.comboEnum(Rhesus.class, true);
    private final JCheckBox hanyaLayak = new JCheckBox("Hanya layak distribusi");

    private final JTable tabelStok = UiUtil.tabelBacaSaja(new String[]{
            "Kode", "Donor", "Jenis", "Gol/Rh", "Tanggal Ambil", "Kedaluwarsa",
            "Suhu (°C)", "Agitasi", "Status", "Layak Hari Ini"});
    private final JLabel ringkasan = new JLabel();
    /** Indeks stok dari pemuatan terakhir; dipakai renderer agar tidak menyalin snapshot per sel. */
    private final transient java.util.Map<String, KomponenDarah> indeksStok = new java.util.HashMap<>();

    public PanelInventaris(BankDarahService service, Runnable setelahPerubahan) {
        this.service = service;
        this.setelahPerubahan = setelahPerubahan;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel filter = new JPanel(new FlowLayout(FlowLayout.LEFT));
        filter.add(new JLabel("Kata kunci (kode/donor):"));
        filter.add(kataKunci);
        filter.add(new JLabel("Jenis:"));
        filter.add(filterJenis);
        filter.add(new JLabel("Golongan:"));
        filter.add(filterGol);
        filter.add(new JLabel("Rhesus:"));
        filter.add(filterRh);
        filter.add(hanyaLayak);
        JButton cari = new JButton("Terapkan Filter");
        cari.addActionListener(e -> muatUlang());
        JButton reset = new JButton("Reset");
        reset.addActionListener(e -> {
            kataKunci.setText("");
            filterJenis.setSelectedIndex(0);
            filterGol.setSelectedIndex(0);
            filterRh.setSelectedIndex(0);
            hanyaLayak.setSelected(false);
            muatUlang();
        });
        filter.add(cari);
        filter.add(reset);
        add(filter, BorderLayout.NORTH);

        tabelStok.setDefaultRenderer(Object.class, new RendererStok());
        JPanel tengah = UiUtil.panelBerjudul("Stok kantong darah");
        tengah.add(UiUtil.gulung(tabelStok), BorderLayout.CENTER);
        JPanel bawah = new JPanel(new BorderLayout());
        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton ubahKondisi = new JButton("Ubah Kondisi Kantong Terpilih");
        ubahKondisi.addActionListener(e -> dialogUbahKondisi());
        JButton aturan = new JButton("Lihat Aturan Simpan");
        aturan.addActionListener(e -> lihatAturanSimpan());
        aksi.add(ubahKondisi);
        aksi.add(aturan);
        bawah.add(aksi, BorderLayout.WEST);
        ringkasan.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        bawah.add(ringkasan, BorderLayout.SOUTH);
        JLabel legenda = new JLabel("Legenda: merah = kedaluwarsa, oranye = segera (<=7 hari), abu-abu = karantina/terdistribusi.");
        legenda.setBorder(BorderFactory.createEmptyBorder(2, 6, 2, 6));
        JPanel keterangan = new JPanel(new BorderLayout());
        keterangan.add(bawah, BorderLayout.NORTH);
        keterangan.add(legenda, BorderLayout.SOUTH);
        tengah.add(keterangan, BorderLayout.SOUTH);
        add(tengah, BorderLayout.CENTER);
    }

    @Override
    public void muatUlang() {
        LocalDate hari = LocalDate.now();
        indeksStok.clear();
        for (KomponenDarah k : service.getSnapshot().getSemuaStok()) {
            indeksStok.put(k.getKode(), k);
        }
        // Kelayakan dan filter identitas darah dikerjakan service (bukan GUI).
        List<KomponenDarah> hasil = service.cariStok(
                (JenisKomponen) filterJenis.getSelectedItem(),
                (GolonganDarah) filterGol.getSelectedItem(),
                (Rhesus) filterRh.getSelectedItem(),
                hanyaLayak.isSelected());
        String kunci = kataKunci.getText().trim().toLowerCase(Locale.ROOT);
        List<Object[]> baris = new ArrayList<>();
        int layak = 0;
        for (KomponenDarah k : hasil) {
            // Penyaringan tampilan tambahan berdasarkan kata kunci, bukan aturan bisnis.
            if (!kunci.isEmpty()
                    && !k.getKode().toLowerCase(Locale.ROOT).contains(kunci)
                    && !k.getIdDonor().toLowerCase(Locale.ROOT).contains(kunci)) {
                continue;
            }
            boolean layakHariIni = k.cekKelayakanDistribusi(hari);
            if (layakHariIni) {
                layak++;
            }
            String agitasi = k instanceof Trombosit t ? (t.isAgitasiAktif() ? "Aktif" : "Mati") : "-";
            baris.add(new Object[]{k.getKode(), k.getIdDonor(), k.getJenis(),
                    k.getGolongan() + " " + k.getRhesus(), UiUtil.teks(k.getTanggalAmbil()),
                    UiUtil.teks(k.hitungMasaKedaluwarsa()), k.getSuhu(), agitasi,
                    k.getStatus(), layakHariIni ? "Ya" : "Tidak"});
        }
        UiUtil.isiBaris(tabelStok, baris);
        ringkasan.setText("Menampilkan " + baris.size() + " kantong; layak distribusi hari ini: " + layak + ".");
    }

    private void dialogUbahKondisi() {
        KomponenDarah k = kantongTerpilih();
        if (k == null) {
            return;
        }
        JTextField suhu = new JTextField(String.valueOf(k.getSuhu()), 8);
        boolean agitasiAwal = k instanceof Trombosit t && t.isAgitasiAktif();
        JCheckBox agitasi = new JCheckBox("Agitasi aktif", agitasiAwal);
        agitasi.setEnabled(k instanceof Trombosit);
        JCheckBox karantina = new JCheckBox("Karantina (tidak boleh didistribusikan)",
                k.getStatus() == StatusKantong.KARANTINA);
        JPanel form = UiUtil.formulir(new Object[][]{
                {"Kantong", UiUtil.teksTerkunci(k.getKode() + " (" + k.getJenis() + ", "
                        + k.getGolongan() + " " + k.getRhesus() + ")")},
                {"Suhu simpan (°C)", suhu}, {"", agitasi}, {"", karantina},
                {"Aturan", UiUtil.teksTerkunci(k.getRingkasanAturanSimpan())}});
        if (!UiUtil.dialogFormulir(this, "Ubah Kondisi Kantong " + k.getKode(), form)) {
            return;
        }
        boolean ok = UiUtil.jalankanAksi(this, () -> service.ubahKondisi(k.getKode(),
                UiUtil.parseAngka(suhu.getText(), "Suhu"), agitasi.isSelected(), karantina.isSelected()));
        if (ok) {
            setelahPerubahan.run();
            UiUtil.info(this, "Kondisi kantong " + k.getKode() + " diperbarui dan tersimpan.", "Berhasil");
        }
    }

    private void lihatAturanSimpan() {
        KomponenDarah k = kantongTerpilih();
        if (k == null) {
            return;
        }
        UiUtil.info(this, k.getKode() + " - " + k.getJenis() + "\n" + k.getRingkasanAturanSimpan()
                + "\nKedaluwarsa: " + UiUtil.teks(k.hitungMasaKedaluwarsa())
                + " (batas eksklusif: pada tanggal ini sudah tidak layak).", "Aturan Simpan");
    }

    private KomponenDarah kantongTerpilih() {
        int baris = tabelStok.getSelectedRow();
        if (baris < 0) {
            UiUtil.info(this, "Pilih satu kantong pada tabel terlebih dahulu.", "Pilih kantong");
            return null;
        }
        String kode = String.valueOf(tabelStok.getValueAt(baris, 0));
        BankDarah s = service.getSnapshot();
        return s.cariKantong(kode).orElse(null);
    }

    /** Pewarnaan baris stok menurut keadaan kedaluwarsa/status kantong. */
    private final class RendererStok extends DefaultTableCellRenderer {
    private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable tabel, Object nilai, boolean terpilih,
                boolean fokus, int baris, int kolom) {
            Component c = super.getTableCellRendererComponent(tabel, nilai, terpilih, fokus, baris, kolom);
            if (!terpilih) {
                String kode = String.valueOf(tabel.getValueAt(baris, 0));
                KomponenDarah k = indeksStok.get(kode);
                Color latar = Color.WHITE;
                if (k != null) {
                    LocalDate hari = LocalDate.now();
                    if (k.getStatus() == StatusKantong.TERDISTRIBUSI
                            || k.getStatus() == StatusKantong.KARANTINA) {
                        latar = new Color(0xE0E0E0);
                    } else if (k.isKedaluwarsa(hari)) {
                        latar = new Color(0xFFCDD2);
                    } else if (!k.hitungMasaKedaluwarsa().isAfter(hari.plusDays(7))) {
                        latar = new Color(0xFFE0B2);
                    }
                }
                c.setBackground(latar);
            }
            return c;
        }
    }
}
