const BOOKINGS_KEY = "EduCar_client_bookings";
const WEEK_DAYS = ["Lun", "Mar", "Mer", "Jeu", "Ven", "Sam", "Dim"];
const SESSION_TYPES = [
  {
    id: "1h",
    label: "1 heure",
    duration: "1h",
    place: "Agence EduCar, Centre Urbain Nord, Tunis",
    mapsUrl: "https://www.google.com/maps/search/?api=1&query=Centre+Urbain+Nord+Tunis"
  },
  {
    id: "2h",
    label: "2 heures",
    duration: "2h",
    place: "Agence EduCar, Centre Urbain Nord, Tunis",
    mapsUrl: "https://www.google.com/maps/search/?api=1&query=Centre+Urbain+Nord+Tunis"
  }
];
const PLANNING_LeçonS = [
  {
    id: "Leçon1",
    name: "Croisement",
    step: "1.0 Introduction",
    summary: "Qui passe en premier, comment ralentir et bien se positionner."
  },
  {
    id: "Leçon2",
    name: "Vitesse",
    step: "2.0 Introduction",
    summary: "Distance de reaction, distance d'arret et gestion de la vitesse."
  },
  {
    id: "Leçon4",
    name: "Priorites",
    step: "4.0 Introduction",
    summary: "Priorite a droite, ceders le passage et reflexes essentiels."
  }
];

let monthCursor = new Date();
monthCursor = new Date(monthCursor.getFullYear(), monthCursor.getMonth(), 1);
let selectedDateKey = "";
let selectedTypeId = SESSION_TYPES[0].id;
let selectedSlot = "";
let selectedReclamationIndex = -1;
// Moniteur affecté au candidat : cible d'une réclamation faite sans réservation.
let assignedMonitorId = null;
let serverBookings = [];
let pendingBookingCancelId = null;

function normalizeDate(date) {
  return new Date(date.getFullYear(), date.getMonth(), date.getDate());
}

