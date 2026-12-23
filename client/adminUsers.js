let adminUsers = [];
let selectedProfilePhoto = "";

function ensureAdmin() {
  const user = Auth.get();
  if (!user || (user.role !== "admin" && user.serverRole !== "admin")) {
    Toast.error("Acces reserve a l'administrateur.");
    location.href = "login.html";
  }
}

function getMonitorForFormation(formationId) {
  const monitors = adminUsers.filter((user) => user.role === "moniteur" && String(user.id_formation) === String(formationId));
  return monitors.length ? monitors.map((monitor) => monitor.nom).join(", ") : "Aucun moniteur affecte";
}

/** Remplit la liste des formations avec les vraies formations de la base. */
async function loadFormations() {
  const select = document.getElementById("admin-formation");
  try {
    const formations = await Api.get("/formations");
    if (!Array.isArray(formations) || !formations.length) return;
    select.innerHTML = formations
      .map((formation) => `<option value="${formation.id}">${escapeHtml(formation.nom)}</option>`)
      .join("");
  } catch (error) {
    Toast.error(error.message || "Impossible de charger les formations.");
  }
}

/** Sélectionne une valeur dans une liste, en l'ajoutant si elle n'y figure pas encore. */
function selectValue(selectId, value, label = value) {
  if (value === undefined || value === null || value === "") return;
  const select = document.getElementById(selectId);
  if (![...select.options].some((option) => option.value === String(value))) {
    select.add(new Option(label, String(value)));
  }
  select.value = String(value);
}

function updateFormByRole() {
  const isMonitor = document.getElementById("admin-role").value === "moniteur";
  document.getElementById("car-group").hidden = !isMonitor;
  document.getElementById("formation-group").hidden = false;
  document.getElementById("assigned-monitor-group").hidden = isMonitor;
  document.querySelectorAll(".admin-profile-option").forEach((button) => {
    button.classList.toggle("active", button.dataset.role === document.getElementById("admin-role").value);
  });
  updateAssignedMonitorPreview();
}

function updateAssignedMonitorPreview() {
  const input = document.getElementById("assigned-monitor");
  if (!input || document.getElementById("assigned-monitor-group").hidden) {
    return;
  }

  input.value = getMonitorForFormation(document.getElementById("admin-formation").value);
}

// Compte en cours de modification (null = création d'un nouveau compte).
let editingUserId = null;

/** Bascule la fenêtre entre "Ajouter" et "Modifier" (rôle figé et mot de passe masqué en modification). */
function setUserModalMode(user) {
  editingUserId = user ? user.id : null;
  const editing = Boolean(user);
  document.getElementById("user-modal-kicker").textContent = editing ? "Modifier le profil" : "Nouveau profil";
  document.getElementById("user-modal-title").textContent = editing ? user.nom : "Ajouter un utilisateur";
  document.getElementById("save-user-btn").textContent = editing ? "Enregistrer" : "Ajouter";
  document.getElementById("admin-profile-switch").hidden = editing;
  document.getElementById("password-group").hidden = editing;
  document.getElementById("admin-password").required = !editing;
}

function openUserModal() {
  document.getElementById("admin-user-form").reset();
  setUserModalMode(null);
  document.getElementById("user-modal").classList.add("open");
  updateFormByRole();
}

function openEditUser(id) {
  const user = findUser(id);
  if (!user) return;
  const form = document.getElementById("admin-user-form");
  form.reset();
  setUserModalMode(user);

  const [firstName, ...rest] = String(user.nom || "").trim().split(/\s+/);
  document.getElementById("admin-role").value = user.role;
  document.getElementById("admin-firstname").value = firstName || "";
  document.getElementById("admin-lastname").value = rest.join(" ");
  document.getElementById("admin-email").value = user.email || "";
  document.getElementById("admin-phone").value = user.telephone || "";
  document.getElementById("admin-address").value = user.adresse || "";
  selectValue("admin-formation", user.id_formation, user.formation_nom);
  selectValue("admin-car", user.voiture);

  document.getElementById("user-modal").classList.add("open");
  // Le gestionnaire "reset" s'exécute après ce code : on remet ensuite les vraies valeurs du compte.
  window.setTimeout(() => {
    document.getElementById("admin-role").value = user.role;
    selectValue("admin-formation", user.id_formation, user.formation_nom);
    selectValue("admin-car", user.voiture);
    updateFormByRole();
    updatePhotoPreview(user.photo || ProfilePhotos.get(user.email) || "");
  }, 0);
}

