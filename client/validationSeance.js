// Validation de seance par le moniteur : scan du QR code du voucher (camera ou photo) ou saisie du code.
// Le serveur verifie : seance attribuee au moniteur connecte, code exact, fenetre horaire, non deja validee.
let scanStream = null;
let scanTimer = null;
let detector = null;
let submitting = false;
let lastScanned = "";
let lastScannedAt = 0;

function ensureMonitor() {
  const user = Auth.get();
  if (!user || !Auth.getToken() || (user.role !== "moniteur" && user.role !== "monitor" && user.serverRole !== "moniteur")) {
    Toast.error("Acces reserve aux moniteurs.");
    location.href = "login.html";
    return false;
  }
  return true;
}

function setStatus(text) {
  document.getElementById("scanner-status").textContent = text;
}

// ----------------------------------------------------------------- Decodage QR
async function createDetector() {
  if ("BarcodeDetector" in window) {
    try {
      const formats = await window.BarcodeDetector.getSupportedFormats();
      if (formats.includes("qr_code")) return new window.BarcodeDetector({ formats: ["qr_code"] });
    } catch { /* repli sur jsQR */ }
  }
  return null;
}

/** Decode un QR depuis une source image (video, image) via BarcodeDetector ou jsQR. */
async function decodeFrom(source, width, height) {
  if (detector) {
    try {
      const codes = await detector.detect(source);
      if (codes.length) return codes[0].rawValue;
    } catch { /* on tente jsQR */ }
  }
  if (typeof jsQR !== "function") return null;
  const canvas = document.createElement("canvas");
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext("2d", { willReadFrequently: true });
  ctx.drawImage(source, 0, 0, width, height);
  const data = ctx.getImageData(0, 0, width, height);
  const result = jsQR(data.data, width, height, { inversionAttempts: "dontInvert" });
  return result ? result.data : null;
}

// ----------------------------------------------------------------- Camera
async function startScan() {
  if (!navigator.mediaDevices?.getUserMedia) {
    setStatus("Camera indisponible dans ce navigateur : importez une photo du QR ou saisissez le code.");
    return;
  }
  try {
    scanStream = await navigator.mediaDevices.getUserMedia({
      video: { facingMode: { ideal: "environment" }, width: { ideal: 1280 }, height: { ideal: 720 } },
      audio: false
    });
  } catch (error) {
    setStatus(error.name === "NotAllowedError"
      ? "Acces a la camera refuse. Autorisez-le dans le navigateur ou saisissez le code."
      : "Impossible d'ouvrir la camera. Importez une photo du QR ou saisissez le code.");
    return;
  }
  const video = document.getElementById("scanner-video");
  video.srcObject = scanStream;
  await video.play();
  document.getElementById("scanner-frame").classList.add("active");
  document.getElementById("start-scan-btn").hidden = true;
  document.getElementById("stop-scan-btn").hidden = false;
  setStatus("Placez le QR code du voucher dans le cadre.");
  scanLoop();
}

function stopScan() {
  if (scanTimer) cancelAnimationFrame(scanTimer);
  scanTimer = null;
  if (scanStream) scanStream.getTracks().forEach((track) => track.stop());
  scanStream = null;
  document.getElementById("scanner-frame").classList.remove("active");
  document.getElementById("start-scan-btn").hidden = false;
  document.getElementById("stop-scan-btn").hidden = true;
}

let lastFrame = 0;
async function scanLoop(timestamp = 0) {
  if (!scanStream) return;
  const video = document.getElementById("scanner-video");
  // ~6 analyses par seconde suffisent et menagent le processeur
  if (!submitting && timestamp - lastFrame > 160 && video.readyState >= 2) {
    lastFrame = timestamp;
    const w = video.videoWidth;
    const h = video.videoHeight;
    const scale = Math.min(1, 720 / Math.max(w, h));
    const value = await decodeFrom(video, Math.round(w * scale), Math.round(h * scale));
    if (value && !(value === lastScanned && Date.now() - lastScannedAt < 4000)) {
      lastScanned = value;
      lastScannedAt = Date.now();
      if (navigator.vibrate) navigator.vibrate(80);
      await submitValidation({ qr: value });
    }
  }
  scanTimer = requestAnimationFrame(scanLoop);
}

async function scanPhoto(file) {
  if (!file) return;
  const url = URL.createObjectURL(file);
  try {
    const img = new Image();
    await new Promise((resolve, reject) => { img.onload = resolve; img.onerror = reject; img.src = url; });
    const scale = Math.min(1, 1200 / Math.max(img.naturalWidth, img.naturalHeight));
    const value = await decodeFrom(img, Math.round(img.naturalWidth * scale), Math.round(img.naturalHeight * scale));
    if (!value) {
      showResult(false, "Aucun QR code lisible sur cette photo. Reessayez ou saisissez le code.");
      return;
    }
    await submitValidation({ qr: value });
  } catch {
    showResult(false, "Image illisible.");
  } finally {
    URL.revokeObjectURL(url);
    document.getElementById("qr-photo-input").value = "";
  }
}