function formatDateKey(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

function formatLongDate(date) {
  return date.toLocaleDateString("fr-FR", {
    weekday: "long",
    day: "numeric",
    month: "long",
    year: "numeric"
  });
}

function getStoredBookings() {
  try {
    return JSON.parse(localStorage.getItem(BOOKINGS_KEY) || "[]");
  } catch {
    return [];
  }
}

function saveStoredBookings(bookings) {
  localStorage.setItem(BOOKINGS_KEY, JSON.stringify(bookings));
}

let upcomingBookingsCache = [];
let confirmedVoucherReservationId = null;

function hasApiSession() {
  const user = Auth.get();
  return Boolean(user && Auth.getToken() && (user.role === "eleve" || user.role === "student" || user.serverRole === "eleve"));
}

function getMapsUrlFromPlace(place, mapsUrl) {
  if (mapsUrl) return mapsUrl;
  const value = String(place || "").trim();
  if (!value) return "https://www.google.com/maps/search/?api=1&query=EduCar%20Tunis";
  if (value.startsWith("http")) return value;
  return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(value)}`;
}

function toUpcomingBooking(raw) {
  const date = raw.date || (raw.date_lecon ? String(raw.date_lecon).slice(0, 10) : "");
  const time = raw.time || (raw.date_lecon ? String(raw.date_lecon).slice(11, 16) : "");
  const durationMinutes = Number(raw.duree_minutes ?? raw.dureeMinutes ?? 60);
  const duration = durationMinutes % 60 === 0 ? `${durationMinutes / 60}h` : `${durationMinutes} min`;
  const place = raw.adresse_depart ?? raw.adresseDepart ?? raw.place ?? "";
  const mapsUrl = getMapsUrlFromPlace(place, raw.mapsUrl);

  return {
    serverId: raw.id ?? raw.serverId ?? null,
    date,
    time,
    statut: raw.statut ?? "confirmee",
    duration,
    typeId: raw.typeId || (durationMinutes >= 120 ? "2h" : "1h"),
    typeLabel: raw.typeLabel || (durationMinutes >= 120 ? "2 heures" : "1 heure"),
    place,
    mapsUrl,
    note: raw.notes_moniteur ?? raw.note ?? ""
  };
}
//pour les cards de formation dans la page de choix de formation  
async function getUpcomingBookings() {
  if (!hasApiSession()) {
    return getStoredBookings();
  }

  const rows = await Api.get("/bookings/me");
  return Array.isArray(rows)
    ? rows.filter((row) => !isCancelledBookingStatus(row.statut) && row.statut !== "ABSENT").map(toUpcomingBooking)
    : [];
}
//pour les cards de formation dans la page de choix de formation
function getInitials(firstName, lastName) {
  const initials = `${(firstName || "").charAt(0)}${(lastName || "").charAt(0)}`.toUpperCase();
  return initials || "?";
}
//pour les cards de formation dans la page de choix de formation
function splitName(name = "") {
  const parts = String(name).trim().split(/\s+/).filter(Boolean);
  return {
    firstName: parts[0] || "",
    lastName: parts.slice(1).join(" ")
  };
}
//pour les cards de formation dans la page de choix de formation
function renderMonitorProfile(monitorProfile = {}) {
  const fullName = monitorProfile.assigned === false
    ? "Aucun moniteur disponible pour votre formation"
    : monitorProfile.nom || `${monitorProfile.firstName || ""} ${monitorProfile.lastName || ""}`.trim();
  const nameParts = splitName(fullName);
  const firstName = monitorProfile.firstName || nameParts.firstName;
  const lastName = monitorProfile.lastName || nameParts.lastName;

  document.getElementById("monitor-fullname").value = fullName || "Moniteur non affecte";
  document.getElementById("monitor-phone").value = monitorProfile.telephone || monitorProfile.phone || "";
  document.getElementById("student-formation").value = monitorProfile.formation_nom
    || (planningUser && Auth.getToken() ? "Aucune formation choisie" : "Session candidat requise");

  const photoBox = document.querySelector(".planning-monitor-photo");
  const photo = ProfilePhotos.get(monitorProfile.email) || monitorProfile.photo || "";
  if (photo) {
    photoBox.innerHTML = `<img src="${photo}" alt="Photo du moniteur" />`;
  } else {
    photoBox.innerHTML = `<span id="monitor-photo-fallback">${monitorProfile.assigned === false ? "?" : getInitials(firstName, lastName)}</span>`;
  }
}
//pour les cards de formation dans la page de choix de formation
async function loadAssignedMonitor() {
  if (!planningUser || !planningUser.id || !Auth.getToken()) {
    renderMonitorProfile({ assigned: false, formation_nom: "Session candidat requise" });
    return;
  }

  try {
    const monitor = await Api.get("/monitors/me/assigned");
    assignedMonitorId = monitor && monitor.assigned !== false ? monitor.id ?? null : null;
    renderMonitorProfile(monitor);
  } catch (error) {
    assignedMonitorId = null;
    renderMonitorProfile({ assigned: false });
    Toast.error(error.message || "Impossible de charger les coordonnees du moniteur.");
  }
}
//pour les cards de formation dans la page de choix de formation
function renderPlanningLeçons() {
  document.getElementById("planning-Leçons-list").innerHTML = PLANNING_LeçonS.map((Leçon, index) => `
    <article class="planning-Leçon-item">
      <span class="planning-Leçon-rank">0${index + 1}</span>
      <div class="planning-Leçon-content">
        <p class="planning-Leçon-step">${Leçon.step}</p>
        <h3>${Leçon.name}</h3>
        <p>${Leçon.summary}</p>
        <a class="planning-Leçon-link" href="./Lecons.html">Ouvrir la Leçon</a>
      </div>
    </article>
  `).join("");
}
//pour les cards de formation dans la page de choix de formation
function getDaySlots(date) {
  const hours = [];
  for (let hour = 7; hour <= 18; hour++) {
    if (hour === 12) continue;
    hours.push(`${String(hour).padStart(2, "0")}:00`);
  }
  return hours;
}
//pour les cards de formation dans la page de choix de formation
function getBookingDateKey(booking) {
  if (booking.date) return booking.date;
  if (booking.date_lecon) return formatDateKey(new Date(booking.date_lecon));
  return "";
}

function getBookingTime(booking) {
  if (booking.time) return booking.time;
  if (!booking.date_lecon) return "";
  const date = new Date(booking.date_lecon);
  return `${String(date.getHours()).padStart(2, "0")}:${String(date.getMinutes()).padStart(2, "0")}`;
}

function selectedDurationMinutes() {
  const type = SESSION_TYPES.find((item) => item.id === selectedTypeId);
  return (parseInt(type?.duration, 10) || 1) * 60;
}

/**
 * Créneau pris si, sur la durée choisie, il chevauche une séance du moniteur du candidat
 * ou une autre séance du candidat lui-même. Les séances des autres moniteurs ne comptent pas.
 */
function isSlotBooked(dateKey, slot) {
  const start = new Date(`${dateKey}T${slot}:00`);
  const end = new Date(start.getTime() + selectedDurationMinutes() * 60000);

  return serverBookings.some((booking) => {
    if (isCancelledBookingStatus(booking.statut)) return false;
    const concerned = (assignedMonitorId != null && String(booking.moniteur_id) === String(assignedMonitorId))
      || (planningUser?.id != null && String(booking.eleve_id) === String(planningUser.id));
    if (!concerned) return false;

    const bookingDate = getBookingDateKey(booking);
    const bookingTime = getBookingTime(booking);
    if (!bookingDate || !bookingTime) return false;
    const bookingStart = new Date(`${bookingDate}T${bookingTime.slice(0, 5)}:00`);
    const bookingEnd = new Date(bookingStart.getTime() + Number(booking.duree_minutes || 60) * 60000);
    return start < bookingEnd && bookingStart < end;
  });
}
//pour les cards de formation dans la page de choix de formation
function isSlotPastOrCurrent(dateKey, slot) {
  const now = new Date();
  const slotDate = new Date(`${dateKey}T${slot}:00`);
  const currentHourStart = new Date(now);
  currentHourStart.setMinutes(0, 0, 0);
  return slotDate <= currentHourStart;
}

function getSlotUnavailableReason(dateKey, slot) {
  if (isSlotPastOrCurrent(dateKey, slot)) return "Horaire passe";
  if (isSlotBooked(dateKey, slot)) return "Deja reserve";
  return "";
}
//pour les cards de formation dans la page de choix de formation
async function loadServerBookings() {
  if (!Auth.getToken()) return;

  try {
    serverBookings = await Api.get("/bookings");
  } catch (error) {
    serverBookings = [];
    Toast.error(error.message || "Impossible de charger les creneaux reserves.");
  }
}
//pour les cards de formation dans la page de choix de formation
function renderWeekDays() {
  document.getElementById("calendar-weekdays").innerHTML = WEEK_DAYS.map((day) => `
    <div class="planning-weekday">${day}</div>
  `).join("");
}
//pour les cards de formation dans la page de choix de formation
function renderCalendar() {
  const year = monthCursor.getFullYear();
  const month = monthCursor.getMonth();
  const firstDay = new Date(year, month, 1);
  const firstIndex = (firstDay.getDay() + 6) % 7;
  const totalDays = new Date(year, month + 1, 0).getDate();
  const today = normalizeDate(new Date());
  const monthLabel = firstDay.toLocaleDateString("fr-FR", { month: "long", year: "numeric" });
  document.getElementById("month-label").textContent = monthLabel.charAt(0).toUpperCase() + monthLabel.slice(1);

  const cells = [];
  for (let i = 0; i < firstIndex; i++) {
    cells.push(`<button class="planning-day is-empty" type="button" aria-hidden="true"></button>`);
  }
//pour les cards de formation dans la page de choix de formation
  for (let day = 1; day <= totalDays; day++) {
    const currentDate = new Date(year, month, day);
    const currentKey = formatDateKey(currentDate);
    const isPast = normalizeDate(currentDate) < today;
    const isToday = formatDateKey(today) === currentKey;
    const isSelected = selectedDateKey === currentKey;

    cells.push(`
      <button
        class="planning-day ${isPast ? "is-past" : ""} ${isToday ? "is-today" : ""} ${isSelected ? "is-selected" : ""}"
        type="button"
        onclick="selectDate('${currentKey}')"
        ${isPast ? "disabled" : ""}
      >
        <span class="planning-day-number">${day}</span>
      </button>
    `);
  }

  document.getElementById("calendar-days").innerHTML = cells.join("");
}
//pour les cards de formation dans la page de choix de formation
function renderSessionTypes() {
  document.getElementById("session-types").innerHTML = SESSION_TYPES.map((type) => `
    <div class="planning-type-card">
      <button class="planning-type ${selectedTypeId === type.id ? "active" : ""}" type="button" onclick="selectSessionType('${type.id}')">
        <span class="planning-type-label">${type.label}</span>
        <span class="planning-type-meta">${type.duration}</span>
      </button>
    </div>
  `).join("");
}
//pour les cards de formation dans la page de choix de formation
function renderSlots() {
  const container = document.getElementById("time-slots");
  if (!selectedDateKey) {
   // container.innerHTML = `<div class="planning-empty">Choisissez d'abord une date pour voir les heures disponibles.</div>`;
    return;
  }

  const date = new Date(`${selectedDateKey}T12:00:00`);
  const slots = getDaySlots(date);
  if (!slots.length) {
    container.innerHTML = `<div class="planning-empty">Aucun creneau disponible pour cette date.</div>`;
    return;
  }

  if (selectedSlot && getSlotUnavailableReason(selectedDateKey, selectedSlot)) {
    selectedSlot = "";
  }

  container.innerHTML = slots.map((slot) => {
    const unavailableReason = getSlotUnavailableReason(selectedDateKey, slot);
    const unavailable = Boolean(unavailableReason);

    return `
    <button
      class="planning-slot ${selectedSlot === slot ? "active" : ""} ${unavailable ? "is-disabled" : ""}"
      type="button"
      onclick="selectSlot('${slot}')"
      ${unavailable ? "disabled" : ""}
    >
      <span class="planning-slot-time">${slot}</span>
      <span class="planning-slot-meta">${unavailableReason || `Duree ${SESSION_TYPES.find((item) => item.id === selectedTypeId).duration}`}</span>
    </button>
  `;
  }).join("");
}
//pour les cards de formation dans la page de choix de formation
function renderSelectedDateSummary() {
  const title = document.getElementById("selected-date-label");
  const helper = document.getElementById("selected-date-helper");
  if (!selectedDateKey) {
    title.textContent = "Aucune date selectionnee";
    helper.textContent = "Selectionnez un jour disponible dans le calendrier.";
    return;
  }

  const date = new Date(`${selectedDateKey}T12:00:00`);
  title.textContent = formatLongDate(date);
  //helper.innerHTML = `${SESSION_TYPES.find((item) => item.id === selectedTypeId).label} selectionnee. Choisissez maintenant une heure.<br><a class="planning-place-link" href="${SESSION_TYPES.find((item) => item.id === selectedTypeId).mapsUrl}" target="_blank" rel="noopener noreferrer">Voir le lieu de rencontre sur Google Maps</a>`;
}
//pour les cards de formation dans la page de choix de formation
async function renderUpcomingBookings() {
  const bookings = (await getUpcomingBookings())
    .slice()
    .sort((a, b) => new Date(`${a.date}T${a.time}:00`) - new Date(`${b.date}T${b.time}:00`));
  upcomingBookingsCache = bookings;
  const container = document.getElementById("upcoming-bookings");
  if (!container) return;
  const badge = document.getElementById("booking-count-badge");
  if (badge) {
    badge.textContent = `${bookings.length} reservation${bookings.length > 1 ? "s" : ""}`;
  }

  if (!bookings.length) {
    container.innerHTML = `<div class="planning-empty">Aucune reservation pour le moment. Choisissez une date et un horaire.</div>`;
    return;
  }
//pour les cards de formation dans la page de choix de formation
  container.innerHTML = bookings.map((booking, index) => {
    const date = new Date(`${booking.date}T12:00:00`);
    const cancelArg = hasApiSession() && booking.serverId ? booking.serverId : index;
    const canCancel = booking.statut !== "terminee";
    return `
      <article class="planning-upcoming-item">
        <div class="planning-upcoming-date">
          <span>${String(date.getDate()).padStart(2, "0")}</span>
          <small>${date.toLocaleDateString("fr-FR", { month: "short", year: "numeric" })}</small>
        </div>
        <div>
          <div class="planning-upcoming-title">${booking.typeLabel}</div>
          <div class="planning-upcoming-meta">${booking.time} - ${booking.duration}</div>
          <div class="planning-upcoming-meta"><a class="planning-place-link" href="${booking.mapsUrl}" target="_blank" rel="noopener noreferrer">${booking.place}</a></div>
          <div class="planning-upcoming-meta">${booking.note || "Sans note particuliere"}</div>
        </div>
        <div class="planning-upcoming-actions">
          ${hasApiSession() && booking.serverId ? `<button class="btn btn-outline btn-sm" type="button" onclick="downloadVoucher(${Number(booking.serverId)})">Telecharger le voucher PDF</button>` : ""}
          ${canCancel ? "" : `<span class="badge badge-success">Seance faite</span>`}
        </div>
      </article>
    `;
  }).join("");
}

