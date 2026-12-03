package ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.JSplitPane;
import model.BankDarah;
import model.GolonganDarah;
import model.JadwalDonor;
import model.JenisKomponen;
import model.KomponenDarah;
import model.Pendonor;
import model.PlasmaDarah;
import model.Rhesus;
import model.Trombosit;
import model.WholeBlood;
import service.BankDarahService;

/**
 * Tab Pendonor & Jadwal: pendaftaran/perubahan pendonor, pembuatan jadwal,
 * dan penerimaan donasi (skrining ulang dijalankan oleh service/aggregate,
 * bukan oleh GUI). Identitas darah kantong diambil dari pendonor jadwal
 * sehingga tidak dapat diketik berbeda oleh petugas.
 */
public class PanelPendonor extends JPanel implements MainFrame.TabBank {
    private static final long serialVersionUID = 1L;

    private final transient BankDarahService service;
    private final transient Runnable setelahPerubahan;

    private final JTable tabelPendonor = UiUtil.tabelBacaSaja(
            new String[]{"ID", "Nama", "Tanggal Lahir", "Usia", "Berat (kg)", "Gol/Rh", "Donasi Terakhir"});
    private final JTable tabelJadwal = UiUtil.tabelBacaSaja(
            new String[]{"ID Jadwal", "ID Pendonor", "Waktu", "Lokasi", "Selesai"});

