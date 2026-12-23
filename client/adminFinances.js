// Administration des annulations, remboursements, portefeuilles et versements.
// Tous les montants affiches proviennent du serveur ; le seul montant saisi (versement) est controle cote serveur.
const state = { annulations: [], remboursements: [], portefeuilles: [], versements: [] };
let payoutMonitorId = null;
let manualRefundId = null;

function ensureAdmin() {
  const user = Auth.get();
  if (!user || (user.role !== "admin" && user.serverRole !== "admin")) {
    Toast.error("Acces reserve a l'administrateur.");
    location.href = "login.html";
    return false;
  }
  return true;
}

function emptyRow(text) {
  return `<div class="finance-empty">${text}</div>`;
}

// ----------------------------------------------------------------- Annulations
function renderCancellations() {
  const filter = document.getElementById("cancel-filter").value;
  const items = state.annulations.filter((a) => {
    if (!filter) return true;
    if (filter === "ABSENCE") return a.type === "ABSENCE";
    return a.type === "ANNULATION" && a.annulePar === filter;
  });
  const el = document.getElementById("cancellations-table");
  if (!items.length) { el.innerHTML = emptyRow("Aucune annulation."); return; }
  el.innerHTML = `
    <table class="table finance-table">
      <thead><tr><th>Seance</th><th>Candidat / Moniteur</th><th>Annulee par</th><th>Motif</th><th>Delai</th><th>Prix</th><th>Rembourse</th><th>Indemnite</th><th>Remboursement</th></tr></thead>
      <tbody>${items.map((a) => `
        <tr>
          <td>#${a.reservationId}<small>${Finance.dateTime(a.dateSeance)}</small></td>
          <td>${Finance.escape(a.candidatNom || "-")}<small>${Finance.escape(a.moniteurNom || "-")}</small></td>
          <td>${Finance.cancelledBy(a)}<small>${Finance.escape(a.auteurNom || "")} - ${Finance.dateTime(a.dateAnnulation)}</small></td>
          <td>${Finance.escape(a.motif || "-")}</td>
          <td>${a.delaiMinutes >= 0 ? Finance.delay(a.delaiMinutes) + " avant" : "apres l'heure"}</td>
          <td>${Finance.money(a.montantSeance)}</td>
          <td>${Finance.money(a.montantRemboursement)}<small>${a.pourcentageRemboursement} %</small></td>
          <td>${renderIndemnite(a)}</td>
          <td>${a.remboursement ? Finance.refundBadge(a.remboursement.statut) : "-"}</td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

function renderIndemnite(a) {
  if (!(Number(a.indemniteMoniteur) > 0)) return Finance.money(0);
  const montant = `<span class="finance-amount-credit">${Finance.money(a.indemniteMoniteur)}</span>`;
  if (a.indemniteValidee) return `${montant}<small>Validee - creditee au moniteur</small>`;
  return `${montant}<small>En attente de validation</small>
    <div class="finance-actions"><button class="btn btn-primary btn-sm" type="button" onclick="validateIndemnity(${a.id})">Valider l'indemnite</button></div>`;
}

async function validateIndemnity(id) {
  try {
    await Api.post(`/annulations/${id}/indemnite/valider`, {});
    Toast.success("Indemnite validee et creditee au portefeuille du moniteur.");
    await loadAll();
  } catch (error) {
    Toast.error(error.message);
  }
}

// ----------------------------------------------------------------- Remboursements
function renderRefunds() {
  const filter = document.getElementById("refund-filter").value;
  const items = state.remboursements.filter((r) => !filter || r.statut === filter);
  const el = document.getElementById("refunds-table");
  if (!items.length) { el.innerHTML = emptyRow("Aucun remboursement."); return; }
  el.innerHTML = `
    <table class="table finance-table">
      <thead><tr><th>#</th><th>Candidat</th><th>Seance</th><th>Montant</th><th>Statut</th><th>Demande</th><th>Effectue le</th><th>Reference / passerelle</th><th>Actions</th></tr></thead>
      <tbody>${items.map((r) => `
        <tr>
          <td>${r.id}</td>
          <td>${Finance.escape(r.candidatNom || "-")}</td>
          <td>#${r.reservationId}<small>${Finance.dateTime(r.dateSeance)}</small></td>
          <td>${Finance.money(r.montant)}</td>
          <td>${Finance.refundBadge(r.statut)}${r.simule ? `<span class="finance-sim-tag">SIMULE</span>` : ""}<small>${Finance.escape(r.messagePasserelle || "")}</small></td>
          <td>${Finance.dateTime(r.dateDemande)}</td>
          <td>${Finance.dateTime(r.dateRemboursement)}</td>
          <td>${Finance.escape(r.referenceTransaction || "-")}<small>${Finance.escape(r.passerelle || "")} - ${r.tentatives} tentative(s)</small></td>
          <td>${r.statut === "EFFECTUE" ? "" : `
            <div class="finance-actions">
              ${r.tentatives > 0
                ? `<button class="btn btn-outline btn-sm" type="button" onclick="retryRefund(${r.id})">Relancer</button>`
                : `<button class="btn btn-primary btn-sm" type="button" onclick="validateRefund(${r.id})">Valider</button>`}
              <button class="btn btn-ghost btn-sm" type="button" onclick="openManualRefund(${r.id})">Confirmer manuellement</button>
            </div>`}</td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

async function validateRefund(id) {
  try {
    const r = await Api.post(`/remboursements/${id}/valider`, {});
    Toast[r.statut === "EFFECTUE" ? "success" : "error"](`Remboursement #${id} : ${r.statut}`);
    await loadAll();
  } catch (error) {
    Toast.error(error.message);
  }
}

async function retryRefund(id) {
  try {
    const r = await Api.post(`/remboursements/${id}/relancer`, {});
    Toast[r.statut === "EFFECTUE" ? "success" : "error"](`Remboursement #${id} : ${r.statut}`);
    await loadAll();
  } catch (error) {
    Toast.error(error.message);
  }
}

function openManualRefund(id) {
  manualRefundId = id;
  document.getElementById("manual-refund-form").reset();
  document.getElementById("manual-refund-modal").classList.add("open");
}

function closeManualRefund() {
  manualRefundId = null;
  document.getElementById("manual-refund-modal").classList.remove("open");
}

async function submitManualRefund(event) {
  event.preventDefault();
  if (!manualRefundId) return;
  try {
    await Api.post(`/remboursements/${manualRefundId}/confirmer`, {
      referenceTransaction: document.getElementById("manual-refund-reference").value.trim()
    });
    Toast.success("Remboursement confirme.");
    closeManualRefund();
    await loadAll();
  } catch (error) {
    Toast.error(error.message);
  }
}

// ----------------------------------------------------------------- Portefeuilles
function renderWallets() {
  const el = document.getElementById("wallets-table");
  if (!state.portefeuilles.length) { el.innerHTML = emptyRow("Aucun moniteur."); return; }
  el.innerHTML = `
    <table class="table finance-table">
      <thead><tr><th>Moniteur</th><th>Solde du</th><th>Total indemnites</th><th>Total verse</th><th>Actions</th></tr></thead>
      <tbody>${state.portefeuilles.map((p) => `
        <tr>
          <td>${Finance.escape(p.moniteurNom || "-")}<small>${Finance.escape(p.moniteurEmail || "")}</small></td>
          <td class="finance-amount-credit">${Finance.money(p.soldeDisponible)}</td>
          <td>${Finance.money(p.montantTotalCredite)}</td>
          <td>${Finance.money(p.montantTotalVerse)}</td>
          <td><div class="finance-actions">
            <button class="btn btn-outline btn-sm" type="button" onclick="showWalletDetail(${p.moniteurId})">Historique</button>
            <button class="btn btn-primary btn-sm" type="button" ${Number(p.soldeDisponible) > 0 ? "" : "disabled"} onclick="openPayout(${p.moniteurId})">Enregistrer un versement</button>
          </div></td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

async function showWalletDetail(moniteurId) {
  const el = document.getElementById("wallet-detail");
  try {
    const detail = await Api.get(`/portefeuilles/${moniteurId}`);
    const tx = detail.transactions || [];
    el.innerHTML = `
      <div class="section-header" style="margin-top:10px;">
        <h3 class="h4">Transactions - ${Finance.escape(detail.portefeuille.moniteurNom || "")}</h3>
        <button class="btn btn-ghost btn-sm" type="button" onclick="document.getElementById('wallet-detail').innerHTML=''">Fermer</button>
      </div>
      ${tx.length ? `
      <table class="table finance-table">
        <thead><tr><th>Date</th><th>Type</th><th>Description</th><th>Montant</th><th>Solde apres</th></tr></thead>
        <tbody>${tx.map((t) => `
          <tr>
            <td>${Finance.dateTime(t.dateTransaction)}</td>
            <td>${t.type === "CREDIT" ? `<span class="badge badge-success">Credit</span>` : `<span class="badge badge-warning">Debit</span>`}</td>
            <td>${Finance.escape(t.description)}</td>
            <td class="${t.type === "CREDIT" ? "finance-amount-credit" : "finance-amount-debit"}">${t.type === "CREDIT" ? "+" : "-"} ${Finance.money(t.montant)}</td>
            <td>${Finance.money(t.soldeApres)}</td>
          </tr>`).join("")}
        </tbody>
      </table>` : emptyRow("Aucune transaction.")}`;
    el.scrollIntoView({ behavior: "smooth", block: "start" });
  } catch (error) {
    Toast.error(error.message);
  }
}

function openPayout(moniteurId) {
  const wallet = state.portefeuilles.find((p) => p.moniteurId === moniteurId);
  if (!wallet) return;
  payoutMonitorId = moniteurId;
  document.getElementById("payout-form").reset();
  document.getElementById("payout-monitor-label").textContent = `Moniteur : ${wallet.moniteurNom}`;
  document.getElementById("payout-amount").max = wallet.soldeDisponible;
  document.getElementById("payout-hint").textContent = `Solde du : ${Finance.money(wallet.soldeDisponible)} (maximum).`;
  document.getElementById("payout-modal").classList.add("open");
}

function closePayout() {
  payoutMonitorId = null;
  document.getElementById("payout-modal").classList.remove("open");
}

async function submitPayout(event) {
  event.preventDefault();
  if (!payoutMonitorId) return;
  const btn = document.getElementById("payout-submit");
  btn.disabled = true;
  try {
    const v = await Api.post(`/portefeuilles/${payoutMonitorId}/versements`, {
      montant: document.getElementById("payout-amount").value,
      reference: document.getElementById("payout-reference").value.trim(),
      description: document.getElementById("payout-description").value.trim()
    });
    Toast.success(`Versement de ${Finance.money(v.montant)} enregistre (ref. ${v.reference}).`);
    closePayout();
    await loadAll();
  } catch (error) {
    Toast.error(error.message);
  } finally {
    btn.disabled = false;
  }
}

// ----------------------------------------------------------------- Versements
function renderPayouts() {
  const el = document.getElementById("payouts-table");
  if (!state.versements.length) { el.innerHTML = emptyRow("Aucun versement enregistre."); return; }
  el.innerHTML = `
    <table class="table finance-table">
      <thead><tr><th>Date</th><th>Moniteur</th><th>Montant</th><th>Reference</th><th>Description</th><th>Enregistre par</th></tr></thead>
      <tbody>${state.versements.map((v) => `
        <tr>
          <td>${Finance.dateTime(v.dateVersement)}</td>
          <td>${Finance.escape(v.moniteurNom || "-")}</td>
          <td class="finance-amount-debit">${Finance.money(v.montant)}</td>
          <td>${Finance.escape(v.reference)}</td>
          <td>${Finance.escape(v.description || "-")}</td>
          <td>${Finance.escape(v.enregistreParNom || "-")}</td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

// ----------------------------------------------------------------- Chargement
function renderStats() {
  const pending = state.remboursements.filter((r) => r.statut !== "EFFECTUE").length;
  const refunded = state.remboursements.filter((r) => r.statut === "EFFECTUE").reduce((s, r) => s + Number(r.montant), 0);
  const due = state.portefeuilles.reduce((s, p) => s + Number(p.soldeDisponible), 0);
  document.getElementById("stat-cancellations").textContent = String(state.annulations.length);
  document.getElementById("stat-refunds-pending").textContent = String(pending);
  document.getElementById("stat-refunded").textContent = Finance.money(refunded);
  document.getElementById("stat-due").textContent = Finance.money(due);
}

async function loadAll() {
  try {
    const [annulations, remboursements, portefeuilles, versements] = await Promise.all([
      Api.get("/annulations"),
      Api.get("/remboursements"),
      Api.get("/portefeuilles"),
      Api.get("/portefeuilles/versements")
    ]);
    Object.assign(state, { annulations, remboursements, portefeuilles, versements });
    renderStats();
    renderCancellations();
    renderRefunds();
    renderWallets();
    renderPayouts();
  } catch (error) {
    Toast.error(error.message);
  }
}

async function loadGatewayTag() {
  try {
    const p = await Api.get("/annulations/politique");
    if (p.passerelleSimulee) {
      document.getElementById("admin-gateway-tag").innerHTML =
        `<span class="finance-sim-tag">PASSERELLE SIMULEE - AUCUN MOUVEMENT BANCAIRE REEL</span>`;
    }
  } catch { /* ignore */ }
}

function selectTab(name) {
  document.querySelectorAll(".finance-tab").forEach((b) => b.classList.toggle("active", b.dataset.tab === name));
  ["annulations", "remboursements", "portefeuilles", "versements"].forEach((t) => {
    document.getElementById(`tab-${t}`).hidden = t !== name;
  });
}

if (ensureAdmin()) {
  document.querySelectorAll(".finance-tab").forEach((b) => b.addEventListener("click", () => selectTab(b.dataset.tab)));
  document.getElementById("cancel-filter").addEventListener("change", renderCancellations);
  document.getElementById("refund-filter").addEventListener("change", renderRefunds);
  document.getElementById("payout-form").addEventListener("submit", submitPayout);
  document.getElementById("close-payout-modal").addEventListener("click", closePayout);
  document.getElementById("cancel-payout-modal").addEventListener("click", closePayout);
  document.getElementById("manual-refund-form").addEventListener("submit", submitManualRefund);
  document.getElementById("close-manual-refund-modal").addEventListener("click", closeManualRefund);
  document.getElementById("cancel-manual-refund-modal").addEventListener("click", closeManualRefund);
  document.getElementById("admin-logout-link").addEventListener("click", () => Auth.clear());
  loadGatewayTag();
  loadAll();
}