async function downloadVoucher(reservationId) {
  try {
    const response = await fetch(`${API_BASE_URL}/bookings/${encodeURIComponent(reservationId)}/voucher`, {
      headers: { Authorization: `Bearer ${Auth.getToken()}` }
    });
    if (!response.ok) {
      const error = await response.json().catch(() => ({}));
      throw new Error(error.error || "Impossible de telecharger le voucher.");
    }
    const blob = await response.blob();
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `voucher-EDUCAR-${reservationId}.pdf`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  } catch (error) {
    Toast.error(error.message || "Impossible de telecharger le voucher.");
  }
}
//pour les cards de formation dans la page de choix de formation
function selectDate(dateKey) {
  selectedDateKey = dateKey;
  selectedSlot = "";
  renderCalendar();
  renderSelectedDateSummary();
  renderSlots();
}
//pour les cards de formation dans la page de choix de formation
function selectSessionType(typeId) {
  selectedTypeId = typeId;
  selectedSlot = "";
  const selectedType = SESSION_TYPES.find((item) => item.id === typeId);
  if (selectedType && !document.getElementById("meeting-address").value.trim()) {
    document.getElementById("meeting-address").value = selectedType.place;
  }
  renderSessionTypes();
  renderSelectedDateSummary();
  renderSlots();
}
//pour les cards de formation dans la page de choix de formation
function selectSlot(slot) {
  if (getSlotUnavailableReason(selectedDateKey, slot)) {
    return;
  }
  selectedSlot = slot;
  renderSlots();
}
//pour les cards de formation dans la page de choix de formation
function resetBookingSelection() {
  selectedDateKey = "";
  selectedTypeId = SESSION_TYPES[0].id;
  selectedSlot = "";
  document.getElementById("meeting-address").value = SESSION_TYPES[0].place;
  document.getElementById("booking-note").value = "";
  renderCalendar();
  renderSessionTypes();
  renderSelectedDateSummary();
  renderSlots();
}

