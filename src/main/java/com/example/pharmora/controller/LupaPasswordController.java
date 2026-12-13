package com.example.pharmora.controller;

import com.example.pharmora.service.AdminStokService;
import com.example.pharmora.service.EmailService;
import jakarta.servlet.http.HttpSession;
import java.security.SecureRandom;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class LupaPasswordController {

    private final AdminStokService adminStokService;
    private final EmailService emailService;

    public LupaPasswordController(AdminStokService adminStokService,
                                  EmailService emailService) {
        this.adminStokService = adminStokService;
        this.emailService = emailService;
    }

    // ===== Method bantu: buat kode OTP, kirim ke email, lalu simpan di session =====
    // Mengembalikan true kalau email berhasil terkirim, false kalau gagal
    private boolean buatDanKirimOtp(String email, HttpSession session) {
        // Kode OTP 5 digit (10000 sampai 99999), pakai SecureRandom supaya sulit ditebak
        String otp = String.valueOf(new SecureRandom().nextInt(90000) + 10000);

        try {
            // Kirim kode ke email admin
            emailService.kirimOtp(email, otp);
        } catch (Exception e) {
            // Gagal kirim (password email salah, tidak ada internet, dan sebagainya)
            // Cetak penyebab asli supaya mudah dicari di terminal
            System.out.println("Gagal kirim email OTP: " + e);
            Throwable penyebab = e.getCause();
            while (penyebab != null) {
                System.out.println("  Penyebab: " + penyebab);
                penyebab = penyebab.getCause();
            }
            return false;
        }

        // Email terkirim: simpan di session email, kode, batas waktu (5 menit), dan hitungan salah
        session.setAttribute("otpEmail", email);
        session.setAttribute("otpKode", otp);
        session.setAttribute("otpBerlaku", System.currentTimeMillis() + 5 * 60 * 1000);
        session.setAttribute("otpPercobaan", 0);
        return true;
    }

    // ===== Method bantu: cek kode OTP =====
    // Mengembalikan pesan error, atau null kalau kode benar
    private String cekOtp(String email, String otp, HttpSession session) {
        String emailSession = (String) session.getAttribute("otpEmail");
        String otpSession = (String) session.getAttribute("otpKode");
        Long berlaku = (Long) session.getAttribute("otpBerlaku");
        Integer percobaan = (Integer) session.getAttribute("otpPercobaan");

        // Belum pernah minta kode, atau emailnya beda (huruf besar/kecil tidak dibedakan)
        if (otpSession == null || emailSession == null || !emailSession.equalsIgnoreCase(email.trim())) {
            return "Klik 'Kirim kode' dulu untuk mendapat kode OTP";
        }

        // Kode sudah lewat 5 menit
        if (berlaku == null || System.currentTimeMillis() > berlaku) {
            return "Kode OTP kedaluwarsa, silakan kirim ulang";
        }

        // Sudah salah 5 kali: kode dibatalkan, harus kirim ulang
        if (percobaan != null && percobaan >= 5) {
            session.removeAttribute("otpKode");
            return "Terlalu banyak percobaan salah, silakan kirim ulang kode";
        }

        // Kode salah: tambah hitungan percobaan
        if (!otpSession.equals(otp.trim())) {
            int hitungan = (percobaan == null) ? 1 : percobaan + 1;
            session.setAttribute("otpPercobaan", hitungan);
            return "Kode OTP salah";
        }

        return null;   // kode benar
    }

    // ===== Halaman 1: Lupa Password (email + kirim kode + kode OTP) =====
    @GetMapping("/lupa-password")
    public String tampilLupaPassword() {
        return "lupa-password";
    }

    // Tombol "Kirim kode" dan "Kirim ulang": cek email lalu kirim kode OTP
    @PostMapping("/lupa-password/kirim")
    public String kirimOtp(@RequestParam("email") String email,
                           HttpSession session,
                           RedirectAttributes redirect,
                           Model model) {

        // Email tidak ada di database: tetap di halaman ini + pesan error
        if (!adminStokService.emailTerdaftar(email)) {
            model.addAttribute("email", email);
            model.addAttribute("error", "Email tidak terdaftar");
            return "lupa-password";
        }

        // Buat kode lalu kirim ke email. Kalau gagal, tampilkan pesan error
        if (!buatDanKirimOtp(email, session)) {
            model.addAttribute("email", email);
            model.addAttribute("error", "Gagal mengirim email, coba lagi beberapa saat");
            return "lupa-password";
        }

        // Pesan menyesuaikan mode: email asli atau mode demo
        String pesan = emailService.emailAktif()
                ? "Kode OTP telah dikirim ke email Anda"
                : "Mode demo: kode OTP ditampilkan di terminal aplikasi";

        // Data ini dibawa ke halaman berikutnya (hilang setelah sekali tampil)
        redirect.addFlashAttribute("email", email);
        redirect.addFlashAttribute("kodeTerkirim", true);
        redirect.addFlashAttribute("sukses", pesan);
        return "redirect:/lupa-password";
    }

    // Tombol "Verifikasi": cek kode OTP yang diketik
    @PostMapping("/lupa-password/verifikasi")
    public String verifikasi(@RequestParam("email") String email,
                             @RequestParam("otp") String otp,
                             HttpSession session,
                             Model model) {

        String error = cekOtp(email, otp, session);

        if (error != null) {
            // Gagal: tetap di halaman ini, kolom OTP tetap aktif
            model.addAttribute("email", email);
            model.addAttribute("kodeTerkirim", true);
            model.addAttribute("error", error);
            return "lupa-password";
        }

        // Benar: tandai email ini sudah terverifikasi, kode dihapus (sekali pakai)
        session.setAttribute("emailTerverifikasi", email);
        session.removeAttribute("otpKode");
        return "redirect:/password-baru";
    }

    // ===== Halaman 2: Atur Ulang Password =====
    @GetMapping("/password-baru")
    public String tampilPasswordBaru(HttpSession session) {
        // Belum verifikasi OTP, kembalikan ke halaman Lupa Password
        if (session.getAttribute("emailTerverifikasi") == null) {
            return "redirect:/lupa-password";
        }
        return "password-baru";
    }

    @PostMapping("/password-baru")
    public String simpanPasswordBaru(@RequestParam("passwordBaru") String passwordBaru,
                                     @RequestParam("konfirmasi") String konfirmasi,
                                     HttpSession session,
                                     Model model) {

        String email = (String) session.getAttribute("emailTerverifikasi");
        if (email == null) {
            return "redirect:/lupa-password";
        }

        if (!passwordBaru.equals(konfirmasi)) {
            model.addAttribute("error", "Konfirmasi password tidak sama");
            return "password-baru";
        }

        if (passwordBaru.length() < 5) {
            model.addAttribute("error", "Password minimal 5 karakter");
            return "password-baru";
        }

        // Simpan password baru ke database
        adminStokService.resetPassword(email, passwordBaru);

        // Bersihkan data session lalu ke halaman berhasil
        session.removeAttribute("emailTerverifikasi");
        session.removeAttribute("otpEmail");
        session.removeAttribute("otpBerlaku");
        session.removeAttribute("otpPercobaan");
        return "redirect:/password-berhasil";
    }

    // ===== Halaman 3: Berhasil =====
    @GetMapping("/password-berhasil")
    public String tampilBerhasil() {
        return "password-berhasil";
    }
}