function closeUserModal() {
  document.getElementById("user-modal").classList.remove("open");
  setUserModalMode(null);
}

// ------------------------------------------------------------------ Boutons d'action de chaque ligne

function actionsMenu(user) {
  const isStudent = user.role === "eleve";
  return `
    <div class="admin-row-actions">
      <button class="btn btn-outline btn-sm" type="button" onclick="openEditUser(${user.id})">Modifier</button>
      ${user.actif === false
        ? `<button class="btn btn-sm admin-btn-activate" type="button" onclick="toggleUserStatus(${user.id}, true)">Activer</button>`
        : `<button class="btn btn-sm admin-btn-deactivate" type="button" onclick="toggleUserStatus(${user.id}, false)">Desactiver</button>`}
      ${isStudent || user.role === "moniteur" ? `<button class="btn btn-outline btn-sm" type="button" onclick="showRefunds(${user.id})">Remboursements</button>` : ""}
      <button class="btn btn-outline btn-sm" type="button" onclick="showReclamations(${user.id})">Reclamations</button>
    </div>`;
}

function updatePhotoPreview(photo = "") {
  const preview = document.getElementById("admin-photo-preview");
  if (!preview) {
    return;
  }

  selectedProfilePhoto = photo;
  preview.src = photo || "";
  preview.style.display = photo ? "block" : "none";
}

function readFileAsDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => resolve(String(reader.result || ""));
    reader.onerror = () => reject(new Error("Impossible de lire la photo selectionnee."));
    reader.readAsDataURL(file);
  });
}

function getInitials(name = "") {
  const parts = String(name).trim().split(/\s+/).filter(Boolean);
  return `${parts[0]?.charAt(0) || ""}${parts[1]?.charAt(0) || ""}`.toUpperCase() || "EC";
}

function userPhotoCell(user) {
  const photo = user.photo || user.avatar || ProfilePhotos.get(user.email);
  if (photo) {
    return `<div class="admin-user-photo"><img src="${photo}" alt="Photo de profil" /></div>`;
  }
  return `<div class="admin-user-photo">${getInitials(user.nom)}</div>`;
}

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function hoursLabel(hours) {
  const totalMinutes = Math.round(Number(hours || 0) * 60);
  const h = Math.floor(totalMinutes / 60);
  const m = totalMinutes % 60;
  return m ? `${h} h ${String(m).padStart(2, "0")}` : `${h} h`;
}

/** Heures de conduite effectuées (séances terminées). */
function formatHours(user) {
  if (user.role !== "eleve") return "-";
  const done = hoursLabel(user.resume_seances?.heures_effectuees);
  return done;
}

function formatDate(value) {
  return value ? new Date(value).toLocaleDateString("fr-FR") : "-";
}

// ------------------------------------------------------------------ Pagination des candidats (côté serveur)

const STUDENTS_PAGE_SIZE = 5;
const studentsPage = { page: 0, totalPages: 1, totalElements: 0, content: [] };
let studentsSearchTimer = null;

async function loadStudentsPage(page = studentsPage.page) {
  const q = document.getElementById("user-search").value.trim();
  const params = new URLSearchParams({ page, size: STUDENTS_PAGE_SIZE, q });
  let result;
  try {
    result = await Api.get(`/admin/candidats?${params}`);
  } catch (error) {
    // Serveur pas encore redémarré (route absente) : pagination à partir de la liste complète.
    result = paginateLocally(page, q);
  }

  // Page vidée (ex. après une recherche) : on revient à la dernière page existante.
  if (!result.content.length && result.page > 0 && result.totalPages > 0) {
    return loadStudentsPage(result.totalPages - 1);
  }

  Object.assign(studentsPage, result);
  renderStudents();
}