async function confirmBooking() {
  if (!selectedDateKey) {
    Toast.error("Selectionnez d'abord une date.");
    return;
  }
  if (!selectedSlot) {
    Toast.error("Choisissez un horaire disponible.");
    return;
  }

  const selectedType = SESSION_TYPES.find((item) => item.id === selectedTypeId);
  const meetingAddress = document.getElementById("meeting-address").value.trim();
  const note = document.getElementById("booking-note").value.trim();

  if (!meetingAddress) {
    Toast.error("Ajoutez un lieu de rencontre.");
    return;
  }

  if (hasApiSession()) {
    const unavailableReason = getSlotUnavailableReason(selectedDateKey, selectedSlot);
    if (unavailableReason) {
      Toast.error(unavailableReason === "Deja reserve" ? "Ce creneau est deja reserve." : unavailableReason);
      return;
    }

    // Le prix est toujours calculé par le serveur (tarif horaire x durée).
    let montant;
    try {
      const tarif = await Api.get(`/bookings/tarif?duration=${encodeURIComponent(selectedType.duration)}`);
      montant = Number(tarif.montant);
    } catch (error) {
      Toast.error(error.message || "Impossible de calculer le prix de la seance.");
      return;
    }

    // La réservation n'est créée qu'au paiement, dans la fenêtre de paiement (même interface que la formation).
    sessionStorage.setItem("pendingBooking", JSON.stringify({
      date: selectedDateKey,
      time: selectedSlot,
      typeId: selectedType.id,
      duration: selectedType.duration,
      recyclageBoite: planningUser?.recyclageBoite || "",
      place: meetingAddress,
      note
    }));
    const dateLabel = new Date(`${selectedDateKey}T12:00:00`).toLocaleDateString("fr-FR");
    openSeancePayment(`${selectedType.label} - ${dateLabel} a ${selectedSlot}`, montant);
    return;
  }
// For users without API session, we store bookings locally and check for conflicts in the local storage
  const bookings = getStoredBookings();
  const alreadyTaken = bookings.some((booking) =>
    booking.date === selectedDateKey &&
    booking.time === selectedSlot &&
    booking.typeId === selectedTypeId
  );

  if (alreadyTaken) {
    Toast.error("Ce creneau est deja reserve dans cette demo.");
    return;
  }
// We create a booking payload that mimics the server structure as much as possible, so if the user later creates an account or gets an API session, we can easily migrate local bookings to the server.  
  const bookingPayload = {
    studentId: planningUser?.id || `student_${Date.now()}`,
    studentFirstName: planningUser?.firstName || "Candidat",
    studentLastName: planningUser?.lastName || "",
    studentPhone: planningUser?.phone || "Non renseigne",
    studentEmail: planningUser?.email || "",
    studentFormation: planningUser?.formation || planningUser?.formation_nom || "Formation non renseignee",
    recyclageBoite: planningUser?.recyclageBoite || "",
    date: selectedDateKey,
    time: selectedSlot,
    typeId: selectedType.id,
    typeLabel: selectedType.label,
    duration: selectedType.duration,
    place: meetingAddress,
    mapsUrl: meetingAddress.startsWith("http")
      ? meetingAddress
      : `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(meetingAddress)}`,
    note
  };

  try {
    if (Auth.getToken()) {
      const savedBooking = await Api.post("/bookings", bookingPayload);
      bookingPayload.serverId = savedBooking.id;
      bookingPayload.monitorId = savedBooking.moniteur_id;
      bookingPayload.monitorName = savedBooking.moniteur_nom;
    }
  } catch (error) {
    Toast.error(error.message || "Impossible d'enregistrer la seance.");
    return;
  }

  bookings.push(bookingPayload);
  saveStoredBookings(bookings);
  await renderUpcomingBookings();
  renderSlots();
  Toast.success(`Reservation confirmee pour le ${new Date(`${selectedDateKey}T12:00:00`).toLocaleDateString("fr-FR")} a ${selectedSlot}.`);
  resetBookingSelection();
}

