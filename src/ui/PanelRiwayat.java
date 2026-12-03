package ui;

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JSplitPane;
import model.BankDarah;
import model.DistribusiDarah;
import model.KomponenDarah;
import service.BankDarahService;

/**
 * Tab Riwayat: daftar distribusi yang sudah selesai (master) dan kantong yang
 * dikeluarkan pada distribusi terpilih (detail). Data dibaca dari snapshot
 * service; riwayat bersifat catatan permanen dan tidak dapat diubah dari GUI.
 */
public class PanelRiwayat extends JPanel implements MainFrame.TabBank {
    private static final long serialVersionUID = 1L;

    private final transient BankDarahService service;
    private final JTable tabelDistribusi = UiUtil.tabelBacaSaja(new String[]{
            "ID Distribusi", "Waktu", "ID Permintaan", "Rumah Sakit", "Prioritas", "Jumlah Kantong"});
    private final JTable tabelKantong = UiUtil.tabelBacaSaja(new String[]{
            "Kode", "Jenis", "Gol/Rh", "Donor", "Tanggal Ambil", "Kedaluwarsa"});
    private final JLabel detailJudul = new JLabel("Pilih distribusi untuk melihat kantongnya.");
    private transient List<DistribusiDarah> riwayatTerakhir = List.of();

    public PanelRiwayat(BankDarahService service) {
        this.service = service;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel bagianDistribusi = UiUtil.panelBerjudul("Riwayat distribusi");
        bagianDistribusi.add(UiUtil.gulung(tabelDistribusi), BorderLayout.CENTER);
        JLabel keterangan = new JLabel("Setiap distribusi memenuhi satu permintaan secara utuh (tidak ada pemenuhan parsial).");
        keterangan.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        bagianDistribusi.add(keterangan, BorderLayout.SOUTH);

        JPanel bagianDetail = UiUtil.panelBerjudul("Kantong pada distribusi terpilih");
        detailJudul.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        bagianDetail.add(detailJudul, BorderLayout.NORTH);
        bagianDetail.add(UiUtil.gulung(tabelKantong), BorderLayout.CENTER);

        tabelDistribusi.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                tampilkanDetail();
            }
        });

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, bagianDistribusi, bagianDetail);
        split.setResizeWeight(0.5);
        add(split, BorderLayout.CENTER);
    }

    @Override
    public void muatUlang() {
        BankDarah s = service.getSnapshot();
        riwayatTerakhir = s.getRiwayatDistribusi();
        List<Object[]> baris = new ArrayList<>();
        for (DistribusiDarah d : riwayatTerakhir) {
            baris.add(new Object[]{d.getId(), UiUtil.teks(d.getWaktu()), d.getPermintaan().getId(),
                    d.getPermintaan().getRumahSakit().getNama(), d.getPermintaan().getPrioritas(),
                    d.getJumlahKantong()});
        }
        UiUtil.isiBaris(tabelDistribusi, baris);
        tampilkanDetail();
    }

    private void tampilkanDetail() {
        int baris = tabelDistribusi.getSelectedRow();
        if (baris < 0) {
            detailJudul.setText("Pilih distribusi untuk melihat kantongnya.");
            UiUtil.isiBaris(tabelKantong, List.of());
            return;
        }
        String id = String.valueOf(tabelDistribusi.getValueAt(baris, 0));
        DistribusiDarah terpilih = null;
        for (DistribusiDarah d : riwayatTerakhir) {
            if (d.getId().equals(id)) {
                terpilih = d;
                break;
            }
        }
        if (terpilih == null) {
            UiUtil.isiBaris(tabelKantong, List.of());
            return;
        }
        detailJudul.setText("Distribusi " + terpilih.getId() + " untuk permintaan "
                + terpilih.getPermintaan().getId() + " (" + terpilih.getPermintaan().getRumahSakit().getNama()
                + "), " + UiUtil.teks(terpilih.getWaktu()) + ":");
        List<Object[]> barisKantong = new ArrayList<>();
        for (KomponenDarah k : terpilih.getKantong()) {
            barisKantong.add(new Object[]{k.getKode(), k.getJenis(),
                    k.getGolongan() + " " + k.getRhesus(), k.getIdDonor(),
                    UiUtil.teks(k.getTanggalAmbil()), UiUtil.teks(k.hitungMasaKedaluwarsa())});
        }
        UiUtil.isiBaris(tabelKantong, barisKantong);
    }
}
