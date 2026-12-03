package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.JSplitPane;
import model.BankDarah;
import model.DistribusiDarah;
import model.GolonganDarah;
import model.ItemPermintaan;
import model.JenisKomponen;
import model.KomponenDarah;
import model.PermintaanDarah;
import model.Prioritas;
import model.Rhesus;
import model.RumahSakit;
import model.StatusPermintaan;
import service.BankDarahService;

/**
 * Tab Permintaan & Distribusi: pendaftaran rumah sakit, pengajuan permintaan,
 * antrean prioritas, pembatalan permintaan MENUNGGU, dan pemrosesan distribusi.
 *
 * Kontrak integrasi dipatuhi: antrean ditampilkan menurut
 * snapshot.daftarAntreanTerurut() dan distribusi selalu memanggil
 * service.prosesDistribusi() yang memproses kepala antrean sistem dengan FEFO.
 * GUI tidak memilih kantong sendiri dan tidak menghitung ulang prioritas;
 * pengurutan baris tabel (klik header) tidak memengaruhi kepala antrean.
 */
public class PanelPermintaan extends JPanel implements MainFrame.TabBank {
    private static final long serialVersionUID = 1L;

    private final transient BankDarahService service;
    private final transient Runnable setelahPerubahan;

    private final JTable tabelRs = UiUtil.tabelBacaSaja(new String[]{"ID RS", "Nama", "Alamat"});
    private final JTable tabelAntrean = UiUtil.tabelBacaSaja(new String[]{
            "Posisi", "ID Permintaan", "Rumah Sakit", "Prioritas", "Waktu Masuk", "Kebutuhan", "Total Kantong"});
    private final JTable tabelPermintaan = UiUtil.tabelBacaSaja(new String[]{
            "ID Permintaan", "Rumah Sakit", "Prioritas", "Waktu Masuk", "Status", "Catatan"});
    private final JLabel infoKepala = new JLabel();

    public PanelPermintaan(BankDarahService service, Runnable setelahPerubahan) {
        this.service = service;
        this.setelahPerubahan = setelahPerubahan;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // Bagian atas: rumah sakit dan antrean.
        JPanel bagianRs = UiUtil.panelBerjudul("Rumah sakit terdaftar");
        bagianRs.add(UiUtil.gulung(tabelRs), BorderLayout.CENTER);
        JPanel aksiRs = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton daftarRs = new JButton("Daftar Rumah Sakit");
        daftarRs.addActionListener(e -> dialogDaftarRs());
        aksiRs.add(daftarRs);
        bagianRs.add(aksiRs, BorderLayout.SOUTH);

        JPanel bagianAntrean = UiUtil.panelBerjudul("Antrean prioritas (urut: urgensi, waktu masuk, ID)");
        bagianAntrean.add(UiUtil.gulung(tabelAntrean), BorderLayout.CENTER);
        infoKepala.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        bagianAntrean.add(infoKepala, BorderLayout.SOUTH);

        JSplitPane atas = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, bagianRs, bagianAntrean);
        atas.setResizeWeight(0.35);

