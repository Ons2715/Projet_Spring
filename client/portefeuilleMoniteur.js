// Portefeuille du moniteur connecte : le serveur ne renvoie que le portefeuille de la session.
function ensureMonitor() {
  const user = Auth.get();
  if (!user || !Auth.getToken() || (user.role !== "moniteur" && user.role !== "monitor" && user.serverRole !== "moniteur")) {
    Toast.error("Acces reserve aux moniteurs.");
    location.href = "login.html";
    return false;
  }
  return true;
}

function renderIndemnities(items) {
  document.getElementById("wallet-indemnity-count").textContent = String(items.length);
  const el = document.getElementById("wallet-indemnities");
  if (!items.length) {
    el.innerHTML = `<div class="finance-empty">Aucune indemnite pour le moment.</div>`;
    return;
  }
  el.innerHTML = `
    <table class="table finance-table">
      <thead><tr><th>Seance</th><th>Candidat</th><th>Motif</th><th>Prix seance</th><th>Indemnite</th><th>Date</th></tr></thead>
      <tbody>${items.map((a) => `
        <tr>
          <td>#${a.reservationId}<small>${Finance.dateTime(a.dateSeance)}</small></td>
          <td>${Finance.escape(a.candidatNom || "-")}</td>
          <td>${a.type === "ABSENCE" ? "Absence du candidat" : `Annulation tardive (${a.pourcentageRemboursement} % rembourse)`}</td>
          <td>${Finance.money(a.montantSeance)}</td>
          <td class="finance-amount-credit">+ ${Finance.money(a.indemniteMoniteur)}</td>
          <td>${Finance.dateTime(a.dateAnnulation)}</td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

function renderTransactions(items) {
  const el = document.getElementById("wallet-transactions");
  if (!items.length) {
    el.innerHTML = `<div class="finance-empty">Aucune transaction.</div>`;
    return;
  }
  el.innerHTML = `
    <table class="table finance-table">
      <thead><tr><th>Date</th><th>Type</th><th>Description</th><th>Montant</th><th>Solde apres</th></tr></thead>
      <tbody>${items.map((t) => `
        <tr>
          <td>${Finance.dateTime(t.dateTransaction)}</td>
          <td>${t.type === "CREDIT" ? `<span class="badge badge-success">Credit</span>` : `<span class="badge badge-warning">Versement</span>`}</td>
          <td>${Finance.escape(t.description)}</td>
          <td class="${t.type === "CREDIT" ? "finance-amount-credit" : "finance-amount-debit"}">${t.type === "CREDIT" ? "+" : "-"} ${Finance.money(t.montant)}</td>
          <td>${Finance.money(t.soldeApres)}</td>
        </tr>`).join("")}
      </tbody>
    </table>`;
}

async function loadWallet() {
  try {
    const detail = await Api.get("/portefeuilles/me");
    document.getElementById("wallet-balance").textContent = Finance.money(detail.portefeuille.soldeDisponible);
    document.getElementById("wallet-credited").textContent = Finance.money(detail.portefeuille.montantTotalCredite);
    document.getElementById("wallet-paid").textContent = Finance.money(detail.portefeuille.montantTotalVerse);
    renderIndemnities(detail.indemnites || []);
    renderTransactions(detail.transactions || []);
  } catch (error) {
    Toast.error(error.message);
  }
}

document.getElementById("wallet-logout-link").addEventListener("click", () => Auth.clear());
if (ensureMonitor()) loadWallet();
