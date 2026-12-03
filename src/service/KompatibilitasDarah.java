package service;

import model.GolonganDarah;
import model.JenisKomponen;
import model.KomponenDarah;
import model.Rhesus;

/**
 * Aturan kecocokan komponen darah untuk simulasi akademik pada tugas ini.
 * Aturan ini bukan sistem keputusan transfusi klinis.
 *
 * <ul>
 *   <li>Jenis komponen harus sama: kantong WholeBlood tidak pernah cocok untuk permintaan
 *       Trombosit atau Plasma.</li>
 *   <li>WholeBlood memakai model kompatibilitas eritrosit: donor O cocok untuk semua resipien,
 *       donor A untuk A dan AB, donor B untuk B dan AB, donor AB hanya untuk AB.</li>
 *   <li>Plasma memakai aturan ABO yang terbalik: plasma donor AB cocok untuk semua resipien,
 *       plasma O hanya untuk O, plasma A untuk O dan A, plasma B untuk O dan B.</li>
 *   <li>Trombosit harus identik: golongan ABO dan rhesus pendonor sama dengan resipien.</li>
 *   <li>Rhesus untuk WholeBlood dan Plasma: donor NEGATIF cocok untuk resipien POSITIF dan
 *       NEGATIF, donor POSITIF hanya untuk resipien POSITIF.</li>
 * </ul>
 */
public final class KompatibilitasDarah {
    private KompatibilitasDarah() { }

    /** Memeriksa jenis, ABO, dan rhesus kantong terhadap kebutuhan permintaan. */
    public static boolean cocok(KomponenDarah kantong, JenisKomponen jenis,
                                GolonganDarah golongan, Rhesus rhesus) {
        return kantong.getJenis() == jenis
                && cocokABO(jenis, kantong.getGolongan(), golongan)
                && cocokRhesus(jenis, kantong.getRhesus(), rhesus);
    }

    /** Kecocokan ABO antara pendonor kantong dan resipien, bergantung jenis komponen. */
    public static boolean cocokABO(JenisKomponen jenis, GolonganDarah donor, GolonganDarah resipien) {
        return switch (jenis) {
            case WHOLE_BLOOD -> modelEritrosit(donor, resipien);
            case PLASMA -> modelEritrosit(resipien, donor);
            case TROMBOSIT -> donor == resipien;
        };
    }

    /** Kecocokan rhesus antara pendonor kantong dan resipien, bergantung jenis komponen. */
    public static boolean cocokRhesus(JenisKomponen jenis, Rhesus donor, Rhesus resipien) {
        if (jenis == JenisKomponen.TROMBOSIT) {
            return donor == resipien;
        }
        return donor == Rhesus.NEGATIF || resipien == Rhesus.POSITIF;
    }

    private static boolean modelEritrosit(GolonganDarah donor, GolonganDarah resipien) {
        return switch (donor) {
            case O -> true;
            case A -> resipien == GolonganDarah.A || resipien == GolonganDarah.AB;
            case B -> resipien == GolonganDarah.B || resipien == GolonganDarah.AB;
            case AB -> resipien == GolonganDarah.AB;
        };
    }
}