function paginateLocally(page, q) {
  const term = q.toLowerCase();
  const all = adminUsers.filter((user) => user.role === "eleve" && (!term ||
    String(user.nom || "").toLowerCase().includes(term) ||
    String(user.email || "").toLowerCase().includes(term)));
  const totalPages = Math.ceil(all.length / STUDENTS_PAGE_SIZE);
  const start = page * STUDENTS_PAGE_SIZE;
  return {
    content: all.slice(start, start + STUDENTS_PAGE_SIZE),
    page,
    size: STUDENTS_PAGE_SIZE,
    totalElements: all.length,
    totalPages
  };
}

function renderStudents() {
  const students = studentsPage.content;
  document.getElementById("students-count").textContent = studentsPage.totalElements;

  const totalPages = Math.max(studentsPage.totalPages, 1);
  document.getElementById("students-page-info").textContent = `Page ${studentsPage.page + 1} / ${totalPages}`;
  document.getElementById("students-prev").disabled = studentsPage.page <= 0;
  document.getElementById("students-next").disabled = studentsPage.page >= totalPages - 1;

  document.getElementById("students-table-body").innerHTML = students.length ? students.map((user) => `
    <tr>
      <td>${userPhotoCell(user)}</td>
      <td>${escapeHtml(user.nom || "-")}${user.actif === false ? ` <span class="badge badge-danger">Inactif</span>` : ""}</td>
      <td>${escapeHtml(user.email || "-")}</td>
      <td>${escapeHtml(user.telephone || "-")}</td>
      <td>${escapeHtml(user.formation_nom || "Aucune formation")}</td>
      <td><span class="badge badge-accent">${formatHours(user)}</span></td>
      <td>${escapeHtml(user.encadre_par || "Aucun moniteur")}</td>
      <td>${formatDate(user.date_creation)}</td>
      <td>
        ${actionsMenu(user)}
      </td>
    </tr>
  `).join("") : `<tr><td colspan="9"><div class="admin-empty">Aucun candidat trouve.</div></td></tr>`;
}

function renderUsers() {
  const searchTerm = document.getElementById("user-search").value.trim().toLowerCase();
  const monitors = adminUsers.filter((user) => user.role === "moniteur" && (!searchTerm ||
    String(user.nom || "").toLowerCase().includes(searchTerm) ||
    String(user.email || "").toLowerCase().includes(searchTerm)));

  document.getElementById("monitors-count").textContent = monitors.length;

  document.getElementById("monitors-table-body").innerHTML = monitors.length ? monitors.map((user) => {
    const seances = user.resume_seances || {};
    return `
    <tr>
      <td>${userPhotoCell(user)}</td>
      <td>${escapeHtml(user.nom || "-")}</td>
      <td>${escapeHtml(user.email || "-")}</td>
      <td>${escapeHtml(user.telephone || "-")}</td>
      <td>${escapeHtml(user.adresse || "-")}</td>
      <td>${escapeHtml(user.formation_nom || "-")}</td>
      <td>${escapeHtml(user.voiture || "-")}</td>
      <td><span class="badge badge-accent">${seances.terminees ?? 0} / ${seances.total ?? 0}</span><small class="admin-cell-hint">${hoursLabel(seances.heures_effectuees)} de conduite</small></td>
      <td>${user.actif === false ? `<span class="badge badge-danger">Inactif</span>` : `<span class="badge badge-success">Actif</span>`}</td>
      <td>${formatDate(user.date_creation)}</td>
      <td>
        ${actionsMenu(user)}
      </td>
    </tr>`;
  }).join("") : `<tr><td colspan="11"><div class="admin-empty">Aucun moniteur trouve.</div></td></tr>`;
}