    public PanelPendonor(BankDarahService service, Runnable setelahPerubahan) {
        this.service = service;
        this.setelahPerubahan = setelahPerubahan;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel aksiPendonor = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton daftar = new JButton("Daftar Pendonor");
        daftar.addActionListener(e -> dialogDaftarPendonor());
        JButton ubah = new JButton("Ubah Pendonor Terpilih");
        ubah.addActionListener(e -> dialogUbahPendonor());
        aksiPendonor.add(daftar);
        aksiPendonor.add(ubah);
        JPanel bagianPendonor = UiUtil.panelBerjudul("Pendonor terdaftar");
        bagianPendonor.add(UiUtil.gulung(tabelPendonor), BorderLayout.CENTER);
        bagianPendonor.add(aksiPendonor, BorderLayout.SOUTH);

        JPanel aksiJadwal = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton buatJadwal = new JButton("Buat Jadwal");
        buatJadwal.addActionListener(e -> dialogBuatJadwal());
        JButton terima = new JButton("Terima Donasi dari Jadwal Terpilih");
        terima.addActionListener(e -> dialogTerimaDonasi());
        aksiJadwal.add(buatJadwal);
        aksiJadwal.add(terima);
        JPanel bagianJadwal = UiUtil.panelBerjudul("Jadwal donor");
        bagianJadwal.add(UiUtil.gulung(tabelJadwal), BorderLayout.CENTER);
        bagianJadwal.add(aksiJadwal, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, bagianPendonor, bagianJadwal);
        split.setResizeWeight(0.55);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void muatUlang() {
        BankDarah s = service.getSnapshot();
        LocalDate hari = LocalDate.now();
        List<Object[]> barisPendonor = new ArrayList<>();
        for (Pendonor p : s.getSemuaPendonor()) {
            barisPendonor.add(new Object[]{p.getId(), p.getNama(), UiUtil.teks(p.getTanggalLahir()),
                    p.hitungUsia(hari), p.getBerat(), p.getGolongan() + " " + p.getRhesus(),
                    UiUtil.teks(p.getDonasiTerakhir())});
        }
        UiUtil.isiBaris(tabelPendonor, barisPendonor);
        List<Object[]> barisJadwal = new ArrayList<>();
        for (JadwalDonor j : s.getSemuaJadwal()) {
            barisJadwal.add(new Object[]{j.getId(), j.getIdDonor(), UiUtil.teks(j.getWaktu()),
                    j.getLokasi(), j.isSelesai() ? "Ya" : "Belum"});
        }
        UiUtil.isiBaris(tabelJadwal, barisJadwal);
    }

    // ---------------- Dialog ----------------

    private void dialogDaftarPendonor() {
        JTextField id = new JTextField(14);
        JTextField nama = new JTextField(18);
        JTextField lahir = new JTextField(12);
        JTextField berat = new JTextField(8);
        JComboBox<GolonganDarah> gol = UiUtil.comboEnum(GolonganDarah.class, false);
        JComboBox<Rhesus> rh = UiUtil.comboEnum(Rhesus.class, false);
        JPanel form = UiUtil.formulir(new Object[][]{
                {"ID pendonor", id}, {"Nama", nama},
                {"Tanggal lahir (" + UiUtil.PETUNJUK_TANGGAL + ")", lahir},
                {"Berat (kg)", berat}, {"Golongan darah", gol}, {"Rhesus", rh}});
        if (!UiUtil.dialogFormulir(this, "Daftar Pendonor Baru", form)) {
            return;
        }
        boolean ok = UiUtil.jalankanAksi(this, () -> {
            Pendonor p = new Pendonor(id.getText(), nama.getText(),
                    UiUtil.parseTanggal(lahir.getText(), "Tanggal lahir"),
                    UiUtil.parseAngka(berat.getText(), "Berat"),
                    (GolonganDarah) gol.getSelectedItem(), (Rhesus) rh.getSelectedItem());
            service.daftarPendonor(p);
        });
        if (ok) {
            setelahPerubahan.run();
            UiUtil.info(this, "Pendonor " + id.getText().trim() + " terdaftar dan tersimpan.", "Berhasil");
        }
    }

    private void dialogUbahPendonor() {
        Pendonor terpilih = pendonorTerpilih();
        if (terpilih == null) {
            return;
        }
        JTextField nama = new JTextField(terpilih.getNama(), 18);
        JTextField berat = new JTextField(String.valueOf(terpilih.getBerat()), 8);
        JPanel form = UiUtil.formulir(new Object[][]{
                {"ID (tidak dapat diubah)", UiUtil.teksTerkunci(terpilih.getId())},
                {"Nama", nama}, {"Berat (kg)", berat}});
        if (!UiUtil.dialogFormulir(this, "Ubah Pendonor " + terpilih.getId(), form)) {
            return;
        }
        boolean ok = UiUtil.jalankanAksi(this, () -> service.ubahPendonor(terpilih.getId(),
                nama.getText(), UiUtil.parseAngka(berat.getText(), "Berat")));
        if (ok) {
            setelahPerubahan.run();
            UiUtil.info(this, "Data pendonor " + terpilih.getId() + " diperbarui dan tersimpan.", "Berhasil");
        }
    }

    private void dialogBuatJadwal() {
        BankDarah s = service.getSnapshot();
        if (s.getSemuaPendonor().isEmpty()) {
            UiUtil.info(this, "Daftarkan pendonor terlebih dahulu.", "Belum ada pendonor");
            return;
        }
        JTextField id = new JTextField(14);
        JComboBox<String> donor = new JComboBox<>();
        for (Pendonor p : s.getSemuaPendonor()) {
            donor.addItem(p.getId() + " - " + p.getNama());
        }
        JTextField waktu = new JTextField(UiUtil.teks(LocalDate.now().plusDays(1).atTime(9, 0)), 16);
        JTextField lokasi = new JTextField("UDD Kota", 18);
        JPanel form = UiUtil.formulir(new Object[][]{
                {"ID jadwal", id}, {"Pendonor", donor},
                {"Waktu (" + UiUtil.PETUNJUK_WAKTU + ")", waktu}, {"Lokasi", lokasi}});
        if (!UiUtil.dialogFormulir(this, "Buat Jadwal Donor", form)) {
            return;
        }
        String idDonor = ((String) donor.getSelectedItem()).split(" - ")[0];
        boolean ok = UiUtil.jalankanAksi(this, () -> service.buatJadwal(id.getText(), idDonor,
                UiUtil.parseWaktu(waktu.getText(), "Waktu jadwal"), lokasi.getText()));
        if (ok) {
            setelahPerubahan.run();
            UiUtil.info(this, "Jadwal " + id.getText().trim() + " dibuat dan tersimpan.", "Berhasil");
        }
    }

    private void dialogTerimaDonasi() {
        BankDarah s = service.getSnapshot();
        int baris = tabelJadwal.getSelectedRow();
        if (baris < 0) {
            UiUtil.info(this, "Pilih satu jadwal pada tabel jadwal terlebih dahulu.", "Pilih jadwal");
            return;
        }
        String idJadwal = String.valueOf(tabelJadwal.getValueAt(baris, 0));
        JadwalDonor jadwal = s.cariJadwal(idJadwal).orElse(null);
        if (jadwal == null) {
            UiUtil.info(this, "Jadwal tidak ditemukan; muat ulang tab.", "Jadwal hilang");
            return;
        }
        Pendonor donor = s.cariPendonor(jadwal.getIdDonor()).orElse(null);
        if (donor == null) {
            UiUtil.info(this, "Pendonor jadwal tidak ditemukan.", "Data tidak konsisten");
            return;
        }
        JTextField kode = new JTextField(14);
        JComboBox<JenisKomponen> jenis = UiUtil.comboEnum(JenisKomponen.class, false);
        JTextField ambil = new JTextField(UiUtil.teks(LocalDate.now()), 12);
        JTextField suhu = new JTextField("4.0", 8);
        JCheckBox agitasi = new JCheckBox("Agitasi aktif (wajib untuk trombosit)", true);
        JTextField identitas = new JTextField(donor.getId() + " | " + donor.getGolongan() + " "
                + donor.getRhesus() + " | " + donor.getNama());
        identitas.setEditable(false);
        jenis.addActionListener(e -> {
            JenisKomponen terpilih = (JenisKomponen) jenis.getSelectedItem();
            if (terpilih == JenisKomponen.TROMBOSIT) {
                suhu.setText("22.0");
            } else if (terpilih == JenisKomponen.PLASMA) {
                suhu.setText("-25.0");
            } else {
                suhu.setText("4.0");
            }
            agitasi.setEnabled(terpilih == JenisKomponen.TROMBOSIT);
        });
        JPanel form = UiUtil.formulir(new Object[][]{
                {"Jadwal", UiUtil.teksTerkunci(jadwal.getId())},
                {"Pendonor / identitas darah", identitas},
                {"Kode kantong", kode}, {"Jenis komponen", jenis},
                {"Tanggal ambil (" + UiUtil.PETUNJUK_TANGGAL + ")", ambil},
                {"Suhu simpan (°C)", suhu}, {"", agitasi}});
        if (!UiUtil.dialogFormulir(this, "Terima Donasi - Jadwal " + jadwal.getId(), form)) {
            return;
        }
        boolean ok = UiUtil.jalankanAksi(this, () -> {
            LocalDate tanggalAmbil = UiUtil.parseTanggal(ambil.getText(), "Tanggal ambil");
            double suhuNilai = UiUtil.parseAngka(suhu.getText(), "Suhu");
            JenisKomponen jenisTerpilih = (JenisKomponen) jenis.getSelectedItem();
            KomponenDarah kantong = switch (jenisTerpilih) {
                case WHOLE_BLOOD -> new WholeBlood(kode.getText(), donor.getId(),
                        donor.getGolongan(), donor.getRhesus(), tanggalAmbil, suhuNilai);
                case TROMBOSIT -> new Trombosit(kode.getText(), donor.getId(),
                        donor.getGolongan(), donor.getRhesus(), tanggalAmbil, suhuNilai, agitasi.isSelected());
                case PLASMA -> new PlasmaDarah(kode.getText(), donor.getId(),
                        donor.getGolongan(), donor.getRhesus(), tanggalAmbil, suhuNilai);
            };
            // Skrining usia/berat/jeda dan kecocokan identitas dijalankan aggregate/service.
            service.terimaDonasi(jadwal.getId(), kantong);
        });
        if (ok) {
            setelahPerubahan.run();
            UiUtil.info(this, "Donasi diterima: kantong " + kode.getText().trim()
                    + " masuk stok dan jadwal ditandai selesai.", "Berhasil");
        }
    }

    private Pendonor pendonorTerpilih() {
        int baris = tabelPendonor.getSelectedRow();
        if (baris < 0) {
            UiUtil.info(this, "Pilih satu pendonor pada tabel terlebih dahulu.", "Pilih pendonor");
            return null;
        }
        String id = String.valueOf(tabelPendonor.getValueAt(baris, 0));
        return service.getSnapshot().cariPendonor(id).orElse(null);
    }
}
