const STORAGE_USER_KEY = "EduCar_user";
const STORAGE_TOKEN_KEY = "EduCar_token";
const STORAGE_PHOTOS_KEY = "EduCar_profile_photos";

const Auth = {
  get() {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_USER_KEY) || "null");
    } catch {
      return null;
    }
  },
  set(user) {
    localStorage.setItem(STORAGE_USER_KEY, JSON.stringify(user));
  },
  clear() {
    localStorage.removeItem(STORAGE_USER_KEY);
    localStorage.removeItem(STORAGE_TOKEN_KEY);
  },
  getToken() {
    return localStorage.getItem(STORAGE_TOKEN_KEY);
  },
  setToken(token) {
    localStorage.setItem(STORAGE_TOKEN_KEY, token);
  }
};

const Toast = {
  show(message, type = "") {
    let container = document.querySelector(".toast-container");
    if (!container) {
      container = document.createElement("div");
      container.className = "toast-container";
      document.body.appendChild(container);
    }

    const toast = document.createElement("div");
    toast.className = `toast ${type}`.trim();
    toast.textContent = message;
    container.appendChild(toast);

    window.setTimeout(() => {
      toast.remove();
      if (!container.children.length) {
        container.remove();
      }
    }, 3200);
  },
  success(message) {
    this.show(message, "success");
  },
  error(message) {
    this.show(message, "error");
  }
};

function sleep(ms) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

const API_BASE_URL = "http://localhost:8089/api";

const Api = {
  async request(path, options = {}) {
    const headers = {
      "Content-Type": "application/json",
      ...(options.headers || {})
    };
    const token = Auth.getToken();

    if (token) {
      headers.Authorization = `Bearer ${token}`;
    }

    const response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      headers
    });
    const data = await response.json().catch(() => ({}));

    // Jeton JWT expiré ou révoqué (mot de passe changé, compte désactivé) : retour à la connexion.
    if (response.status === 401 && token && !location.pathname.endsWith("login.html")) {
      Auth.clear();
      top.location.href = "login.html";
    }

    if (!response.ok) {
      const error = new Error(data.error || "Une erreur est survenue. Veuillez reessayer.");
      error.status = response.status;
      throw error;
    }

    return data;
  },

  get(path) {
    return this.request(path);
  },

  post(path, body) {
    return this.request(path, {
      method: "POST",
      body: JSON.stringify(body)
    });
  },

  put(path, body) {
    return this.request(path, {
      method: "PUT",
      body: JSON.stringify(body)
    });
  },

  patch(path, body = {}) {
    return this.request(path, {
      method: "PATCH",
      body: JSON.stringify(body)
    });
  },

  delete(path) {
    return this.request(path, {
      method: "DELETE"
    });
  }
};

const ProfilePhotos = {
  getAll() {
    try {
      return JSON.parse(localStorage.getItem(STORAGE_PHOTOS_KEY) || "{}");
    } catch {
      return {};
    }
  },
  get(email) {
    const photos = this.getAll();
    return photos[String(email || "").trim().toLowerCase()] || "";
  },
  set(email, photo) {
    const key = String(email || "").trim().toLowerCase();
    if (!key || !photo) return;
    const photos = this.getAll();
    photos[key] = photo;
    localStorage.setItem(STORAGE_PHOTOS_KEY, JSON.stringify(photos));
  }
};

/* ---------------------------------------------------------------------------
 * Annulations, remboursements et portefeuilles (montants toujours calcules par le serveur)
 * ------------------------------------------------------------------------- */
const CANCELLED_BOOKING_STATUSES = ["annulee", "ANNULEE_PAR_MONITEUR", "ANNULEE_PAR_CANDIDAT"];

function isCancelledBookingStatus(status) {
  return CANCELLED_BOOKING_STATUSES.includes(status);
}

const Finance = {
  escape(value) {
    return String(value ?? "")
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#039;");
  },
  money(value) {
    const number = Number(value ?? 0);
    return `${number.toLocaleString("fr-TN", { minimumFractionDigits: 2, maximumFractionDigits: 2 })} DT`;
  },
  dateTime(value) {
    if (!value) return "-";
    const date = new Date(value);
    return Number.isNaN(date.getTime())
      ? String(value)
      : date.toLocaleString("fr-FR", { day: "2-digit", month: "2-digit", year: "numeric", hour: "2-digit", minute: "2-digit" });
  },
  delay(minutes) {
    const total = Math.max(0, Math.floor(Number(minutes) || 0));
    const days = Math.floor(total / 1440);
    const hours = Math.floor((total % 1440) / 60);
    const mins = total % 60;
    const parts = [];
    if (days) parts.push(`${days} j`);
    if (hours) parts.push(`${hours} h`);
    if (mins || !parts.length) parts.push(`${mins} min`);
    return parts.join(" ");
  },
  refundBadge(status) {
    const map = {
      EN_ATTENTE: ["badge-warning", "En attente"],
      EFFECTUE: ["badge-success", "Effectue"],
      ECHEC: ["badge-danger", "Echec"]
    };
    const [cls, label] = map[status] || ["badge-muted", status || "-"];
    return `<span class="badge ${cls}">${label}</span>`;
  },
  bookingBadge(status) {
    const map = {
      reservee: ["badge-primary", "A venir"],
      terminee: ["badge-success", "Terminee"],
      annulee: ["badge-muted", "Annulee"],
      ANNULEE_PAR_MONITEUR: ["badge-danger", "Annulee par le moniteur"],
      ANNULEE_PAR_CANDIDAT: ["badge-muted", "Annulee par vous"],
      ABSENT: ["badge-warning", "Absence"]
    };
    const [cls, label] = map[status] || ["badge-muted", status || "-"];
    return `<span class="badge ${cls}">${label}</span>`;
  },
  cancelledBy(item) {
    if (item.type === "ABSENCE") return "Moniteur (absence signalee)";
    return item.annulePar === "MONITEUR" ? "Moniteur" : "Candidat";
  }
};
