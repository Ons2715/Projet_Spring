function escapeHtml(value) {
  return String(value ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#039;");
}

function formatDate(value) {
  if (!value) return "-";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "-";
  return date.toLocaleDateString("fr-FR");
}

function normalizeStudent(student) {
  const formation = student.formation_nom || student.type_formation || student.formation || "-";

  return {
    id: student.id,
    nom: student.nom || `${student.firstName || ""} ${student.lastName || ""}`.trim() || "Candidat",
    email: student.email || "-",
    telephone: student.telephone || student.phone || "-",
    photo: student.photo || "",
    avatar: student.avatar || "",
    formation: ["1 heure", "2 heures"].includes(formation) ? "Formation non renseignee" : formation,
    heuresConduite: Number(student.heures_conduite_effectuees ?? 0),
    dateInscription: student.date_inscription
  };
}

function getInitials(name = "") {
  const parts = String(name).trim().split(/\s+/).filter(Boolean);
  return `${parts[0]?.charAt(0) || ""}${parts[1]?.charAt(0) || ""}`.toUpperCase() || "EC";
}

function getStudentPhoto(student) {
  return ProfilePhotos.get(student.email) || student.photo || student.avatar || "";
}

function renderStudents(students) {
  const normalizedStudents = students.map(normalizeStudent);
  const tableBody = document.getElementById("students-table-body");
  const badge = document.getElementById("students-total-badge");

  badge.textContent = `${normalizedStudents.length} candidat${normalizedStudents.length > 1 ? "s" : ""}`;

  if (!normalizedStudents.length) {
    tableBody.innerHTML = `
      <tr>
        <td colspan="7">
          <div class="monitor-empty-state">Aucun candidat n'est affecte a votre espace pour le moment.</div>
        </td>
      </tr>
    `;
    return;
  }

  displayedStudents = normalizedStudents;
  tableBody.innerHTML = normalizedStudents.map((student, index) => {
    const photo = getStudentPhoto(student);

    return `
      <tr>
        <td>
          <div class="monitor-student-cell">
            <div class="monitor-student-photo">
              ${photo
                ? `<img src="${escapeHtml(photo)}" alt="Photo de profil" />`
                : escapeHtml(getInitials(student.nom))}
            </div>
            <div>
              <strong>${escapeHtml(student.nom)}</strong>
              <small>#${escapeHtml(student.id || "-")}</small>
            </div>
          </div>
        </td>
        <td>${escapeHtml(student.email)}</td>
        <td>
          ${student.telephone && student.telephone !== "-"
            ? `<a class="monitor-phone-link" href="tel:${escapeHtml(student.telephone)}">${escapeHtml(student.telephone)}</a>`
            : "-"}
        </td>
        <td>${escapeHtml(student.formation)}</td>
        <td>
          <span class="badge badge-accent">${escapeHtml(formatHours(student.heuresConduite))} effectuee${student.heuresConduite > 1 ? "s" : ""}</span>
        </td>
        <td>${escapeHtml(formatDate(student.dateInscription))}</td>
        <td>
          <button class="btn btn-primary btn-sm" type="button" onclick="openStudentReclamation(${index})">Reclamer</button>
        </td>
      </tr>
    `;
  }).join("");
}

async function loadMonitorStudents() {
  const monitorUser = Auth.get() || {};

  if (!monitorUser.id) {
    Toast.error("Connectez-vous avec un compte moniteur.");
    renderStudents([]);
    return;
  }

  try {
    const students = await Api.get("/students/monitor/me");
    renderStudents(students);
  } catch (error) {
    renderStudents([]);
    Toast.error(error.message || "Impossible de charger les candidats depuis le serveur.");
  }
}

document.getElementById("students-logout-link").addEventListener("click", function () {
  Auth.clear();
});

// ------------------------------------------------------------------ Réclamation contre un candidat

let displayedStudents = [];
let reclamationStudent = null;

/** Heures de conduite (séances terminées) : 1.5 -> "1 h 30". */
function formatHours(hours) {
  const totalMinutes = Math.round(Number(hours || 0) * 60);
  const h = Math.floor(totalMinutes / 60);
  const m = totalMinutes % 60;
  return m ? `${h} h ${String(m).padStart(2, "0")}` : `${h} h`;
}

function openStudentReclamation(index) {
  reclamationStudent = displayedStudents[index] || null;
  if (!reclamationStudent) return;
  document.getElementById("student-reclamation-form").reset();
  document.getElementById("student-reclamation-title").textContent = `Reclamer : ${reclamationStudent.nom}`;
  document.getElementById("student-reclamation-modal").classList.add("open");
}

function closeStudentReclamation() {
  reclamationStudent = null;
  document.getElementById("student-reclamation-modal").classList.remove("open");
}

function readReclamationAttachment(file) {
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
    reader.onload = () => resolve({ pieceNom: file.name, pieceType: file.type, pieceData: String(reader.result || "") });
    reader.onerror = () => reject(new Error("Impossible de lire la piece jointe."));
    reader.readAsDataURL(file);
  });
}

async function submitStudentReclamation(event) {
  event.preventDefault();
  if (!reclamationStudent) return;
  const reason = document.getElementById("student-reclamation-reason").value.trim();
  if (!reason) {
    Toast.error("Veuillez saisir la raison.");
    return;
  }

  const button = document.getElementById("send-student-reclamation");
  button.disabled = true;
  try {
    const attachment = await readReclamationAttachment(document.getElementById("student-reclamation-file").files[0]);
    // Réclamation indépendante d'une réservation : elle vise directement le candidat.
    await Api.post("/reclamations", {
      personneConcerneeId: reclamationStudent.id,
      raison: reason,
      ...attachment
    });
    Toast.success("Reclamation envoyee.");
    closeStudentReclamation();
  } catch (error) {
    Toast.error(error.message || "Impossible d'envoyer la reclamation.");
  } finally {
    button.disabled = false;
  }
}

document.getElementById("student-reclamation-form").addEventListener("submit", submitStudentReclamation);
document.getElementById("close-student-reclamation").addEventListener("click", closeStudentReclamation);
document.getElementById("cancel-student-reclamation").addEventListener("click", closeStudentReclamation);
document.getElementById("student-reclamation-modal").addEventListener("click", function (event) {
  if (event.target === this) closeStudentReclamation();
});

loadMonitorStudents();