function openCancelBookingModal(indexOrServerId) {
  pendingBookingCancelId = indexOrServerId;
  document.getElementById("cancel-booking-modal").classList.add("open");
}

function closeCancelBookingModal() {
  pendingBookingCancelId = null;
  document.getElementById("cancel-booking-modal").classList.remove("open");
}

function confirmCancelBooking() {
  if (pendingBookingCancelId === null || pendingBookingCancelId === undefined) {
    return;
  }

  cancelBooking(pendingBookingCancelId);
}
//pour les cards de formation dans la page de choix de formation
async function cancelBooking(indexOrServerId) {
  if (hasApiSession()) {
    try {
      await Api.delete(`/bookings/${indexOrServerId}`);
      await loadServerBookings();
      await renderUpcomingBookings();
      renderSlots();
      Toast.success("Reservation annulee.");
      closeCancelBookingModal();
    } catch (error) {
      Toast.error(error.message);
    }
    return;
  }

  const bookings = getStoredBookings();
  bookings.splice(indexOrServerId, 1);
  saveStoredBookings(bookings);
  await renderUpcomingBookings();
  Toast.success("Reservation annulee.");
  closeCancelBookingModal();
}
//pour les cards de formation dans la page de choix de formation
function openReclamationModal(index) {
  selectedReclamationIndex = index;
  document.getElementById("reclamation-form").reset();
  document.getElementById("reclamation-modal").classList.add("open");
}
//pour les cards de formation dans la page de choix de formation
function closeReclamationModal() {
  selectedReclamationIndex = -1;
  document.getElementById("reclamation-modal").classList.remove("open");
}