        // Bagian bawah: seluruh permintaan dan aksi.
        JPanel bagianPermintaan = UiUtil.panelBerjudul("Semua permintaan (termasuk terpenuhi/dibatalkan)");
        bagianPermintaan.add(UiUtil.gulung(tabelPermintaan), BorderLayout.CENTER);
        JPanel aksi = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton ajukan = new JButton("Ajukan Permintaan");
        ajukan.addActionListener(e -> dialogAjukanPermintaan());
        JButton batalkan = new JButton("Batalkan Permintaan Terpilih");
        batalkan.addActionListener(e -> dialogBatalkan());
        JButton proses = new JButton("Proses Distribusi (Kepala Antrean)");
        proses.addActionListener(e -> prosesDistribusi());
        aksi.add(ajukan);
        aksi.add(batalkan);
        aksi.add(proses);
        JLabel catatan = new JLabel("Distribusi diproses oleh service dengan FEFO; urutan baris tabel tidak mengubah kepala antrean.");
        JPanel bawahAksi = new JPanel(new BorderLayout());
        bawahAksi.add(aksi, BorderLayout.WEST);
        catatan.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 4));
        bawahAksi.add(catatan, BorderLayout.SOUTH);
        bagianPermintaan.add(bawahAksi, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, atas, bagianPermintaan);
        split.setResizeWeight(0.45);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void muatUlang() {
        BankDarah s = service.getSnapshot();
        List<Object[]> barisRs = new ArrayList<>();
        for (RumahSakit rs : s.getSemuaRumahSakit()) {
            barisRs.add(new Object[]{rs.getId(), rs.getNama(), rs.getAlamat()});
        }
        UiUtil.isiBaris(tabelRs, barisRs);

        List<Object[]> barisAntrean = new ArrayList<>();
        int posisi = 1;
        for (PermintaanDarah p : s.daftarAntreanTerurut()) {
            barisAntrean.add(new Object[]{posisi++, p.getId(), p.getRumahSakit().getNama(),
                    p.getPrioritas(), UiUtil.teks(p.getWaktuMasuk()), ringkasanItem(p), p.getJumlahTotal()});
        }
        UiUtil.isiBaris(tabelAntrean, barisAntrean);
        PermintaanDarah kepala = s.lihatBerikutnya().orElse(null);
        infoKepala.setText(kepala == null ? "Tidak ada permintaan MENUNGGU."
                : "Kepala antrean: " + kepala.getId() + " (" + kepala.getPrioritas() + ", "
                        + kepala.getJumlahTotal() + " kantong) - " + kepala.getRumahSakit().getNama());

        List<Object[]> barisPermintaan = new ArrayList<>();
        for (PermintaanDarah p : s.getSemuaPermintaan()) {
            barisPermintaan.add(new Object[]{p.getId(), p.getRumahSakit().getNama(), p.getPrioritas(),
                    UiUtil.teks(p.getWaktuMasuk()), p.getStatus(), p.getCatatanStatus()});
        }
        UiUtil.isiBaris(tabelPermintaan, barisPermintaan);
    }

    private static String ringkasanItem(PermintaanDarah p) {
        StringBuilder sb = new StringBuilder();
        for (ItemPermintaan item : p.getItems()) {
            if (sb.length() > 0) {
                sb.append("; ");
            }
            sb.append(item.getJumlah()).append("x ").append(item.getJenis())
                    .append(" ").append(item.getGolongan()).append(" ").append(item.getRhesus());
        }
        return sb.toString();
    }

    // ---------------- Dialog dan aksi ----------------

    private void dialogDaftarRs() {
        JTextField id = new JTextField(12);
        JTextField nama = new JTextField(18);
        JTextField alamat = new JTextField(22);
        JPanel form = UiUtil.formulir(new Object[][]{
                {"ID rumah sakit", id}, {"Nama", nama}, {"Alamat", alamat}});
        if (!UiUtil.dialogFormulir(this, "Daftar Rumah Sakit", form)) {
            return;
        }
        boolean ok = UiUtil.jalankanAksi(this,
                () -> service.daftarRumahSakit(id.getText(), nama.getText(), alamat.getText()));
        if (ok) {
            setelahPerubahan.run();
            UiUtil.info(this, "Rumah sakit " + id.getText().trim() + " terdaftar dan tersimpan.", "Berhasil");
        }
    }

    private void dialogAjukanPermintaan() {
        BankDarah s = service.getSnapshot();
        if (s.getSemuaRumahSakit().isEmpty()) {
            UiUtil.info(this, "Daftarkan rumah sakit terlebih dahulu.", "Belum ada rumah sakit");
            return;
        }
        JTextField id = new JTextField(12);
        JComboBox<String> rs = new JComboBox<>();
        for (RumahSakit r : s.getSemuaRumahSakit()) {
            rs.addItem(r.getId() + " - " + r.getNama());
        }
        JComboBox<Prioritas> prioritas = UiUtil.comboEnum(Prioritas.class, false);
        JComboBox<JenisKomponen> jenis = UiUtil.comboEnum(JenisKomponen.class, false);
        JComboBox<GolonganDarah> gol = UiUtil.comboEnum(GolonganDarah.class, false);
        JComboBox<Rhesus> rh = UiUtil.comboEnum(Rhesus.class, false);
        JSpinner jumlah = new JSpinner(new SpinnerNumberModel(1, 1, 100, 1));
        JPanel form = UiUtil.formulir(new Object[][]{
                {"ID permintaan", id}, {"Rumah sakit", rs}, {"Prioritas", prioritas},
                {"Jenis komponen", jenis}, {"Golongan darah", gol}, {"Rhesus", rh},
                {"Jumlah kantong", jumlah}});
        if (!UiUtil.dialogFormulir(this, "Ajukan Permintaan Darah", form)) {
            return;
        }
        String idRs = ((String) rs.getSelectedItem()).split(" - ")[0];
        boolean ok = UiUtil.jalankanAksi(this, () -> service.ajukanPermintaan(
                id.getText(), idRs, (Prioritas) prioritas.getSelectedItem(),
                (JenisKomponen) jenis.getSelectedItem(), (GolonganDarah) gol.getSelectedItem(),
                (Rhesus) rh.getSelectedItem(), (Integer) jumlah.getValue()));
        if (ok) {
            setelahPerubahan.run();
            UiUtil.info(this, "Permintaan " + id.getText().trim()
                    + " masuk antrean dan tersimpan.", "Berhasil");
        }
    }

    private void dialogBatalkan() {
        BankDarah s = service.getSnapshot();
        int baris = tabelPermintaan.getSelectedRow();
        if (baris < 0) {
            UiUtil.info(this, "Pilih permintaan pada tabel 'Semua permintaan' terlebih dahulu.",
                    "Pilih permintaan");
            return;
        }
        String id = String.valueOf(tabelPermintaan.getValueAt(baris, 0));
        PermintaanDarah p = s.cariPermintaan(id).orElse(null);
        if (p == null) {
            UiUtil.info(this, "Permintaan tidak ditemukan; muat ulang tab.", "Data berubah");
            return;
        }
        if (p.getStatus() != StatusPermintaan.MENUNGGU) {
            // Tetap tampilkan pesan resmi dari service agar perilakunya satu sumber.
            UiUtil.jalankanAksi(this, () -> service.batalkanPermintaan(id));
            return;
        }
        JTextField alasan = new JTextField("Dibatalkan oleh petugas", 24);
        JPanel form = UiUtil.formulir(new Object[][]{
                {"Permintaan", UiUtil.teksTerkunci(p.getId() + " - " + p.getRumahSakit().getNama())},
                {"Alasan pembatalan", alasan}});
        if (!UiUtil.dialogFormulir(this, "Batalkan Permintaan " + p.getId(), form)) {
            return;
        }
        boolean ok = UiUtil.jalankanAksi(this, () -> service.batalkanPermintaan(id, alasan.getText()));
        if (ok) {
            setelahPerubahan.run();
            UiUtil.info(this, "Permintaan " + id + " dibatalkan; tidak ada kantong yang dikeluarkan.",
                    "Berhasil");
        }
    }

    private void prosesDistribusi() {
        BankDarah s = service.getSnapshot();
        PermintaanDarah kepala = s.lihatBerikutnya().orElse(null);
        if (kepala == null) {
            UiUtil.info(this, "Tidak ada permintaan MENUNGGU di antrean.", "Antrean kosong");
            return;
        }
        String konfirmasi = "Proses distribusi untuk kepala antrean?\n\n"
                + kepala.getId() + " - " + kepala.getRumahSakit().getNama() + "\n"
                + "Prioritas: " + kepala.getPrioritas() + "\n"
                + "Kebutuhan: " + ringkasanItem(kepala) + "\n\n"
                + "Service akan memilih kantong layak yang cocok dengan FEFO.\n"
                + "Jika stok tidak mencukupi, permintaan tetap menunggu dan stok tidak berubah.";
        if (!UiUtil.konfirmasi(this, konfirmasi, "Konfirmasi Distribusi")) {
            return;
        }
        DistribusiDarah[] hasil = new DistribusiDarah[1];
        boolean ok = UiUtil.jalankanAksi(this, () -> hasil[0] = service.prosesDistribusi());
        if (ok) {
            setelahPerubahan.run();
            StringBuilder sb = new StringBuilder();
            sb.append("Distribusi ").append(hasil[0].getId()).append(" berhasil.\n")
                    .append("Permintaan: ").append(hasil[0].getPermintaan().getId()).append("\n")
                    .append("Waktu: ").append(UiUtil.teks(hasil[0].getWaktu())).append("\n")
                    .append("Kantong dikeluarkan (FEFO):\n");
            for (KomponenDarah k : hasil[0].getKantong()) {
                sb.append("  - ").append(k.getKode()).append(" (").append(k.getJenis())
                        .append(" ").append(k.getGolongan()).append(" ").append(k.getRhesus())
                        .append(", kedaluwarsa ").append(UiUtil.teks(k.hitungMasaKedaluwarsa()))
                        .append(")\n");
            }
            UiUtil.info(this, sb.toString(), "Distribusi Berhasil");
        }
    }
}