async function loadUsers() {
  // Route admin : comptes joints à leur formation, moniteur, voiture et résumé des séances.
  adminUsers = await Api.get("/admin/users");
  renderUsers();
  await loadStudentsPage();
  updateAssignedMonitorPreview();
}

async function createUser(event) {
  event.preventDefault();
  const button = document.getElementById("save-user-btn");
  const role = document.getElementById("admin-role").value;
  button.disabled = true;

  try {
    const phone = document.getElementById("admin-phone").value.trim();
    if (!/^[0-9]{8}$/.test(phone)) {
      Toast.error("Le numero de telephone doit contenir exactement 8 chiffres.");
      return;
    }

    const payload = {
      role,
      nom: `${document.getElementById("admin-firstname").value.trim()} ${document.getElementById("admin-lastname").value.trim()}`.trim(),
      email: document.getElementById("admin-email").value.trim(),
      telephone: phone,
      adresse: document.getElementById("admin-address").value.trim()
    };

    if (role === "moniteur") {
      payload.voiture = document.getElementById("admin-car").value;
    }
    payload.formationId = document.getElementById("admin-formation").value;
    if (selectedProfilePhoto) {
      payload.photo = selectedProfilePhoto;
    }

    // Modification : le rôle et le mot de passe ne changent pas ici.
    if (editingUserId) {
      delete payload.role;
      await Api.put(`/admin/users/${editingUserId}`, payload);
      if (selectedProfilePhoto) ProfilePhotos.set(payload.email, selectedProfilePhoto);
      Toast.success("Profil modifie.");
      closeUserModal();
      await loadUsers();
      return;
    }

    payload.password = document.getElementById("admin-password").value;
    const createdUser = await Api.post("/admin/users", payload);
    if (selectedProfilePhoto) {
      ProfilePhotos.set(payload.email, selectedProfilePhoto);
      if (createdUser?.email && createdUser.email !== payload.email) {
        ProfilePhotos.set(createdUser.email, selectedProfilePhoto);
      }
    }

    Toast.success("Profil ajoute avec succes.");
    event.target.reset();
    document.getElementById("admin-role").value = "eleve";
    updatePhotoPreview("");
    updateFormByRole();
    closeUserModal();
    await loadUsers();
  } catch (error) {
    Toast.error(error.message);
  } finally {
    button.disabled = false;
  }
}

/** Les comptes ne sont jamais supprimés : on les désactive (historique conservé) ou on les réactive. */
async function toggleUserStatus(id, actif) {
  const name = findUser(id)?.nom || "cet utilisateur";
  const message = actif
    ? `Reactiver le compte de ${name} ?`
    : `Desactiver le compte de ${name} ? Il sera deconnecte et ne pourra plus se connecter.`;
  if (!window.confirm(message)) {
    return;
  }

  try {
    await Api.patch(`/admin/users/${id}/statut`, { actif });
    Toast.success(actif ? "Compte reactive." : "Compte desactive.");
    await loadUsers();
  } catch (error) {
    Toast.error(error.message);
  }
}

// ------------------------------------------------------------------ Remboursements / réclamations d'un compte

function findUser(id) {
  return adminUsers.find((user) => user.id === id)
    || studentsPage.content.find((user) => user.id === id);
}

function openDetailModal(kicker, title, bodyHtml) {
  document.getElementById("admin-detail-kicker").textContent = kicker;
  document.getElementById("admin-detail-title").textContent = title;
  document.getElementById("admin-detail-body").innerHTML = bodyHtml;
  document.getElementById("admin-detail-modal").classList.add("open");
}

function closeDetailModal() {
  document.getElementById("admin-detail-modal").classList.remove("open");
}

