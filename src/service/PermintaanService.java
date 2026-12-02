package service;

import exception.DataTidakValidException;
import exception.PermintaanTidakDapatDibatalkanException;
import model.PermintaanDarah;
import model.PrioritasPermintaan;
import model.RumahSakit;
import model.StatusPermintaan;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Mengelola rumah sakit dan permintaan darah.
 * Antrean (PriorityQueue) hanya berisi permintaan berstatus MENUNGGU.
 * Service ini tidak mencetak apa pun; hasil lewat return value atau exception.
 */
public class PermintaanService {

    private final Map<String, RumahSakit> daftarRs = new LinkedHashMap<>();
    private final Map<String, PermintaanDarah> semua = new LinkedHashMap<>();
    private final PriorityQueue<PermintaanDarah> antrean = new PriorityQueue<>();
    private int counter = 0;
    private Runnable penyimpan = () -> { };

    /** Dipasang dari luar (misalnya storage) agar data tersimpan otomatis setelah perubahan berhasil. */
    public void setPenyimpan(Runnable penyimpan) {
        this.penyimpan = (penyimpan == null) ? () -> { } : penyimpan;
    }

    /** Dipanggil service lain (misalnya DistribusiService) setelah mengubah data. */
    public void simpanOtomatis() {
        penyimpan.run();
    }

    // ---------------- Rumah sakit ----------------

    public RumahSakit daftarRumahSakit(String id, String nama, String alamat)
            throws DataTidakValidException {
        if (kosong(id) || kosong(nama)) {
            throw new DataTidakValidException("ID dan nama rumah sakit wajib diisi.");
        }
        String idBersih = id.trim();
        if (daftarRs.containsKey(idBersih)) {
            throw new DataTidakValidException("ID rumah sakit sudah terdaftar: " + idBersih);
        }
        RumahSakit rs = new RumahSakit(idBersih, nama.trim(), alamat == null ? "" : alamat.trim());
        daftarRs.put(idBersih, rs);
        penyimpan.run();
        return rs;
    }

    public Optional<RumahSakit> cariRumahSakit(String id) {
        return Optional.ofNullable(daftarRs.get(id));
    }

    public List<RumahSakit> getSemuaRumahSakit() {
        return new ArrayList<>(daftarRs.values());
    }

    // ---------------- Permintaan ----------------

    public PermintaanDarah ajukan(String idRs, String jenisKomponen, String golongan,
                                  int jumlah, PrioritasPermintaan prioritas)
            throws DataTidakValidException {
        return ajukan(idRs, jenisKomponen, golongan, jumlah, prioritas, LocalDateTime.now());
    }

    public PermintaanDarah ajukan(String idRs, String jenisKomponen, String golongan,
                                  int jumlah, PrioritasPermintaan prioritas, LocalDateTime waktu)
            throws DataTidakValidException {
        RumahSakit rs = daftarRs.get(idRs);
        if (rs == null) {
            throw new DataTidakValidException("Rumah sakit belum terdaftar: " + idRs);
        }
        if (kosong(jenisKomponen) || kosong(golongan)) {
            throw new DataTidakValidException("Jenis komponen dan golongan darah wajib diisi.");
        }
        if (jumlah <= 0) {
            throw new DataTidakValidException("Jumlah kantong harus lebih dari 0.");
        }
        if (prioritas == null || waktu == null) {
            throw new DataTidakValidException("Prioritas dan waktu wajib diisi.");
        }

        // Counter baru naik setelah objek berhasil dibuat.
        String id = String.format("REQ-%04d", counter + 1);
        PermintaanDarah p = new PermintaanDarah(id, rs, jenisKomponen.trim(), golongan.trim(),
                jumlah, prioritas, waktu);
        semua.put(id, p);
        antrean.add(p);
        counter++;
        penyimpan.run();
        return p;
    }

    public PermintaanDarah batalkan(String id, String alasan)
            throws DataTidakValidException, PermintaanTidakDapatDibatalkanException {
        PermintaanDarah p = semua.get(id);
        if (p == null) {
            throw new DataTidakValidException("Permintaan tidak ditemukan: " + id);
        }
        p.batalkan(alasan);          // melempar exception jika status bukan MENUNGGU
        antrean.remove(p);
        penyimpan.run();
        return p;
    }

    public Optional<PermintaanDarah> lihatBerikutnya() {
        return Optional.ofNullable(antrean.peek());
    }

    /** Iterasi PriorityQueue tidak berurutan, jadi disalin lalu diurutkan. */
    public List<PermintaanDarah> daftarAntreanTerurut() {
        List<PermintaanDarah> salinan = new ArrayList<>(antrean);
        Collections.sort(salinan);
        return salinan;
    }

    public Optional<PermintaanDarah> cari(String id) {
        return Optional.ofNullable(semua.get(id));
    }

    public List<PermintaanDarah> getSemuaPermintaan() {
        return new ArrayList<>(semua.values());
    }

    /** Dipakai DistribusiService setelah permintaan terpenuhi. */
    public void keluarkanDariAntrean(PermintaanDarah p) {
        antrean.remove(p);
    }

    // ---------------- Pemulihan dari file ----------------

    /**
     * Mengganti seluruh data dengan hasil baca dari file.
     * Antrean hanya diisi permintaan MENUNGGU; counter dipulihkan dari ID terbesar.
     * Tidak memicu autosave.
     */
    public void muatUlang(List<RumahSakit> daftarRumahSakit, List<PermintaanDarah> daftarPermintaan) {
        daftarRs.clear();
        semua.clear();
        antrean.clear();

        for (RumahSakit rs : daftarRumahSakit) {
            daftarRs.put(rs.getId(), rs);
        }
        int maks = 0;
        for (PermintaanDarah p : daftarPermintaan) {
            semua.put(p.getId(), p);
            if (p.getStatus() == StatusPermintaan.MENUNGGU) {
                antrean.add(p);
            }
            maks = Math.max(maks, angkaDariId(p.getId()));
        }
        counter = maks;
    }

    private static int angkaDariId(String id) {
        if (id != null && id.startsWith("REQ-")) {
            try {
                return Integer.parseInt(id.substring(4));
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    private static boolean kosong(String s) {
        return s == null || s.trim().isEmpty();
    }
}