function readAttachment(file) {
  return new Promise((resolve, reject) => {
    if (!file) {
      resolve({ pieceNom: "", pieceType: "", pieceData: "" });
      return;
    }

    if (file.size > 2 * 1024 * 1024) {
      reject(new Error("La piece jointe ne doit pas depasser 2 Mo."));
      return;
    }

    const reader = new FileReader();
    reader.onload = () => {
      resolve({
        pieceNom: file.name,
        pieceType: file.type,
        pieceData: String(reader.result || "")
      });
    };
    reader.onerror = () => reject(new Error("Impossible de lire la piece jointe."));
    reader.readAsDataURL(file);
  });
}
//pour les cards de formation dans la page de choix de formation
async function submitReclamation(event) {
  event.preventDefault();
  const bookings = upcomingBookingsCache.length ? upcomingBookingsCache : getStoredBookings();
  const booking = bookings[selectedReclamationIndex];
  const reason = document.getElementById("reclamation-reason").value.trim();
  const file = document.getElementById("reclamation-file").files[0];
  const button = document.getElementById("send-reclamation-btn");

  if (!booking && selectedReclamationIndex !== -1) {
    Toast.error("Reservation introuvable.");
    closeReclamationModal();
    return;
  }

  if (!reason) {
    Toast.error("Veuillez saisir la raison.");
    return;
  }

  // Une réclamation n'est liée à une réservation que si elle porte sur une séance enregistrée ;
  // sinon elle vise directement le moniteur.
  const cible = booking?.serverId
    ? { reservationRef: `booking#${booking.serverId}` }
    : { personneConcerneeId: booking?.monitorId || assignedMonitorId };

  if (!cible.reservationRef && !cible.personneConcerneeId) {
    Toast.error("Aucun moniteur ne vous est encore affecte.");
    return;
  }

  button.disabled = true;

  try {
    const attachment = await readAttachment(file);
    await Api.post("/reclamations", {
      ...cible,
      raison: reason,
      ...attachment
    });
    Toast.success("Reclamation envoyee.");
    closeReclamationModal();
  } catch (error) {
    Toast.error(error.message);
  } finally {
    button.disabled = false;
  }
}