/** Moniteur : indemnités reçues quand un candidat annule une séance (créditées sur son portefeuille). */
async function showMonitorRefunds(user) {
  openDetailModal("Remboursements", user.nom || "Moniteur", `<div class="admin-empty">Chargement...</div>`);
  try {
    const annulations = await Api.get("/annulations");
    const items = annulations.filter((a) => a.moniteurId === user.id && Number(a.indemniteMoniteur || 0) > 0);
    const total = items.filter((a) => a.indemniteValidee).reduce((sum, a) => sum + Number(a.indemniteMoniteur || 0), 0);
    document.getElementById("admin-detail-body").innerHTML = items.length ? `
      <p class="admin-detail-summary">${items.length} indemnite${items.length > 1 ? "s" : ""} - total credite : <strong>${Finance.money(total)}</strong></p>
      <div class="admin-table-wrap">
        <table class="table finance-table">
          <thead><tr><th>Seance</th><th>Candidat</th><th>Montant</th><th>Statut</th><th>Annulee le</th></tr></thead>
          <tbody>
            ${items.map((a) => `
              <tr>
                <td>#${a.reservationId}<small>${Finance.dateTime(a.dateSeance)}</small></td>
                <td>${escapeHtml(a.candidatNom || "-")}</td>
                <td class="finance-amount-credit">${Finance.money(a.indemniteMoniteur)}</td>
                <td>${a.indemniteValidee
                  ? `<span class="badge badge-success">Creditee</span>`
                  : `<span class="badge badge-warning">En attente</span>`}</td>
                <td>${Finance.dateTime(a.dateAnnulation)}</td>
              </tr>`).join("")}
          </tbody>
        </table>
      </div>` : `<div class="admin-empty">Aucun remboursement pour ce moniteur.</div>`;
  } catch (error) {
    document.getElementById("admin-detail-body").innerHTML = `<div class="admin-empty">${escapeHtml(error.message)}</div>`;
  }
}

async function showRefunds(id) {
  const user = findUser(id);
  if (user?.role === "moniteur") {
    return showMonitorRefunds(user);
  }
  openDetailModal("Remboursements", user?.nom || "Candidat", `<div class="admin-empty">Chargement...</div>`);
  try {
    const refunds = await Api.get(`/remboursements/eleve/${id}`);
    const total = refunds.filter((r) => r.statut === "EFFECTUE").reduce((sum, r) => sum + Number(r.montant || 0), 0);
    document.getElementById("admin-detail-body").innerHTML = refunds.length ? `
      <p class="admin-detail-summary">${refunds.length} remboursement${refunds.length > 1 ? "s" : ""} - total rembourse : <strong>${Finance.money(total)}</strong></p>
      <div class="admin-table-wrap">
        <table class="table finance-table">
          <thead><tr><th>Seance</th><th>Montant</th><th>Statut</th><th>Demande</th><th>Rembourse le</th><th>Reference</th></tr></thead>
          <tbody>
            ${refunds.map((r) => `
              <tr>
                <td>#${r.reservationId}<small>${Finance.dateTime(r.dateSeance)}</small></td>
                <td class="finance-amount-credit">${Finance.money(r.montant)}</td>
                <td>${Finance.refundBadge(r.statut)}${r.simule ? `<span class="finance-sim-tag">TEST</span>` : ""}</td>
                <td>${Finance.dateTime(r.dateDemande)}</td>
                <td>${Finance.dateTime(r.dateRemboursement)}</td>
                <td>${escapeHtml(r.referenceTransaction || "-")}</td>
              </tr>`).join("")}
          </tbody>
        </table>
      </div>` : `<div class="admin-empty">Aucun remboursement pour ce candidat.</div>`;
  } catch (error) {
    document.getElementById("admin-detail-body").innerHTML = `<div class="admin-empty">${escapeHtml(error.message)}</div>`;
  }
}

