function setTema(tema) {
  if (tema === "gelap") {
    document.documentElement.setAttribute("data-tema", "gelap");
  } else {
    document.documentElement.removeAttribute("data-tema");
  }
  localStorage.setItem("tema", tema);
}

var toggle = document.querySelector(".toggle");
var label  = document.querySelector(".label-tema");

function perbarui() {
  var gelap = document.documentElement.getAttribute("data-tema") === "gelap";
  if (label) label.textContent = gelap ? "Gelap" : "Terang";
}

if (toggle) {
  toggle.addEventListener("click", function () {
    var gelap = document.documentElement.getAttribute("data-tema") === "gelap";
    setTema(gelap ? "terang" : "gelap");
    perbarui();
  });
}

setTema(localStorage.getItem("tema") || "terang");
perbarui();