document.getElementById("prev-month-btn").addEventListener("click", function () {
  monthCursor = new Date(monthCursor.getFullYear(), monthCursor.getMonth() - 1, 1);
  renderCalendar();
});

document.getElementById("next-month-btn").addEventListener("click", function () {
  monthCursor = new Date(monthCursor.getFullYear(), monthCursor.getMonth() + 1, 1);
  renderCalendar();
});

// ------------------------------------------------------------------ Paiement de la séance (wallet)

function openSeancePayment(label, montant) {
  const overlay = document.getElementById("seance-payment-overlay");
  document.getElementById("seance-payment-frame").src =
    `wallet.html?embedded=1&mode=seance&formation=${encodeURIComponent(label)}&amount=${encodeURIComponent(montant)}`;
  overlay.classList.add("open");
  overlay.setAttribute("aria-hidden", "false");
}

function closeSeancePayment() {
  const overlay = document.getElementById("seance-payment-overlay");
  overlay.classList.remove("open");
  overlay.setAttribute("aria-hidden", "true");
  setTimeout(() => { document.getElementById("seance-payment-frame").src = ""; }, 180);
}

/** Paiement accepté : la séance est réservée, on rafraîchit le planning et on remet le voucher. */
async function onSeancePaid(reservationId) {
  const dateLabel = selectedDateKey ? new Date(`${selectedDateKey}T12:00:00`).toLocaleDateString("fr-FR") : "";
  const slot = selectedSlot;
  await loadServerBookings();
  await renderUpcomingBookings();
  renderSlots();
  confirmedVoucherReservationId = reservationId || null;
  document.getElementById("voucher-ready").hidden = !confirmedVoucherReservationId;
  Toast.success(dateLabel ? `Seance payee et reservee le ${dateLabel} a ${slot}.` : "Seance payee et reservee.");
  resetBookingSelection();
  if (confirmedVoucherReservationId) {
    downloadVoucher(confirmedVoucherReservationId);
  }
}

