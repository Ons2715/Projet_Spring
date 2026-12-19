// Administration des sessions d'examen et des demandes des candidats.
let examSessions = [];
let editedSessionId = null;

function renderSessions() {
  const list = document.getElementById("session-list");
  document.getElementById("session-count").textContent = String(examSessions.length);
  if (!examSessions.length) {
    list.innerHTML = Exams.empty("Aucune session pour le moment.");
    return;
  }
  list.innerHTML = `
    <table class="table finance-table">
      <thead><tr><th>Date</th><th>Type</th><th>Lieu</th><th>Places occupees</th><th>Statut</th><th>Actions</th></tr></thead>
      <tbody>${examSessions.map((s) => `
        <tr>
          <td>${Finance.dateTime(s.dateExamen)}</td>
          <td>${s.typeExamen === "code" ? "Code" : "Conduite"}</td>
          <td>${Finance.escape(s.lieu)}</td>
          <td>${Number(s.placesOccupees)} / ${Number(s.capacite)}</td>
          <td>${Exams.sessionBadge(s.statut)}</td>
          <td>
            <div class="finance-actions">
              <button class="btn btn-outline btn-sm" type="button" onclick="openSessionModal(${Number(s.id)})">Modifier</button>
              <button class="btn btn-ghost btn-sm" type="button" onclick="deleteSession(${Number(s.id)})">Supprimer</button>
            </div>
          </td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

async function loadSessions() {
  try {
    examSessions = await Api.get("/exams");
    renderSessions();
  } catch (error) {
    document.getElementById("session-list").innerHTML = Exams.empty(error.message);
  }
}

function openSessionModal(id = null) {
  const session = examSessions.find((s) => s.id === id);
  editedSessionId = session ? session.id : null;
  document.getElementById("session-form").reset();
  document.getElementById("session-error").hidden = true;
  document.getElementById("session-modal-title").textContent = session ? "Modifier la session" : "Nouvelle session";
  document.getElementById("session-status-group").hidden = !session;
  if (session) {
    document.getElementById("session-type").value = session.typeExamen;
    document.getElementById("session-date").value = String(session.dateExamen).slice(0, 16);
    document.getElementById("session-place").value = session.lieu;
    document.getElementById("session-capacity").value = session.capacite;
    document.getElementById("session-status").value = session.statut;
  }
  document.getElementById("session-modal").classList.add("open");
}

function closeSessionModal() {
  editedSessionId = null;
  document.getElementById("session-modal").classList.remove("open");
}

async function submitSession(event) {
  event.preventDefault();
  const button = document.getElementById("session-submit");
  const errorEl = document.getElementById("session-error");
  const body = {
    typeExamen: document.getElementById("session-type").value,
    dateExamen: document.getElementById("session-date").value,
    lieu: document.getElementById("session-place").value.trim(),
    capacite: Number(document.getElementById("session-capacity").value)
  };
  button.disabled = true;
  errorEl.hidden = true;
  try {
    if (editedSessionId) {
      body.statut = document.getElementById("session-status").value;
      await Api.put(`/exams/${editedSessionId}`, body);
    } else {
      await Api.post("/exams", body);
    }
    Toast.success("Session enregistree.");
    closeSessionModal();
    await Promise.all([loadSessions(), ExamRequests.load()]);
  } catch (error) {
    errorEl.textContent = error.message;
    errorEl.hidden = false;
  } finally {
    button.disabled = false;
  }
}

async function deleteSession(id) {
  if (!confirm("Supprimer cette session d'examen ?")) return;
  try {
    await Api.delete(`/exams/${id}`);
    Toast.success("Session supprimee.");
  } catch (error) {
    Toast.error(error.message);
  }
  await loadSessions();
}

document.getElementById("admin-logout-link").addEventListener("click", () => Auth.clear());
if (Exams.ensureRole("Acces reserve a l'administrateur.", "admin")) {
  document.getElementById("new-session-btn").addEventListener("click", () => openSessionModal());
  document.getElementById("close-session-modal").addEventListener("click", closeSessionModal);
  document.getElementById("cancel-session-modal").addEventListener("click", closeSessionModal);
  document.getElementById("session-form").addEventListener("submit", submitSession);
  document.getElementById("session-modal").addEventListener("click", (event) => {
    if (event.target === event.currentTarget) closeSessionModal();
  });
  loadSessions();
  ExamRequests.init(loadSessions);
}
