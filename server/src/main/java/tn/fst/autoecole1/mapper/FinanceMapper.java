package tn.fst.autoecole1.mapper;

import org.springframework.stereotype.Component;
import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.dto.finance.FinanceDtos.*;

/** Conversion entités -> DTO (à appeler dans une transaction : relations LAZY). */
@Component
public class FinanceMapper {

    public RemboursementDto toDto(Remboursement r) {
        if (r == null) {
            return null;
        }
        Annulation a = r.getAnnulation();
        Reservation res = a.getReservation();
        return new RemboursementDto(
                r.getId(),
                a.getId(),
                res.getId(),
                r.getPaiement().getId(),
                res.getDateReservation(),
                nom(res.getEleve() == null ? null : res.getEleve().getUtilisateur()),
                r.getMontant(),
                r.getStatut().name(),
                r.getDateDemande(),
                r.getDateRemboursement(),
                r.getReferenceTransaction(),
                r.getPasserelle(),
                r.isSimule(),
                r.getMessagePasserelle(),
                r.getTentatives());
    }

    public AnnulationDto toDto(Annulation a, Remboursement remboursement) {
        Reservation res = a.getReservation();
        Eleve eleve = res.getEleve();
        Moniteur moniteur = res.getMoniteur();
        return new AnnulationDto(
                a.getId(),
                res.getId(),
                res.getDateReservation(),
                res.getDureeMinutes(),
                res.getStatut() == null ? null : res.getStatut().name(),
                a.getType().name(),
                a.getAnnulePar().name(),
                nom(a.getAuteur()),
                a.getMotif(),
                a.getDateAnnulation(),
                a.getDelaiMinutes(),
                a.getMontantSeance(),
                a.getPourcentageRemboursement(),
                a.getFraisAnnulation(),
                a.getMontantRemboursement(),
                a.getIndemniteMoniteur(),
                eleve == null ? null : eleve.getId(),
                nom(eleve == null ? null : eleve.getUtilisateur()),
                moniteur == null ? null : moniteur.getId(),
                nom(moniteur == null ? null : moniteur.getUtilisateur()),
                toDto(remboursement),
                a.isIndemniteValidee());
    }

    public PortefeuilleDto toDto(PortefeuilleMoniteur p) {
        Utilisateur u = p.getMoniteur().getUtilisateur();
        return new PortefeuilleDto(
                p.getMoniteur().getId(),
                nom(u),
                u == null ? null : u.getEmail(),
                p.getSoldeDisponible(),
                p.getMontantTotalCredite(),
                p.getMontantTotalVerse());
    }

    public TransactionDto toDto(TransactionPortefeuille t) {
        Annulation a = t.getAnnulation();
        return new TransactionDto(
                t.getId(),
                t.getType().name(),
                t.getMontant(),
                t.getDescription(),
                t.getDateTransaction(),
                t.getSoldeApres(),
                a == null ? null : a.getId(),
                a == null ? null : a.getReservation().getId(),
                t.getVersement() == null ? null : t.getVersement().getId());
    }

    public VersementDto toDto(VersementMoniteur v) {
        return new VersementDto(
                v.getId(),
                v.getMoniteur().getId(),
                nom(v.getMoniteur().getUtilisateur()),
                v.getMontant(),
                v.getDateVersement(),
                v.getReference(),
                v.getDescription(),
                nom(v.getEnregistrePar()));
    }

    public NotificationDto toDto(Notification n) {
        return new NotificationDto(n.getId(), n.getTitre(), n.getMessage(), n.getReservationId(),
                n.isLue(), n.getDateCreation());
    }

    private static String nom(Utilisateur u) {
        return u == null ? null : u.getNom();
    }
}