window.addEventListener("message", (event) => {
  if (event.origin !== window.location.origin) return;
  if (event.data?.type === "EduCar-wallet-close") closeSeancePayment();
  if (event.data?.type === "EduCar-seance-paid") onSeancePaid(event.data.reservationId);
});
document.getElementById("seance-payment-overlay").addEventListener("click", (event) => {
  if (event.target === event.currentTarget) closeSeancePayment();
});

document.getElementById("book-btn").addEventListener("click", confirmBooking);
document.getElementById("download-confirmed-voucher-btn").addEventListener("click", function () {
  if (confirmedVoucherReservationId) {
    downloadVoucher(confirmedVoucherReservationId);
  }
});
document.getElementById("reset-btn").addEventListener("click", resetBookingSelection);
document.getElementById("reclamation-form").addEventListener("submit", submitReclamation);
document.getElementById("close-reclamation-modal").addEventListener("click", closeReclamationModal);
document.getElementById("cancel-reclamation-btn").addEventListener("click", closeReclamationModal);
document.getElementById("close-cancel-booking-modal").addEventListener("click", closeCancelBookingModal);
document.getElementById("cancel-cancel-booking-btn").addEventListener("click", closeCancelBookingModal);
document.getElementById("confirm-cancel-booking-btn").addEventListener("click", confirmCancelBooking);
document.getElementById("cancel-booking-modal").addEventListener("click", function (event) {
  if (event.target === this) {
    closeCancelBookingModal();
  }
});

const planningUser = Auth.get();
// If the user doesn't have an API session, we rely on local storage and a "demo mode" where bookings are not actually saved to a server but kept in the browser. This allows users to explore the booking interface without creating an account, while still providing a realistic experience.
document.getElementById("planning-logout-link").addEventListener("click", function () {
  Auth.clear();
});
//pour les cards de formation dans la page de choix de formation
async function initializePlanning() {
  // Le moniteur doit être connu avant d'afficher les créneaux (disponibilités propres à chaque moniteur).
  await Promise.all([loadServerBookings(), loadAssignedMonitor()]);
  renderWeekDays();
  renderCalendar();
  renderSessionTypes();
  renderPlanningLeçons();
  document.getElementById("meeting-address").value = SESSION_TYPES[0].place;
  renderSelectedDateSummary();
  renderSlots();
  await renderUpcomingBookings();
}

initializePlanning();
// Listen to storage events to sync bookings across tabs for users without API session
let storageRefreshTimer = null;
window.addEventListener("storage", function (event) {
  if (event.key !== BOOKINGS_KEY) return;
  if (storageRefreshTimer) clearTimeout(storageRefreshTimer);
  storageRefreshTimer = setTimeout(() => {
    storageRefreshTimer = null;
    renderCalendar();
    renderSelectedDateSummary();
    renderSlots();
    renderUpcomingBookings();
  }, 50);
});

// Regles d'annulation en vigueur (configurables cote serveur)
(async function loadPlanningCancelPolicy() {
  const el = document.getElementById("planning-cancel-policy");
  if (!el || !Auth.getToken()) return;
  try {
    const p = await Api.get("/annulations/politique");
    el.textContent = `Seance : ${Number(p.prixHeureConduite).toFixed(2)} DT / heure. Annulation depuis votre espace (Historique) : `
      + `plus de ${p.seuilRemboursementTotalHeures} h avant, ${p.pourcentageRemboursementTotal} % rembourse ; `
      + `entre ${p.seuilRemboursementPartielHeures} h et ${p.seuilRemboursementTotalHeures} h, ${p.pourcentageRemboursementPartiel} % ; `
      + `moins de ${p.seuilRemboursementPartielHeures} h, ${p.pourcentageRemboursementTardif} %. Le montant exact est affiche avant confirmation.`;
  } catch {
    /* texte par defaut conserve */
  }
})();
