package com.example.pharmora.controller;

import com.example.pharmora.model.AdminStok;
import com.example.pharmora.service.AdminStokService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class LoginController {

    private final AdminStokService adminStokService;

    public LoginController(AdminStokService adminStokService) {
        this.adminStokService = adminStokService;
    }

    // Buka alamat utama, langsung diarahkan ke halaman login
    @GetMapping("/")
    public String home() {
        return "redirect:/login";
    }

    // Tampilkan halaman login
    @GetMapping("/login")
    public String tampilLogin() {
        return "login";
    }

    // Proses saat tombol Login ditekan
    @PostMapping("/login")
    public String prosesLogin(@RequestParam("username") String username,
                              @RequestParam("password") String password,
                              HttpSession session,
                              Model model) {

        AdminStok admin = adminStokService.login(username, password);

        if (admin == null) {
            // Gagal: kembali ke halaman login + pesan error
            model.addAttribute("error", "Email atau password salah");
            return "login";
        }

        // Berhasil: simpan data admin di session lalu ke dashboard
        session.setAttribute("adminLogin", admin);
        return "redirect:/dashboard";
    }

    // Halaman dashboard (hanya bisa dibuka kalau sudah login)
    @GetMapping("/dashboard")
    public String dashboard(HttpSession session, Model model) {
        AdminStok admin = (AdminStok) session.getAttribute("adminLogin");

        // Belum login, kembalikan ke halaman login
        if (admin == null) {
            return "redirect:/login";
        }

        model.addAttribute("admin", admin);
        return "redirect:/dashboard.html";
    }

    // Logout: hapus session
    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }
}