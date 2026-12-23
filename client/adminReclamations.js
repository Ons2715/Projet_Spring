function ensureAdmin() {
  const user = Auth.get();
  if (!user || (user.role !== "admin" && user.serverRole !== "admin")) {
    Toast.error("Acces reserve a l'administrateur.");
    location.href = "login.html";
  }
}

function attachmentLink(item) {
  if (!item.piece_nom || !item.piece_data) {
    return `<span class="text-muted">Aucune piece jointe</span>`;
  }

  return `<a class="btn btn-outline btn-sm" href="${item.piece_data}" download="${item.piece_nom}">Piece jointe</a>`;
}

function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function isTreated(status) {
  return status === "traitee" || status === "terminee" || status === "en_cours";
}

function formatStatusLabel(status) {
  if (status === "terminee" || status === "traitee") return "traitee";
  if (status === "en_cours") return "en cours";
  return status || "nouvelle";
}

function roleLabel(role) {
  if (role === "eleve") return "Candidat";
  if (role === "moniteur") return "Moniteur";
  if (role === "admin") return "Administrateur";
  return "";
}

/** Bloc "Faite par" / "Contre" : nom, rôle, email et téléphone. */
function partyCard(label, nom, role, email, telephone) {
  return `
    <div class="admin-reclamation-party">
      <span class="admin-reclamation-party-label">${label}${role ? ` - ${roleLabel(role)}` : ""}</span>
      <strong>${escapeHtml(nom || "-")}</strong>
      <span>${email ? `<a href="mailto:${escapeHtml(email)}">${escapeHtml(email)}</a>` : "Email indisponible"}</span>
      <span>${telephone ? `<a href="tel:${escapeHtml(telephone)}">${escapeHtml(telephone)}</a>` : "Telephone indisponible"}</span>
    </div>`;
}

function renderReclamations(items) {
  const list = document.getElementById("reclamation-list");
  const count = document.getElementById("reclamation-count");
  const visibleItems = items.filter((item) => item.utilisateur_nom);
  count.textContent = `${visibleItems.length} reclamation${visibleItems.length > 1 ? "s" : ""}`;

  if (!visibleItems.length) {
    list.innerHTML = `<div class="admin-empty">Aucune reclamation pour le moment.</div>`;
    return;
  }
//permet de rendre la liste des reclamations dans la page adminReclamations.html
  list.innerHTML = visibleItems.map((item) => `
    <article class="admin-reclamation-item">
      <div class="admin-reclamation-head">
        <h3 class="h4">Reclamation #${item.id}</h3>
        <span class="badge ${isTreated(item.statut) ? "badge-success" : "badge-warning"}">${formatStatusLabel(item.statut)}</span>
      </div>
      <div class="admin-reclamation-parties">
        ${partyCard("Faite par", item.utilisateur_nom, item.utilisateur_role, item.utilisateur_email, item.utilisateur_telephone)}
        ${partyCard("Contre", item.personne_concernee_nom, item.personne_concernee_role, item.personne_concernee_email, item.personne_concernee_telephone)}
      </div>
      <div class="admin-reclamation-meta">
        <span>Reclamation recue : ${item.date_creation ? new Date(item.date_creation).toLocaleString("fr-FR") : "-"}</span>
        <span>${item.reservation_id ? `Seance concernee : #${item.reservation_id}` : "Sans reservation"}</span>
      </div>
      <p class="admin-reclamation-reason">${escapeHtml(item.raison)}</p>
      <div class="admin-reclamation-actions">
        ${attachmentLink(item)}
        <div class="admin-reclamation-treat-action">
          ${
            isTreated(item.statut)
              ? `<button class="btn btn-outline btn-sm" type="button" disabled>Traitee</button>`
              : `<button class="btn btn-primary btn-sm" type="button" onclick="treatReclamation(${item.id})">Traiter</button>`
          }
        </div>
      </div>
    </article>
  `).join("");
}

async function loadReclamations() {
  const items = await Api.get("/reclamations");
  renderReclamations(items);
}

async function treatReclamation(id) {
  try {
    await Api.patch(`/reclamations/${id}/traiter`);
    Toast.success("Reclamation traitee.");
    await loadReclamations();
  } catch (error) {
    Toast.error(error.message);
  }
}

ensureAdmin();
document.getElementById("admin-logout-link").addEventListener("click", () => Auth.clear());
loadReclamations().catch((error) => Toast.error(error.message));
