package com.example.pharmora.service;

import com.example.pharmora.repository.LaporanRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LaporanService {

    /** Stok sampai angka ini dianggap menipis (sama dengan dashboard.html). */
    public static final int BATAS_MENIPIS = 30;
    /** Sisa hari sampai angka ini dianggap mau kedaluwarsa (sama dengan dashboard.html). */
    public static final int BATAS_HARI = 90;

    private final LaporanRepository repo;
    private final ObatService obatService;
    private final SupplierService supplierService;
    private final ResepService resepService;

    public LaporanService(LaporanRepository repo, ObatService obatService,
                          SupplierService supplierService, ResepService resepService) {
        this.repo = repo;
        this.obatService = obatService;
        this.supplierService = supplierService;
        this.resepService = resepService;
    }

    /** Angka untuk empat kartu ringkasan (dashboard dan laporan). */
    public Map<String, Object> ringkasan() {
        LocalDate hariIni = LocalDate.now();
        long belum = repo.resepBelumSelesai();

        Map<String, Object> r = new LinkedHashMap<>();
        r.put("totalObat", repo.totalObat());
        r.put("catatanTotalObat", "+" + repo.obatMasukSejak(hariIni.minusMonths(1)) + " dalam 1 bulan");
        r.put("stokMenipis", repo.stokSampai(BATAS_MENIPIS));
        r.put("catatanStokMenipis", "Perlu Restok");
        r.put("mauKadaluwarsa", repo.kedaluwarsaSampai(hariIni.plusDays(BATAS_HARI)));
        r.put("catatanKadaluwarsa", "Perlu Dicek");
        r.put("totalResep", repo.totalResep());
        r.put("catatanResep", belum + " belum selesai");
        return r;
    }

    /** Daftar obat ditambah kolom Status (Habis, Kedaluwarsa, Mau kedaluwarsa, Menipis, Tersedia). */
    public List<Map<String, Object>> stok() {
        List<Map<String, Object>> hasil = new ArrayList<>();
        for (Map<String, Object> o : obatService.daftar()) {
            Map<String, Object> baris = new LinkedHashMap<>(o);
            int stok = ((Number) o.get("Stok")).intValue();
            Object exp = o.get("TglExpiredIso");
            baris.put("Status", statusStok(stok, exp == null ? null : exp.toString()));
            hasil.add(baris);
        }
        return hasil;
    }

    public List<Map<String, Object>> supplier() {
        return supplierService.daftar();
    }

    public List<Map<String, Object>> resep() {
        return resepService.daftarResep();
    }

    static String statusStok(int stok, String tglExpiredIso) {
        if (stok <= 0) return "Habis";
        if (tglExpiredIso != null && !tglExpiredIso.isBlank()) {
            long sisa = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(tglExpiredIso));
            if (sisa < 0) return "Kedaluwarsa";
            if (sisa <= BATAS_HARI) return "Mau kedaluwarsa";
        }
        if (stok <= BATAS_MENIPIS) return "Menipis";
        return "Tersedia";
    }
}