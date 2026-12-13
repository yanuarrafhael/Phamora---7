// ===== 1. Ganti tema gelap/terang =====
const root = document.documentElement;       // tag <html>
const logoTema = document.getElementById("logoTema");

// Saat halaman dibuka, pakai tema yang terakhir dipilih (kalau ada)
if (localStorage.getItem("tema") === "dark") {
    root.setAttribute("data-theme", "dark");
}

// Saat logo diklik, tukar temanya
logoTema.addEventListener("click", function () {
    if (root.getAttribute("data-theme") === "dark") {
        root.removeAttribute("data-theme");      // kembali ke terang
        localStorage.setItem("tema", "light");
    } else {
        root.setAttribute("data-theme", "dark"); // pindah ke gelap
        localStorage.setItem("tema", "dark");
    }
});

// ===== 2. Lihat / sembunyikan password =====
const inputPassword = document.getElementById("password");
const tombolMata = document.getElementById("tombolMata");

tombolMata.addEventListener("click", function () {
    if (inputPassword.type === "password") {
        inputPassword.type = "text";       // tampilkan
    } else {
        inputPassword.type = "password";   // sembunyikan
    }
});