async function showReclamations(id) {
  const user = findUser(id);
  openDetailModal("Reclamations", user?.nom || "Utilisateur", `<div class="admin-empty">Chargement...</div>`);
  try {
    const all = await Api.get("/reclamations");
    // Réclamations faites par ce compte ou le visant.
    const items = all.filter((r) => r.utilisateur_id === id || r.personne_concernee_id === id);
    document.getElementById("admin-detail-body").innerHTML = items.length ? `
      <div class="admin-reclamation-list">
        ${items.map((r) => {
          const parLui = r.utilisateur_id === id;
          const autre = parLui
            ? `Contre : ${escapeHtml(r.personne_concernee_nom || "-")}`
            : `Par : ${escapeHtml(r.utilisateur_nom || "-")}`;
          return `
            <article class="admin-reclamation-item">
              <div class="admin-reclamation-head">
                <strong>${parLui ? "Faite par ce compte" : "Visant ce compte"} - ${autre}</strong>
                <span class="badge ${r.statut === "traitee" ? "badge-success" : "badge-warning"}">${r.statut === "traitee" ? "Traitee" : "Nouvelle"}</span>
              </div>
              <div class="admin-reclamation-meta">
                <span>Recue le ${r.date_creation ? new Date(r.date_creation).toLocaleString("fr-FR") : "-"}</span>
                ${r.reservation_id ? `<span>Seance #${r.reservation_id}</span>` : ""}
              </div>
              <p class="admin-reclamation-reason">${escapeHtml(r.raison)}</p>
            </article>`;
        }).join("")}
      </div>` : `<div class="admin-empty">Aucune reclamation pour ce compte.</div>`;
  } catch (error) {
    document.getElementById("admin-detail-body").innerHTML = `<div class="admin-empty">${escapeHtml(error.message)}</div>`;
  }
}

document.getElementById("close-admin-detail").addEventListener("click", closeDetailModal);
document.getElementById("admin-detail-modal").addEventListener("click", function (event) {
  if (event.target === this) closeDetailModal();
});

ensureAdmin();
document.getElementById("admin-logout-link").addEventListener("click", () => Auth.clear());
document.getElementById("user-search").addEventListener("input", () => {
  renderUsers();
  // Recherche des candidats côté serveur, retour à la première page (anti-rebond 300 ms).
  clearTimeout(studentsSearchTimer);
  studentsSearchTimer = setTimeout(() => {
    loadStudentsPage(0).catch((error) => Toast.error(error.message));
  }, 300);
});
document.getElementById("students-prev").addEventListener("click", () => {
  loadStudentsPage(studentsPage.page - 1).catch((error) => Toast.error(error.message));
});
document.getElementById("students-next").addEventListener("click", () => {
  loadStudentsPage(studentsPage.page + 1).catch((error) => Toast.error(error.message));
});
document.getElementById("open-user-modal-btn").addEventListener("click", openUserModal);
document.getElementById("close-user-modal-btn").addEventListener("click", closeUserModal);
document.getElementById("user-modal").addEventListener("click", function (event) {
  if (event.target === this) {
    closeUserModal();
  }
});
document.querySelectorAll(".admin-profile-option").forEach((button) => {
  button.addEventListener("click", function () {
    document.getElementById("admin-role").value = this.dataset.role;
    updateFormByRole();
  });
});
document.getElementById("admin-formation").addEventListener("change", updateAssignedMonitorPreview);
document.getElementById("admin-photo").addEventListener("change", async function () {
  const file = this.files?.[0];
  if (!file) {
    updatePhotoPreview("");
    return;
  }

  try {
    const photo = await readFileAsDataUrl(file);
    updatePhotoPreview(photo);
  } catch (error) {
    updatePhotoPreview("");
    Toast.error(error.message);
  }
});
document.getElementById("admin-user-form").addEventListener("reset", function () {
  window.setTimeout(() => {
    updatePhotoPreview("");
    updateFormByRole();
  }, 0);
});
document.getElementById("admin-user-form").addEventListener("submit", createUser);
loadFormations()
  .then(loadUsers)
  .catch((error) => Toast.error(error.message))
  .finally(updateFormByRole);