// ----------------------------------------------------------------- Validation
async function submitValidation(payload) {
  if (submitting) return;
  submitting = true;
  setStatus("Verification du voucher...");
  try {
    const r = await Api.post("/validations", payload);
    stopScan();
    showSuccess(r);
    Toast.success("Seance validee.");
    await loadToday();
  } catch (error) {
    showResult(false, error.message);
    setStatus(scanStream ? "Placez le QR code du voucher dans le cadre." : "La camera n'est utilisee que pendant le scan.");
  } finally {
    submitting = false;
  }
}

function showSuccess(r) {
  const el = document.getElementById("validation-result");
  el.className = "validation-result success";
  el.hidden = false;
  el.innerHTML = `
    <h3>Seance validee - ${Finance.escape(r.candidatNom || "Candidat")}</h3>
    <p class="text-muted">Voucher ${Finance.escape(r.voucherId)} valide par ${r.mode === "QR" ? "scan du QR code" : "saisie du code"}.</p>
    <dl>
      <div><dt>Seance</dt><dd>${Finance.dateTime(r.dateSeance)}</dd></div>
      <div><dt>Duree</dt><dd>${r.dureeMinutes % 60 === 0 ? r.dureeMinutes / 60 + " h" : r.dureeMinutes + " min"}</dd></div>
      <div><dt>Formation</dt><dd>${Finance.escape(r.formation || "-")}</dd></div>
      <div><dt>Telephone</dt><dd>${Finance.escape(r.candidatTelephone || "-")}</dd></div>
      <div><dt>Heures effectuees</dt><dd>${Number(r.heuresEffectuees).toLocaleString("fr-FR")} h</dd></div>
      <div><dt>Validee le</dt><dd>${Finance.dateTime(r.dateValidation)}</dd></div>
    </dl>`;
  el.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

function showResult(ok, message) {
  const el = document.getElementById("validation-result");
  el.className = `validation-result ${ok ? "success" : "error"}`;
  el.hidden = false;
  el.innerHTML = `<h3>${ok ? "Seance validee" : "Validation impossible"}</h3><p>${Finance.escape(message)}</p>`;
}

// ----------------------------------------------------------------- Seances du jour
async function loadToday() {
  const list = document.getElementById("today-list");
  try {
    const rows = await Api.get("/bookings/monitor/me");
    const today = new Date();
    const key = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, "0")}-${String(today.getDate()).padStart(2, "0")}`;
    const items = rows
      .filter((r) => (r.date || String(r.date_lecon || "").slice(0, 10)) === key && !isCancelledBookingStatus(r.statut))
      .sort((a, b) => String(a.time).localeCompare(String(b.time)));
    document.getElementById("today-count").textContent = String(items.length);
    if (!items.length) {
      list.innerHTML = `<div class="finance-empty">Aucune seance aujourd'hui.</div>`;
      return;
    }
    list.innerHTML = items.map((r) => `
      <article class="history-item">
        <div class="history-date"><span>${Finance.escape(String(r.time || "").slice(0, 5))}</span><small>${r.duree_minutes} min</small></div>
        <div class="history-content">
          <h3>${Finance.escape(r.eleve_nom || "Candidat")}</h3>
          <p>${Finance.escape(r.eleve_telephone || "")}</p>
        </div>
        ${r.statut === "terminee"
          ? `<span class="badge badge-success">Validee${r.mode_validation ? ` (${r.mode_validation === "QR" ? "QR" : "code"})` : ""}</span>`
          : Finance.bookingBadge(r.statut)}
      </article>`).join("");
  } catch (error) {
    list.innerHTML = `<div class="finance-empty">${Finance.escape(error.message)}</div>`;
  }
}

// ----------------------------------------------------------------- Initialisation
function selectMode(mode) {
  document.querySelectorAll(".finance-tab").forEach((b) => b.classList.toggle("active", b.dataset.mode === mode));
  document.getElementById("panel-scan").hidden = mode !== "scan";
  document.getElementById("panel-code").hidden = mode !== "code";
  if (mode === "code") {
    stopScan();
    document.getElementById("code-input").focus();
  }
}

if (ensureMonitor()) {
  createDetector().then((d) => { detector = d; });
  document.querySelectorAll(".finance-tab").forEach((b) => b.addEventListener("click", () => selectMode(b.dataset.mode)));
  document.getElementById("start-scan-btn").addEventListener("click", startScan);
  document.getElementById("stop-scan-btn").addEventListener("click", stopScan);
  document.getElementById("qr-photo-input").addEventListener("change", (e) => scanPhoto(e.target.files[0]));
  document.getElementById("code-input").addEventListener("input", (e) => {
    const digits = e.target.value.replace(/\D/g, "").slice(0, 6);
    e.target.value = digits.length > 3 ? `${digits.slice(0, 3)} ${digits.slice(3)}` : digits;
  });
  document.getElementById("code-form").addEventListener("submit", async (e) => {
    e.preventDefault();
    const code = document.getElementById("code-input").value.replace(/\D/g, "");
    if (code.length !== 6) {
      showResult(false, "Le code de validation comporte 6 chiffres.");
      return;
    }
    await submitValidation({ code });
    document.getElementById("code-input").value = "";
  });
  document.getElementById("validation-logout-link").addEventListener("click", () => { stopScan(); Auth.clear(); });
  window.addEventListener("pagehide", stopScan);
  if (new URLSearchParams(location.search).get("mode") === "code") selectMode("code");
  loadToday();
}
