package ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

/** Utilitas tampilan bersama: tabel, formulir dialog, format tanggal, dan pesan kesalahan. */
public final class UiUtil {
    public static final DateTimeFormatter FORMAT_TANGGAL = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter FORMAT_WAKTU = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    public static final String PETUNJUK_TANGGAL = "format: yyyy-MM-dd";
    public static final String PETUNJUK_WAKTU = "format: yyyy-MM-dd HH:mm";

    private UiUtil() { }

    /** Aksi layanan yang boleh melempar exception bisnis/I/O; GUI menampilkan pesannya. */
    @FunctionalInterface
    public interface AksiService {
        void jalan() throws Exception;
    }

    /**
     * Menjalankan aksi service dengan penanganan exception terpusat.
     * Pesan exception bisnis ditampilkan apa adanya (sudah informatif dari model/service).
     * Mengembalikan true jika aksi berhasil.
     */
    public static boolean jalankanAksi(Component induk, AksiService aksi) {
        try {
            aksi.jalan();
            return true;
        } catch (Exception e) {
            String pesan = e.getMessage() == null ? e.toString() : e.getMessage();
            JOptionPane.showMessageDialog(induk, pesan, "Operasi ditolak", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    public static void info(Component induk, String pesan, String judul) {
        JOptionPane.showMessageDialog(induk, pesan, judul, JOptionPane.INFORMATION_MESSAGE);
    }

    public static boolean konfirmasi(Component induk, String pesan, String judul) {
        return JOptionPane.showConfirmDialog(induk, pesan, judul,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /** Tabel baca-saja dengan model kolom tetap; pengurutan baris tidak mengubah data service. */
    public static JTable tabelBacaSaja(String[] kolom) {
        DefaultTableModel model = new DefaultTableModel(kolom, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int baris, int kolomIdx) {
                return false;
            }
        };
        JTable tabel = new JTable(model);
        tabel.setAutoCreateRowSorter(true);
        tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabel.setFillsViewportHeight(true);
        tabel.setRowHeight(24);
        tabel.getTableHeader().setReorderingAllowed(false);
        return tabel;
    }

    public static DefaultTableModel model(JTable tabel) {
        return (DefaultTableModel) tabel.getModel();
    }

    public static void isiBaris(JTable tabel, List<Object[]> baris) {
        DefaultTableModel model = model(tabel);
        model.setRowCount(0);
        for (Object[] b : baris) {
            model.addRow(b);
        }
    }

    public static JScrollPane gulung(JComponent isi) {
        return new JScrollPane(isi);
    }

    /** Panel formulir dua kolom (label, komponen) untuk dialog masukan. */
    public static JPanel formulir(Object[][] pasanganLabelKomponen) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;
        int baris = 0;
        for (Object[] pasangan : pasanganLabelKomponen) {
            gbc.gridx = 0;
            gbc.gridy = baris;
            gbc.fill = GridBagConstraints.NONE;
            gbc.weightx = 0;
            panel.add(new JLabel((String) pasangan[0]), gbc);
            gbc.gridx = 1;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 1;
            panel.add((Component) pasangan[1], gbc);
            baris++;
        }
        return panel;
    }

    /** Menampilkan dialog OK/Batal berisi formulir; true jika pengguna menekan OK. */
    public static boolean dialogFormulir(Component induk, String judul, JPanel formulir) {
        return JOptionPane.showConfirmDialog(induk, formulir, judul,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    public static LocalDate parseTanggal(String teks, String namaField) {
        try {
            return LocalDate.parse(teks.trim(), FORMAT_TANGGAL);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(namaField + " tidak valid: '" + teks
                    + "' (" + PETUNJUK_TANGGAL + ").");
        }
    }

    public static LocalDateTime parseWaktu(String teks, String namaField) {
        try {
            return LocalDateTime.parse(teks.trim(), FORMAT_WAKTU);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(namaField + " tidak valid: '" + teks
                    + "' (" + PETUNJUK_WAKTU + ").");
        }
    }

    public static double parseAngka(String teks, String namaField) {
        try {
            return Double.parseDouble(teks.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(namaField + " harus angka: '" + teks + "'.");
        }
    }

    public static int parseBilanganBulat(String teks, String namaField) {
        try {
            return Integer.parseInt(teks.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(namaField + " harus bilangan bulat: '" + teks + "'.");
        }
    }

    /** Combo berisi seluruh nilai enum; nilai null ditampilkan sebagai "Semua" untuk filter. */
    public static <E extends Enum<E>> JComboBox<E> comboEnum(Class<E> tipe, boolean denganSemua) {
        JComboBox<E> combo = new JComboBox<>(tipe.getEnumConstants());
        if (denganSemua) {
            combo.insertItemAt(null, 0);
            combo.setSelectedIndex(0);
            combo.setRenderer(new javax.swing.DefaultListCellRenderer() {
                private static final long serialVersionUID = 1L;

                @Override
                public Component getListCellRendererComponent(javax.swing.JList<?> list, Object nilai,
                        int index, boolean terpilih, boolean fokus) {
                    Object tampilan = nilai == null ? "Semua" : nilai;
                    return super.getListCellRendererComponent(list, tampilan, index, terpilih, fokus);
                }
            });
        }
        return combo;
    }

    /** Kolom teks baca-saja untuk menampilkan nilai yang tidak boleh diubah petugas. */
    public static javax.swing.JTextField teksTerkunci(String isi) {
        javax.swing.JTextField field = new javax.swing.JTextField(isi);
        field.setEditable(false);
        return field;
    }

    public static String teks(LocalDate tanggal) {
        return tanggal == null ? "-" : FORMAT_TANGGAL.format(tanggal);
    }

    public static String teks(LocalDateTime waktu) {
        return waktu == null ? "-" : FORMAT_WAKTU.format(waktu);
    }

    /** Panel berjudul dengan tata letak BorderLayout untuk menyusun bagian tab. */
    public static JPanel panelBerjudul(String judul) {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createTitledBorder(judul));
        return panel;
    }
}
