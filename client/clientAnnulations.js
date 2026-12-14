// Espace candidat : annulation d'une seance avec apercu du remboursement (calcule par le serveur),
// historique des remboursements et notifications.
let clientCancelReservationId = null;

function canUseCandidateApi() {
  const current = Auth.get();
  return Boolean(current && Auth.getToken() && (current.role === "eleve" || current.role === "student" || current.serverRole === "eleve"));
}

async function openClientCancel(reservationId) {
  clientCancelReservationId = reservationId;
  const content = document.getElementById("client-cancel-content");
  const confirmBtn = document.getElementById("confirm-client-cancel-btn");
  confirmBtn.disabled = true;
  content.innerHTML = `<p class="text-muted">Calcul du remboursement en cours...</p>`;
  document.getElementById("client-cancel-modal").classList.add("open");

  try {
    const apercu = await Api.get(`/annulations/reservations/${reservationId}/apercu`);
    if (!apercu.annulable) {
      content.innerHTML = `<p class="form-error">${Finance.escape(apercu.raisonNonAnnulable || "Cette seance ne peut pas etre annulee.")}</p>`;
      return;
    }
    content.innerHTML = `
      <p class="text-muted">Seance du <strong>${Finance.dateTime(apercu.dateSeance)}</strong></p>
      <div class="finance-breakdown">
        <div class="finance-row"><span>Delai restant avant la seance</span><strong>${Finance.delay(apercu.delaiMinutes)}</strong></div>
        <div class="finance-row"><span>Montant paye</span><strong>${Finance.money(apercu.montantSeance)}</strong></div>
        <div class="finance-row finance-fee"><span>Frais d'annulation (${apercu.pourcentageFrais} %)</span><strong>- ${Finance.money(apercu.fraisAnnulation)}</strong></div>
        <div class="finance-row finance-total"><span>Montant rembourse (${apercu.pourcentageRemboursement} %)</span><strong>${Finance.money(apercu.montantRemboursement)}</strong></div>
      </div>
      ${apercu.paiementTrouve ? "" : `<p class="finance-note">Aucun paiement confirme n'est associe a cette seance : aucun montant ne sera rembourse.</p>`}
      <p class="finance-note">Le remboursement est effectue sur le moyen de paiement initial. Son statut sera visible dans l'historique des remboursements.</p>`;
    confirmBtn.disabled = false;
  } catch (error) {
    content.innerHTML = `<p class="form-error">${Finance.escape(error.message)}</p>`;
  }
}

function closeClientCancel() {
  clientCancelReservationId = null;
  document.getElementById("client-cancel-modal").classList.remove("open");
}

async function confirmClientCancel() {
  if (!clientCancelReservationId) return;
  const confirmBtn = document.getElementById("confirm-client-cancel-btn");
  confirmBtn.disabled = true;
  try {
    const result = await Api.post(`/annulations/reservations/${clientCancelReservationId}/candidat`, {});
    const refund = result.remboursement;
    Toast.success(Number(result.montantRemboursement) > 0
      ? `Seance annulee. Remboursement de ${Finance.money(result.montantRemboursement)} : ${refund ? refund.statut.replace("_", " ").toLowerCase() : "en attente"}.`
      : "Seance annulee.");
    closeClientCancel();
    if (typeof renderHistory === "function") await renderHistory();
    await loadClientRefunds();
  } catch (error) {
    Toast.error(error.message);
    confirmBtn.disabled = false;
  }
}

async function loadCancelPolicy() {
  const el = document.getElementById("client-cancel-policy");
  if (!el) return;
  try {
    const p = await Api.get("/annulations/politique");
    el.innerHTML = `Regles d'annulation : plus de ${p.seuilRemboursementTotalHeures} h avant la seance, ${p.pourcentageRemboursementTotal} % rembourse ;
      entre ${p.seuilRemboursementPartielHeures} h et ${p.seuilRemboursementTotalHeures} h, ${p.pourcentageRemboursementPartiel} % ;
      moins de ${p.seuilRemboursementPartielHeures} h, ${p.pourcentageRemboursementTardif} %.
      Seance annulee par le moniteur : ${p.pourcentageRemboursementAnnulationMoniteur} % rembourse. Absence : aucun remboursement.
      ${p.passerelleSimulee ? `<span class="finance-sim-tag">PAIEMENTS EN MODE TEST</span>` : ""}`;
  } catch {
    el.textContent = "";
  }
}

async function loadClientRefunds() {
  const list = document.getElementById("client-refund-list");
  const count = document.getElementById("client-refund-count");
  if (!list) return;
  if (!canUseCandidateApi()) {
    document.getElementById("client-refunds-card").hidden = true;
    return;
  }
  try {
    const refunds = await Api.get("/remboursements/me");
    count.textContent = String(refunds.length);
    if (!refunds.length) {
      list.innerHTML = `<div class="finance-empty">Aucun remboursement pour le moment.</div>`;
      return;
    }
    list.innerHTML = `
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
              <td>${Finance.escape(r.referenceTransaction || "-")}</td>
            </tr>`).join("")}
        </tbody>
      </table>`;
  } catch (error) {
    list.innerHTML = `<div class="finance-empty">${Finance.escape(error.message)}</div>`;
  }
}

async function loadServerNotifications() {
  const card = document.getElementById("client-notifications-card");
  const list = document.getElementById("client-notification-list");
  const count = document.getElementById("client-notification-count");
  if (!card || !list || !count) return;
  try {
    const items = await Api.get("/notifications/me");
    const recent = items.slice(0, 6);
    count.textContent = String(items.filter((n) => !n.lue).length);
    card.hidden = recent.length === 0;
    list.innerHTML = recent.map((n) => {
      const dt = new Date(n.dateCreation);
      return `
        <article class="history-item">
          <div class="history-date">
            <span>${String(dt.getDate()).padStart(2, "0")}</span>
            <small>${dt.toLocaleDateString("fr-FR", { month: "short", year: "numeric" })}</small>
          </div>
          <div class="history-content">
            <h3>${Finance.escape(n.titre)}</h3>
            <p>${Finance.escape(n.message)}</p>
          </div>
          ${n.lue ? "" : `<button class="btn btn-ghost btn-sm" type="button" onclick="markNotificationRead(${Number(n.id)})">Marquer lu</button>`}
        </article>`;
    }).join("");
  } catch {
    card.hidden = true;
  }
}

async function markNotificationRead(id) {
  try {
    await Api.patch(`/notifications/${id}/lue`);
    await loadServerNotifications();
  } catch (error) {
    Toast.error(error.message);
  }
}

document.addEventListener("DOMContentLoaded", () => {
  const modal = document.getElementById("client-cancel-modal");
  if (!modal) return;
  document.getElementById("close-client-cancel-modal").addEventListener("click", closeClientCancel);
  document.getElementById("back-client-cancel-btn").addEventListener("click", closeClientCancel);
  document.getElementById("confirm-client-cancel-btn").addEventListener("click", confirmClientCancel);
  modal.addEventListener("click", (event) => { if (event.target === modal) closeClientCancel(); });
  if (canUseCandidateApi()) {
    loadCancelPolicy();
    loadClientRefunds();
  } else {
    const card = document.getElementById("client-refunds-card");
    if (card) card.hidden = true;
  }
});
