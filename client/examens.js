// Elements communs aux pages d'examen : badges, acces et traitement des demandes en attente (admin et moniteur).
const Exams = {
  badge(status) {
    const map = {
      en_attente: ["badge-warning", "En attente"],
      inscrite: ["badge-success", "Confirmee"],
      refusee: ["badge-danger", "Refusee"],
      expiree: ["badge-muted", "Expiree"],
      presente: ["badge-primary", "Present"],
      absente: ["badge-muted", "Absent"],
      reussie: ["badge-success", "Reussi"],
      echouee: ["badge-danger", "Echoue"]
    };
    const [cls, label] = map[status] || ["badge-muted", status || "-"];
    return `<span class="badge ${cls}">${Finance.escape(label)}</span>`;
  },
  sessionBadge(status) {
    const map = {
      programme: ["badge-primary", "Programme"],
      termine: ["badge-success", "Termine"],
      annule: ["badge-muted", "Annule"]
    };
    const [cls, label] = map[status] || ["badge-muted", status || "-"];
    return `<span class="badge ${cls}">${Finance.escape(label)}</span>`;
  },
  remaining(deadline) {
    return Finance.delay((new Date(deadline) - new Date()) / 60000);
  },
  empty(text) {
    return `<div class="finance-empty">${Finance.escape(text)}</div>`;
  },
  hasRole(...roles) {
    const user = Auth.get();
    return Boolean(user && Auth.getToken() && (roles.includes(user.role) || roles.includes(user.serverRole)));
  },
  ensureRole(message, ...roles) {
    if (this.hasRole(...roles)) return true;
    Toast.error(message);
    location.href = "login.html";
    return false;
  }
};

// ----------------------------------------------------------------- Demandes en attente (admin / moniteur)
const ExamRequests = {
  refusedId: null,
  onChange: null,

  /** onChange : rappel facultatif apres chaque reponse (ex. rafraichir les places des sessions). */
  init(onChange) {
    this.onChange = onChange || null;
    document.getElementById("close-exam-refusal-modal").addEventListener("click", () => this.closeRefusal());
    document.getElementById("cancel-exam-refusal-btn").addEventListener("click", () => this.closeRefusal());
    document.getElementById("exam-refusal-form").addEventListener("submit", (event) => this.submitRefusal(event));
    const modal = document.getElementById("exam-refusal-modal");
    modal.addEventListener("click", (event) => { if (event.target === modal) this.closeRefusal(); });
    setInterval(() => this.load(), 60000); // le temps restant et les expirations evoluent sans action
    return this.load();
  },

  async load() {
    const list = document.getElementById("exam-pending-list");
    const count = document.getElementById("exam-pending-count");
    try {
      const items = await Api.get("/exam-registrations/en-attente");
      count.textContent = String(items.length);
      if (!items.length) {
        list.innerHTML = Exams.empty("Aucune demande en attente.");
        return;
      }
      list.innerHTML = `
        <table class="table finance-table">
          <thead><tr><th>Candidat</th><th>Examen</th><th>Demande</th><th>Repondre avant</th><th>Statut</th><th>Actions</th></tr></thead>
          <tbody>${items.map((d) => `
            <tr>
              <td>${Finance.escape(d.candidatNom)}<small>${Finance.escape(d.candidatTelephone || "")}</small></td>
              <td>${Finance.dateTime(d.dateExamen)}<small>${Finance.escape(d.lieu)}</small></td>
              <td>${Finance.dateTime(d.dateDemande)}</td>
              <td><strong>${Finance.dateTime(d.dateLimiteReponse)}</strong><small>Reste ${Exams.remaining(d.dateLimiteReponse)}</small></td>
              <td>${Exams.badge(d.statut)}</td>
              <td>
                <div class="finance-actions">
                  <button class="btn btn-primary btn-sm" type="button" onclick="ExamRequests.confirm(${Number(d.id)}, this)">Confirmer</button>
                  <button class="btn btn-outline btn-sm" type="button" onclick="ExamRequests.openRefusal(${Number(d.id)})">Refuser</button>
                </div>
              </td>
            </tr>`).join("")}
          </tbody>
        </table>`;
    } catch (error) {
      list.innerHTML = Exams.empty(error.message);
    }
  },

  async refresh() {
    await this.load();
    if (this.onChange) await this.onChange();
  },

  async confirm(id, button) {
    button.disabled = true;
    try {
      await Api.patch(`/exam-registrations/${id}/confirmer`);
      Toast.success("Demande confirmee. Le candidat est notifie.");
    } catch (error) {
      Toast.error(error.message);
    }
    await this.refresh();
  },

  openRefusal(id) {
    this.refusedId = id;
    document.getElementById("exam-refusal-form").reset();
    document.getElementById("exam-refusal-error").hidden = true;
    document.getElementById("exam-refusal-modal").classList.add("open");
  },

  closeRefusal() {
    this.refusedId = null;
    document.getElementById("exam-refusal-modal").classList.remove("open");
  },

  async submitRefusal(event) {
    event.preventDefault();
    if (!this.refusedId) return;
    const button = document.getElementById("confirm-exam-refusal-btn");
    const errorEl = document.getElementById("exam-refusal-error");
    button.disabled = true;
    try {
      await Api.patch(`/exam-registrations/${this.refusedId}/refuser`, {
        motif: document.getElementById("exam-refusal-reason").value.trim()
      });
      Toast.success("Demande refusee. Le candidat est notifie.");
      this.closeRefusal();
      await this.refresh();
    } catch (error) {
      errorEl.textContent = error.message;
      errorEl.hidden = false;
      await this.load();
    } finally {
      button.disabled = false;
    }
  }
};
