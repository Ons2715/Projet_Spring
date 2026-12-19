// Espace candidat : sessions d'examen du code et suivi des demandes. Les regles sont verifiees par le serveur.
function renderExamRequests(items) {
  const list = document.getElementById("exam-request-list");
  document.getElementById("exam-request-count").textContent = String(items.length);
  if (!items.length) {
    list.innerHTML = Exams.empty("Aucune demande pour le moment.");
    return;
  }
  list.innerHTML = `
    <table class="table finance-table">
      <thead><tr><th>Examen</th><th>Statut</th><th>Demande</th><th>Reponse</th></tr></thead>
      <tbody>${items.map((d) => `
        <tr>
          <td>${Finance.dateTime(d.dateExamen)}<small>${Finance.escape(d.lieu)}</small></td>
          <td>${Exams.badge(d.statut)}</td>
          <td>${Finance.dateTime(d.dateDemande)}</td>
          <td>${examAnswer(d)}</td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

function examAnswer(d) {
  if (d.statut === "en_attente") {
    return `Au plus tard le ${Finance.dateTime(d.dateLimiteReponse)}<small>Reste ${Exams.remaining(d.dateLimiteReponse)}</small>`;
  }
  if (d.statut === "refusee") {
    return `${Finance.dateTime(d.dateReponse)}<small>Motif : ${Finance.escape(d.motifRefus)}</small>`;
  }
  if (d.statut === "expiree") return "Sans reponse dans le delai";
  return Finance.dateTime(d.dateReponse);
}

function examSessionAction(session) {
  if (session.monStatut && session.monStatut !== "expiree") return Exams.badge(session.monStatut);
  if (session.placesRestantes <= 0) return `<span class="badge badge-muted">Complet</span>`;
  return `<button class="btn btn-primary btn-sm" type="button" onclick="requestExam(${Number(session.id)}, this)">
    ${session.monStatut === "expiree" ? "Redemander" : "Demander"}</button>`;
}

function renderExamSessions(sessions) {
  const list = document.getElementById("exam-session-list");
  document.getElementById("exam-session-count").textContent = String(sessions.length);
  if (!sessions.length) {
    list.innerHTML = Exams.empty("Aucune session de code programmee pour le moment.");
    return;
  }
  list.innerHTML = `
    <table class="table finance-table">
      <thead><tr><th>Date</th><th>Lieu</th><th>Places restantes</th><th>Action</th></tr></thead>
      <tbody>${sessions.map((s) => `
        <tr>
          <td>${Finance.dateTime(s.dateExamen)}</td>
          <td>${Finance.escape(s.lieu)}</td>
          <td>${Number(s.placesRestantes)} / ${Number(s.capacite)}</td>
          <td>${examSessionAction(s)}</td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

async function loadExamPage() {
  try {
    const [sessions, requests] = await Promise.all([
      Api.get("/exam-registrations/sessions-code"),
      Api.get("/exam-registrations/me")
    ]);
    renderExamSessions(sessions);
    renderExamRequests(requests);
  } catch (error) {
    document.getElementById("exam-session-list").innerHTML = Exams.empty(error.message);
    document.getElementById("exam-request-list").innerHTML = Exams.empty(error.message);
  }
}

async function requestExam(examenId, button) {
  button.disabled = true;
  try {
    const request = await Api.post("/exam-registrations", { examenId });
    Toast.success(`Demande envoyee. Reponse au plus tard le ${Finance.dateTime(request.dateLimiteReponse)}.`);
  } catch (error) {
    Toast.error(error.message);
  }
  await loadExamPage();
}

document.getElementById("exam-logout-link").addEventListener("click", () => Auth.clear());
if (Exams.ensureRole("Acces reserve aux candidats.", "eleve", "student")) {
  loadExamPage();
  setInterval(loadExamPage, 60000);
}
