// Espace moniteur : reponse aux demandes d'examen du code.
document.getElementById("monitor-logout-link").addEventListener("click", () => Auth.clear());
if (Exams.ensureRole("Acces reserve aux moniteurs.", "moniteur", "monitor")) {
  ExamRequests.init();
}
