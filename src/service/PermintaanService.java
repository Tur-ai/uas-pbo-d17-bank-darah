package service;

import exception.DataTidakValidException;
import model.PermintaanDarah;
import model.PrioritasPermintaan;
import model.RumahSakit;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

public class PermintaanService {
    private final PriorityQueue<PermintaanDarah> antrean = new PriorityQueue<>();
    private final Map<String, PermintaanDarah> semua = new LinkedHashMap<>();
    private final Map<String, RumahSakit> rumahSakit = new LinkedHashMap<>();
    private int counter = 0;

    public RumahSakit daftarRumahSakit(String id, String nama, String alamat) {
        RumahSakit rs = new RumahSakit(id, nama, alamat);
        if (rumahSakit.containsKey(rs.getId())) {
            throw new DataTidakValidException("Rumah sakit " + rs.getId() + " sudah terdaftar");
        }
        rumahSakit.put(rs.getId(), rs);
        return rs;
    }

    public PermintaanDarah ajukan(String idRumahSakit, String jenisKomponen, String golongan,
                                  int jumlah, PrioritasPermintaan prioritas) {
        return ajukan(idRumahSakit, jenisKomponen, golongan, jumlah, prioritas, LocalDateTime.now());
    }

    // Versi dengan waktu eksplisit, berguna untuk tes dan seed
    public PermintaanDarah ajukan(String idRumahSakit, String jenisKomponen, String golongan,
                                  int jumlah, PrioritasPermintaan prioritas, LocalDateTime waktu) {
        RumahSakit rs = cariRumahSakit(idRumahSakit);
        String id = String.format("REQ-%04d", counter + 1);
        PermintaanDarah p = new PermintaanDarah(id, rs, jenisKomponen, golongan, jumlah, prioritas, waktu);
        counter++;                       // naik hanya kalau pembuatan berhasil
        antrean.add(p);
        semua.put(id, p);
        return p;
    }

    public void batalkan(String idPermintaan, String alasan) {
        PermintaanDarah p = cari(idPermintaan);
        p.batalkan(alasan);              // melempar exception kalau bukan MENUNGGU
        antrean.remove(p);               // tetap ada di 'semua' sebagai catatan
    }

    public PermintaanDarah lihatBerikutnya() {
        return antrean.peek();
    }

    public List<PermintaanDarah> daftarAntreanTerurut() {
        List<PermintaanDarah> hasil = new ArrayList<>(antrean);
        Collections.sort(hasil);         // iterasi PriorityQueue tidak terurut
        return hasil;
    }

    public List<PermintaanDarah> getSemuaPermintaan() {
        return new ArrayList<>(semua.values());
    }

    public List<RumahSakit> getSemuaRumahSakit() {
        return new ArrayList<>(rumahSakit.values());
    }

    public PermintaanDarah cari(String id) {
        PermintaanDarah p = semua.get(id);
        if (p == null) throw new DataTidakValidException("Permintaan " + id + " tidak ditemukan");
        return p;
    }

    public RumahSakit cariRumahSakit(String id) {
        RumahSakit rs = rumahSakit.get(id);
        if (rs == null) throw new DataTidakValidException("Rumah sakit " + id + " tidak ditemukan");
        return rs;
    }

    // Dipakai DistribusiService setelah permintaan terpenuhi
    public void keluarkanDariAntrean(PermintaanDarah p) {
        antrean.remove(p);
    }
}