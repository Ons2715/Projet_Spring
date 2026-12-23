package tn.fst.autoecole1.mapper;

import org.springframework.stereotype.Component;
import tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen;
import tn.fst.autoecole1.Entity.Examen;
import tn.fst.autoecole1.Entity.InscriptionExamen;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.InscriptionExamenDto;

/** Conversion des sessions et inscriptions d'examen en DTO (à appeler dans une transaction : relations LAZY). */
@Component
public class ExamenMapper {

    public ExamenDto toDto(Examen e, long placesOccupees) {
        return new ExamenDto(e.getId(), e.getTypeExamen(), e.getDateExamen(), e.getLieu(), e.getCapacite(),
                placesOccupees, e.getStatut(), e.getDateCreation());
    }

    /** {@code statut} : statut effectif calculé par le service (une demande hors délai apparaît expirée). */
    public InscriptionExamenDto toDto(InscriptionExamen i, StatutInscriptionExamen statut) {
        Examen examen = i.getExamen();
        Utilisateur candidat = i.getEleve().getUtilisateur();
        return new InscriptionExamenDto(i.getId(), examen.getId(), examen.getTypeExamen(), examen.getDateExamen(),
                examen.getLieu(), candidat.getId(), candidat.getNom(), candidat.getTelephone(),
                statut, i.getDateDemande(), i.getDateLimiteReponse(), i.getDateReponse(),
                i.getMotifRefus(), i.getNote(), i.getRemarque());
    }
}
