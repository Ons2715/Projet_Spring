package tn.fst.autoecole1.mapper;

import org.springframework.stereotype.Component;
import tn.fst.autoecole1.Entity.Annulation;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen;
import tn.fst.autoecole1.Entity.Enum.StatutReservation;
import tn.fst.autoecole1.Entity.Enum.TypeAnnulation;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.Entity.InscriptionExamen;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.Utilisateur;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Conversion des entités en lignes JSON de l'espace administrateur (comptes, historiques, tableau de bord). */
@Component
public class AdminMapper {

    // ------------------------------------------------------------------ Comptes

    public Map<String, Object> toCompte(Utilisateur u, Eleve eleve, Moniteur moniteur,
                                        Collection<Moniteur> tousMoniteurs, long nbReservations) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", u.getId());
        m.put("nom", u.getNom());
        m.put("email", u.getEmail());
        m.put("telephone", u.getTelephone());
        m.put("adresse", u.getAdresse());
        m.put("photo", u.getPhotoProfil());
        m.put("role", u.getRole().name());
        m.put("actif", u.isActif());
        m.put("date_creation", u.getDateCreation());
        m.put("nb_reservations", nbReservations);
        if (eleve != null) {
            m.put("heures_effectuees", eleve.getHeuresEffectuees());
            Formation f = eleve.getFormation();
            if (f != null) {
                m.put("id_formation", f.getId());
                m.put("formation_nom", f.getNom());
                m.put("heures_totales", f.getHeuresTotales());
                String encadrants = tousMoniteurs.stream()
                        .filter(mo -> mo.getFormation() != null && f.getId().equals(mo.getFormation().getId()))
                        .map(mo -> mo.getUtilisateur().getNom())
                        .collect(Collectors.joining(", "));
                m.put("encadre_par", encadrants.isBlank() ? null : encadrants);
            }
        }
        if (moniteur != null) {
            if (moniteur.getFormation() != null) {
                m.put("id_formation", moniteur.getFormation().getId());
                m.put("formation_nom", moniteur.getFormation().getNom());
            }
            if (moniteur.getVoiture() != null) m.put("voiture", moniteur.getVoiture().getLibelle());
        }
        return m;
    }

    public Map<String, Object> resumeSeances(List<Reservation> seances) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", seances.size());
        m.put("terminees", seances.stream().filter(r -> r.getStatut() == StatutReservation.terminee).count());
        m.put("a_venir", seances.stream().filter(r -> r.getStatut() == StatutReservation.reservee).count());
        m.put("annulees", seances.stream().filter(r -> r.getStatut() != null && r.getStatut().libereCreneau()).count());
        m.put("absences", seances.stream().filter(r -> r.getStatut() == StatutReservation.ABSENT).count());
        // Heures de conduite : 0 au départ, +1 par séance effectuée (terminée, validée par le moniteur).
        m.put("heures_effectuees", seances.stream()
                .filter(r -> r.getStatut() == StatutReservation.terminee).count());
        return m;
    }

    public Map<String, Object> resumeExamens(List<InscriptionExamen> examens) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", examens.size());
        m.put("reussis", examens.stream().filter(i -> i.getStatut() == StatutInscriptionExamen.reussie).count());
        m.put("echoues", examens.stream().filter(i -> i.getStatut() == StatutInscriptionExamen.echouee).count());
        m.put("en_cours", examens.stream().filter(i -> i.getStatut() == StatutInscriptionExamen.inscrite
                || i.getStatut() == StatutInscriptionExamen.en_attente).count());
        return m;
    }

    // ------------------------------------------------------------------ Historiques

    /** Séance de l'historique, avec le détail de son annulation éventuelle ({@code annulation} peut être null). */
    public Map<String, Object> toSeanceHistorique(Reservation r, Annulation annulation) {
        Map<String, Object> m = toReservationLigne(r);
        if (annulation != null) {
            m.put("annulation_par", annulation.getType() == TypeAnnulation.ABSENCE
                    ? "ABSENCE" : annulation.getAnnulePar().name());
            m.put("annulation_motif", annulation.getMotif());
            m.put("montant_rembourse", annulation.getMontantRemboursement());
        }
        m.put("date_validation", r.getDateValidation());
        m.put("adresse_depart", r.getAdresseDepart());
        return m;
    }

    /** Examen de l'historique ; {@code moniteur} est le moniteur consulté (null pour un candidat). */
    public Map<String, Object> toExamenHistorique(InscriptionExamen i, Moniteur moniteur) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", i.getId());
        m.put("type", i.getExamen().getTypeExamen().name());
        m.put("date_examen", i.getExamen().getDateExamen());
        m.put("lieu", i.getExamen().getLieu());
        m.put("statut_examen", i.getExamen().getStatut().name());
        m.put("statut", i.getStatut().name());
        m.put("note", i.getNote());
        m.put("remarque", i.getRemarque());
        m.put("motif_refus", i.getMotifRefus());
        m.put("candidat", i.getEleve().getUtilisateur().getNom());
        m.put("repondu_par_ce_moniteur", moniteur != null && moniteur.getId().equals(i.getReponduParId()));
        return m;
    }

    // ------------------------------------------------------------------ Tableau de bord

    public Map<String, Object> toReservationLigne(Reservation r) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", r.getId());
        m.put("date_creation", dateCreation(r));
        m.put("date_seance", r.getDateReservation());
        m.put("duree_minutes", r.getDureeMinutes());
        m.put("statut", r.getStatut() == null ? null : r.getStatut().name());
        m.put("prix", r.getPrixSeance());
        m.put("eleve", r.getEleve() == null ? null : r.getEleve().getUtilisateur().getNom());
        m.put("moniteur", r.getMoniteur() == null ? null : r.getMoniteur().getUtilisateur().getNom());
        return m;
    }

    public Map<String, Object> toAnnulationLigne(Annulation a) {
        Reservation r = a.getReservation();
        Map<String, Object> m = new HashMap<>();
        m.put("id", a.getId());
        m.put("reservation_id", r.getId());
        m.put("date_annulation", a.getDateAnnulation());
        m.put("date_seance", r.getDateReservation());
        m.put("type", a.getType().name());
        m.put("annule_par", a.getAnnulePar().name());
        m.put("motif", a.getMotif());
        m.put("delai_minutes", a.getDelaiMinutes());
        m.put("montant_seance", a.getMontantSeance());
        m.put("pourcentage_remboursement", a.getPourcentageRemboursement());
        m.put("montant_remboursement", a.getMontantRemboursement());
        m.put("indemnite_moniteur", a.getIndemniteMoniteur());
        m.put("eleve", r.getEleve().getUtilisateur().getNom());
        m.put("moniteur", r.getMoniteur().getUtilisateur().getNom());
        return m;
    }

    /** Anciennes lignes sans date de création : on se rabat sur la date de la séance. */
    public static LocalDateTime dateCreation(Reservation r) {
        return r.getDateCreation() != null ? r.getDateCreation() : r.getDateReservation();
    }
}
