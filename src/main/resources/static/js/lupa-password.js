// ===== 1. Ganti tema gelap/terang =====
const root = document.documentElement;       // tag <html>

// Pakai tema yang terakhir dipilih
if (localStorage.getItem("tema") === "dark") {
    root.setAttribute("data-theme", "dark");
}

// Klik di mana saja pada logo (gambar maupun kotaknya) akan menukar tema
document.addEventListener("click", function (e) {
    if (!e.target.closest("#logoTema")) {
        return;   // yang diklik bukan logo, abaikan
    }

    if (root.getAttribute("data-theme") === "dark") {
        root.removeAttribute("data-theme");      // kembali ke terang
        localStorage.setItem("tema", "light");
    } else {
        root.setAttribute("data-theme", "dark"); // pindah ke gelap
        localStorage.setItem("tema", "dark");
    }
});

// ===== 2. Ikon mata: lihat / sembunyikan password =====
// Tiap tombol mata menunjuk ke input lewat atribut data-target
document.querySelectorAll(".tombol-mata").forEach(function (tombol) {
    tombol.addEventListener("click", function () {
        const input = document.getElementById(tombol.dataset.target);
        if (input.type === "password") {
            input.type = "text";
        } else {
            input.type = "password";
        }
    });
});