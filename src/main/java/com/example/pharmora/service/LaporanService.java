package com.example.pharmora.service;

import com.example.pharmora.repository.LaporanRepository;
import org.springframework.stereotype.Service;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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

    /** Laporan satu bulan: ringkasan dan semua tabel yang dipakai halaman laporan dan PDF. */
    public Map<String, Object> bulanan(Integer bulan, Integer tahun) {
        YearMonth ym = YearMonth.now();
        try {
            if (bulan != null && tahun != null) ym = YearMonth.of(tahun, bulan);
        } catch (DateTimeException e) {
            // bulan atau tahun tidak valid: pakai bulan ini
        }
        LocalDate dari = ym.atDay(1);
        LocalDate sampai = ym.plusMonths(1).atDay(1);

        List<Map<String, Object>> stok = stok();
        List<Map<String, Object>> keluar = repo.obatKeluar(dari, sampai);
        List<Map<String, Object>> pemesanan = repo.pemesananBulan(dari, sampai);
        List<Map<String, Object>> resep = repo.resepBulan(dari, sampai);
        List<Map<String, Object>> kedaluwarsa = kedaluwarsa(stok);

        long totalKeluar = 0;
        for (Map<String, Object> k : keluar) totalKeluar += ((Number) k.get("Jumlah")).longValue();

        Set<String> idPesan = new HashSet<>();
        Set<String> idDiterima = new HashSet<>();
        for (Map<String, Object> p : pemesanan) {
            String id = String.valueOf(p.get("Id")).trim();
            idPesan.add(id);
            if ("Diterima".equals(p.get("Status"))) idDiterima.add(id);
        }

        long menipis = 0;
        for (Map<String, Object> o : stok) {
            Object st = o.get("Status");
            if ("Menipis".equals(st) || "Habis".equals(st)) menipis++;
        }

        Map<String, Object> ringkasan = new LinkedHashMap<>();
        ringkasan.put("obatKeluar", totalKeluar);
        ringkasan.put("jumlahResep", resep.size());
        ringkasan.put("pasienDilayani", repo.pasienDilayani(dari, sampai));
        ringkasan.put("jumlahPemesanan", idPesan.size());
        ringkasan.put("pemesananDiterima", idDiterima.size());
        ringkasan.put("stokMenipis", menipis);
        ringkasan.put("kedaluwarsa", kedaluwarsa.size());

        Map<String, Object> hasil = new LinkedHashMap<>();
        hasil.put("bulan", ym.getMonthValue());
        hasil.put("tahun", ym.getYear());
        hasil.put("ringkasan", ringkasan);
        hasil.put("stok", stok);
        hasil.put("obatKeluar", keluar);
        hasil.put("pemesanan", pemesanan);
        hasil.put("resep", resep);
        hasil.put("kedaluwarsa", kedaluwarsa);
        hasil.put("supplier", supplier());
        return hasil;
    }

    /** Obat yang sudah kedaluwarsa atau akan kedaluwarsa dalam BATAS_HARI hari, yang paling dekat dulu. */
    private List<Map<String, Object>> kedaluwarsa(List<Map<String, Object>> stok) {
        List<Map<String, Object>> hasil = new ArrayList<>();
        LocalDate hariIni = LocalDate.now();
        for (Map<String, Object> o : stok) {
            Object exp = o.get("TglExpiredIso");
            if (exp == null || exp.toString().isBlank()) continue;
            long sisa = ChronoUnit.DAYS.between(hariIni, LocalDate.parse(exp.toString()));
            if (sisa > BATAS_HARI) continue;

            Map<String, Object> baris = new LinkedHashMap<>();
            baris.put("NamaObat", o.get("NamaObat"));
            baris.put("NamaKategori", o.get("NamaKategori"));
            baris.put("Stok", o.get("Stok"));
            baris.put("TglExpired", o.get("TglExpired"));
            baris.put("SisaHari", sisa);
            baris.put("Keterangan", sisa < 0 ? "Sudah kedaluwarsa (" + (-sisa) + " hari lalu)"
                                  : sisa == 0 ? "Kedaluwarsa hari ini"
                                  : sisa + " hari lagi");
            hasil.add(baris);
        }
        hasil.sort(Comparator.comparingLong(m -> (Long) m.get("SisaHari")));
        return hasil;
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