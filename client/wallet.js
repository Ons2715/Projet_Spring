const isEmbedded = new URLSearchParams(window.location.search).get('embedded') === '1';
if (isEmbedded) {
  document.body.classList.add('embedded');
}

// "formation" (par défaut) : paiement de l'inscription ; "seance" : paiement d'une séance de conduite.
const walletMode = new URLSearchParams(window.location.search).get('mode') === 'seance' ? 'seance' : 'formation';

let currentStep = 1;
let selectedMethod = null;
let selectedAmount = normalizeAmount(new URLSearchParams(window.location.search).get('amount')) || 90;
let selectedFormation = new URLSearchParams(window.location.search).get('formation') || 'Formation EduCar';

const fmt = (n) => Number(n).toLocaleString('fr-TN', { minimumFractionDigits: 0, maximumFractionDigits: 2 }) + ' DT';

function getEl(id) {
  return document.getElementById(id);
}

/** Montant passé dans l'URL ("60", "60.00", "60,5") : les décimales sont conservées. */
function normalizeAmount(rawValue) {
  const value = Number(String(rawValue || '').replace(',', '.').replace(/[^\d.]/g, ''));
  return Number.isFinite(value) ? value : 0;
}

if (walletMode === 'seance') {
  getEl('wallet-title').textContent = 'Paiement de la seance';
  getEl('sum-formation-label').textContent = 'Seance';
}

function selectMethod(label, hint) {
  selectedMethod = { label, hint };
  getEl('header-subtitle').textContent = label;
  getEl('step2-subtitle').textContent = label + ' - Verifiez votre paiement';
  updateSummary();
  goStep(2);
}

function updateSummary() {
  getEl('sum-method').textContent = selectedMethod?.label ?? '-';
  getEl('sum-formation').textContent = selectedFormation;
  getEl('sum-total').textContent = fmt(selectedAmount);
  const btn = getEl('btn-step2');
  btn.textContent = `Continuer - ${fmt(selectedAmount)}`;
}

function fmtCardNum() {
  const v = getEl('card-num').value.replace(/\D/g, '').slice(0, 16);
  getEl('card-num').value = v.match(/.{1,4}/g)?.join(' ') ?? v;
  updateCard();
}

function fmtExpiry() {
  let v = getEl('card-expiry').value.replace(/\D/g, '').slice(0, 4);
  if (v.length > 2) v = v.slice(0, 2) + '/' + v.slice(2);
  getEl('card-expiry').value = v;
  updateCard();
}

function updateCard() {
  const num = getEl('card-num').value || '**** **** **** ****';
  const name = getEl('card-name').value.toUpperCase() || 'VOTRE NOM';
  const expiry = getEl('card-expiry').value || 'MM/AA';
  const cvv = getEl('card-cvv').value || '***';
  getEl('card-num-disp').textContent = num;
  getEl('card-name-disp').textContent = name;
  getEl('card-exp-disp').textContent = expiry;
  getEl('card-cvv-disp').textContent = cvv;

  const filled = getEl('card-num').value.replace(/\s/g, '').length === 16
    && getEl('card-name').value.trim().length > 1
    && getEl('card-expiry').value.length === 5
    && getEl('card-cvv').value.length === 3;

  const btn = getEl('btn-confirm');
  btn.disabled = !filled;
  btn.textContent = filled ? `Confirmer ${fmt(selectedAmount)}` : 'Confirmer';
}

function flipCard(flipped) {
  getEl('card-preview').classList.toggle('flipped', flipped);
}

async function finalizeSelectedFormation() {
  const formationId = Number(sessionStorage.getItem("selectedFormationId"));
  const formation = sessionStorage.getItem("selectedFormation") || selectedFormation;
  if (!formationId) throw new Error("La formation choisie est introuvable. Revenez à la sélection.");

  const pending = JSON.parse(sessionStorage.getItem("pendingRegistration") || "null");
  if (pending) {
    if (!pending.photo) throw new Error("La photo de profil est manquante. Revenez à l'inscription.");
    const result = await Api.post("/auth/register", {
      firstName: pending.firstName,
      lastName: pending.lastName,
      email: pending.email,
      telephone: pending.telephone,
      adresse: pending.adresse,
      password: pending.password,
      formationId,
      photo: pending.photo
    });
    result.user.formation = formation;
    result.user.formation_nom = formation;
    result.user.photo = pending.photo;
    result.user.avatar = pending.photo;
    Auth.set(result.user);
    Auth.setToken(result.token);
    ProfilePhotos.set(result.user.email, pending.photo);
    sessionStorage.removeItem("pendingRegistration");
  } else {
    const user = Auth.get();
    if (!user || !user.id || !Auth.getToken()) throw new Error("Connectez-vous ou créez un compte avant de continuer.");
    await Api.put(`/students/${user.id}/formation`, { formationId });
    user.formation = formation;
    user.formation_nom = formation;
    Auth.set(user);
  }
}

