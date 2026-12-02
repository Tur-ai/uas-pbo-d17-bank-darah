package storage;

import exception.PenyimpananException;
import model.PermintaanDarah;
import model.PrioritasPermintaan;
import model.RumahSakit;
import model.StatusPermintaan;
import service.PermintaanService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Menyimpan dan memuat rumah sakit serta permintaan dalam format CSV.
 * Penulisan atomik: tulis ke file .tmp lalu dipindah, sehingga file lama tidak rusak
 * jika proses terhenti di tengah penulisan.
 * Karakter khusus di-escape: \ menjadi \\, koma menjadi \, dan baris baru menjadi \n.
 */
public class PermintaanStorage {

    private static final String FILE_RS = "rumah_sakit.csv";
    private static final String FILE_PERMINTAAN = "permintaan.csv";

    private final Path folder;

    public PermintaanStorage(Path folder) {
        this.folder = folder;
    }

    public PermintaanStorage(String folder) {
        this(Paths.get(folder));
    }

    public boolean adaData() {
        return Files.exists(folder.resolve(FILE_RS)) || Files.exists(folder.resolve(FILE_PERMINTAAN));
    }

    // ---------------- Simpan ----------------

    public void simpan(PermintaanService service) {
        List<RumahSakit> daftarRs = service.getSemuaRumahSakit();
        daftarRs.sort(Comparator.comparing(RumahSakit::getId));
        List<PermintaanDarah> daftarP = service.getSemuaPermintaan();
        daftarP.sort(Comparator.comparing(PermintaanDarah::getId));

        List<String> barisRs = new ArrayList<>();
        for (RumahSakit rs : daftarRs) {
            barisRs.add(escape(rs.getId()) + "," + escape(rs.getNama()) + "," + escape(rs.getAlamat()));
        }

        List<String> barisP = new ArrayList<>();
        for (PermintaanDarah p : daftarP) {
            barisP.add(String.join(",",
                    escape(p.getId()),
                    escape(p.getRumahSakit().getId()),
                    escape(p.getJenisKomponen()),
                    escape(p.getGolongan()),
                    String.valueOf(p.getJumlah()),
                    p.getPrioritas().name(),
                    p.getWaktuMasuk().toString(),
                    p.getStatus().name(),
                    escape(p.getCatatanStatus())));
        }

        try {
            Files.createDirectories(folder);
            tulisAtomik(folder.resolve(FILE_RS), barisRs);
            tulisAtomik(folder.resolve(FILE_PERMINTAAN), barisP);
        } catch (IOException e) {
            throw new PenyimpananException("Gagal menyimpan data: " + e.getMessage(), e);
        }
    }

    private void tulisAtomik(Path target, List<String> baris) throws IOException {
        Path tmp = folder.resolve(target.getFileName().toString() + ".tmp");
        Files.write(tmp, baris, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // ---------------- Muat ----------------

    /**
     * Data baru diterapkan ke service hanya jika seluruh file berhasil dibaca.
     * File rusak melempar PenyimpananException dan service tidak berubah.
     */
    public void muat(PermintaanService service) {
        if (!adaData()) {
            return;
        }
        List<RumahSakit> daftarRs = bacaRumahSakit();
        Map<String, RumahSakit> petaRs = new HashMap<>();
        for (RumahSakit rs : daftarRs) {
            petaRs.put(rs.getId(), rs);
        }
        List<PermintaanDarah> daftarP = bacaPermintaan(petaRs);
        service.muatUlang(daftarRs, daftarP);
    }

    private List<RumahSakit> bacaRumahSakit() {
        List<String> baris = bacaBaris(FILE_RS);
        List<RumahSakit> hasil = new ArrayList<>();
        Set<String> idTerpakai = new HashSet<>();
        for (int i = 0; i < baris.size(); i++) {
            String b = baris.get(i);
            if (b.trim().isEmpty()) {
                continue;
            }
            try {
                List<String> k = pecah(b);
                if (k.size() != 3) {
                    throw new IllegalArgumentException("jumlah kolom " + k.size() + ", seharusnya 3");
                }
                if (!idTerpakai.add(k.get(0))) {
                    throw new IllegalArgumentException("ID dobel: " + k.get(0));
                }
                hasil.add(new RumahSakit(k.get(0), k.get(1), k.get(2)));
            } catch (Exception e) {
                throw new PenyimpananException(
                        "File " + FILE_RS + " baris " + (i + 1) + " rusak: " + e.getMessage(), e);
            }
        }
        return hasil;
    }

    private List<PermintaanDarah> bacaPermintaan(Map<String, RumahSakit> petaRs) {
        List<String> baris = bacaBaris(FILE_PERMINTAAN);
        List<PermintaanDarah> hasil = new ArrayList<>();
        Set<String> idTerpakai = new HashSet<>();
        for (int i = 0; i < baris.size(); i++) {
            String b = baris.get(i);
            if (b.trim().isEmpty()) {
                continue;
            }
            try {
                List<String> k = pecah(b);
                if (k.size() != 9) {
                    throw new IllegalArgumentException("jumlah kolom " + k.size() + ", seharusnya 9");
                }
                if (!idTerpakai.add(k.get(0))) {
                    throw new IllegalArgumentException("ID dobel: " + k.get(0));
                }
                RumahSakit rs = petaRs.get(k.get(1));
                if (rs == null) {
                    throw new IllegalArgumentException("rumah sakit tidak dikenal: " + k.get(1));
                }
                PermintaanDarah p = new PermintaanDarah(
                        k.get(0), rs, k.get(2), k.get(3),
                        Integer.parseInt(k.get(4)),
                        PrioritasPermintaan.valueOf(k.get(5)),
                        LocalDateTime.parse(k.get(6)));
                p.pulihkanStatus(StatusPermintaan.valueOf(k.get(7)), k.get(8));
                hasil.add(p);
            } catch (Exception e) {
                throw new PenyimpananException(
                        "File " + FILE_PERMINTAAN + " baris " + (i + 1) + " rusak: " + e.getMessage(), e);
            }
        }
        return hasil;
    }

    private List<String> bacaBaris(String namaFile) {
        Path f = folder.resolve(namaFile);
        if (!Files.exists(f)) {
            return new ArrayList<>();
        }
        try {
            return Files.readAllLines(f, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new PenyimpananException("Gagal membaca " + namaFile + ": " + e.getMessage(), e);
        }
    }

    // ---------------- Escape ----------------

    static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\': sb.append("\\\\"); break;
                case ',':  sb.append("\\,");  break;
                case '\n': sb.append("\\n");  break;
                case '\r': sb.append("\\r");  break;
                default:   sb.append(c);
            }
        }
        return sb.toString();
    }

    /** Memecah satu baris CSV berdasarkan koma yang tidak di-escape, sekaligus membuka escape-nya. */
    static List<String> pecah(String baris) {
        List<String> hasil = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < baris.length(); i++) {
            char c = baris.charAt(i);
            if (c == '\\') {
                if (i + 1 >= baris.length()) {
                    throw new IllegalArgumentException("tanda \\ menggantung di akhir baris");
                }
                char n = baris.charAt(++i);
                switch (n) {
                    case 'n':  sb.append('\n'); break;
                    case 'r':  sb.append('\r'); break;
                    case '\\': sb.append('\\'); break;
                    case ',':  sb.append(',');  break;
                    default:
                        throw new IllegalArgumentException("escape tidak dikenal: \\" + n);
                }
            } else if (c == ',') {
                hasil.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        hasil.add(sb.toString());
        return hasil;
    }
}