async function handleConfirmPayment() {
  const btn = getEl('btn-confirm');
  const error = getEl('payment-error');
  error.textContent = "";
  btn.classList.add('loading');
  btn.textContent = 'Traitement...';
  btn.disabled = true;
  try {
    await new Promise((resolve) => setTimeout(resolve, 900));
    if (walletMode === 'seance') {
      await payerSeance();
      return;
    }
    await finalizeSelectedFormation();
    getEl('success-amount').textContent = fmt(selectedAmount);
    getEl('success-method').textContent = `${selectedFormation} - ${selectedMethod?.label ?? ''}`;
    goStep(4);
    window.setTimeout(() => {
      if (currentStep === 4) goClientSpace();
    }, 1800);
  } catch (err) {
    // Email déjà utilisé : l'erreur concerne le formulaire d'inscription, on y renvoie l'utilisateur.
    if (walletMode === 'formation' && err.status === 409 && sessionStorage.getItem("pendingRegistration")) {
      sessionStorage.setItem("registerError", err.message || "Cette adresse email existe déjà.");
      top.location.href = "login.html#register";
      return;
    }
    error.textContent = err.message || "Le paiement ou l'inscription n'a pas pu être finalisé.";
    btn.classList.remove('loading');
    btn.textContent = `Réessayer ${fmt(selectedAmount)}`;
    btn.disabled = false;
  }
}

/**
 * Séance de conduite : la réservation préparée par la page de planification (sessionStorage
 * "pendingBooking") est créée AVEC la carte ; le serveur encaisse et refuse la réservation
 * si le paiement échoue. La page parente récupère ensuite le voucher.
 */
async function payerSeance() {
  const pending = JSON.parse(sessionStorage.getItem('pendingBooking') || 'null');
  if (!pending) {
    throw new Error('Seance introuvable. Fermez cette fenetre et choisissez de nouveau votre creneau.');
  }
  const booking = await Api.post('/bookings', {
    ...pending,
    paiement: {
      titulaire: getEl('card-name').value.trim(),
      numero: getEl('card-num').value.replace(/\s/g, ''),
      expiration: getEl('card-expiry').value.trim(),
      cvv: getEl('card-cvv').value.trim()
    }
  });
  sessionStorage.removeItem('pendingBooking');

  const montant = booking?.paiement?.montant ?? selectedAmount;
  getEl('success-text').innerHTML = `Votre paiement de <strong>${fmt(montant)}</strong> a ete valide. `
    + `Votre seance est reservee : le voucher se telecharge automatiquement.`;
  getEl('success-method').textContent = `${selectedFormation} - ${selectedMethod?.label ?? ''}`;
  getEl('success-btn').textContent = 'Fermer';
  getEl('success-btn').onclick = closeModal;
  goStep(4);

  if (window.parent && window.parent !== window) {
    window.parent.postMessage({ type: 'EduCar-seance-paid', reservationId: booking?.id ?? null }, '*');
  }
}

function goClientSpace() {
  top.location.href = 'dashboardClient.html';
}

function goStep(n) {
  currentStep = n;
  [1, 2, 3, 4].forEach((i) => {
    getEl('step-' + i).style.display = i === n ? '' : 'none';
  });
  getEl('progress-bar').style.display = n === 4 ? 'none' : '';
  updateProgress(n);
}

function updateProgress(n) {
  [1, 2, 3].forEach((i) => {
    const dot = getEl('step-dot-' + i);
    dot.classList.toggle('active', n === i);
    dot.classList.toggle('done', n > i);
    const dotEl = dot.querySelector('.rm-progress-dot');
    dotEl.textContent = n > i ? 'OK' : i;
  });
  [1, 2].forEach((i) => {
    const line = getEl('line-' + i);
    if (line) line.classList.toggle('done', n > i + 1);
  });
}

function closeModal() {
  if (isEmbedded && window.parent && window.parent !== window) {
    window.parent.postMessage({ type: 'EduCar-wallet-close' }, '*');
    return;
  }
  getEl('overlay').style.display = 'none';
}

getEl('overlay').addEventListener('click', function closeOnBackdrop(e) {
  if (e.target === this) closeModal();
});
