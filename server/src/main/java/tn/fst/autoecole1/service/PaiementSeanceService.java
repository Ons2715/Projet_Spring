package tn.fst.autoecole1.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Enum.MethodePaiement;
import tn.fst.autoecole1.Entity.Enum.StatutPaiement;
import tn.fst.autoecole1.Entity.Enum.TypePaiement;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.config.TarificationProperties;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.repository.PaiementRepository;
import tn.fst.autoecole1.service.paiement.PasserellePaiement;
import tn.fst.autoecole1.service.paiement.PasserellePaiementResolver;
import tn.fst.autoecole1.service.paiement.ResultatPasserelle;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Tarification et paiement initial d'une séance de conduite (montants calculés côté serveur). */
@Service
public class PaiementSeanceService {

    private static final BigDecimal SOIXANTE = new BigDecimal("60");

    private final TarificationProperties tarification;
    private final PaiementRepository paiementRepository;
    private final PasserellePaiementResolver passerelles;

    public PaiementSeanceService(TarificationProperties tarification,
                                 PaiementRepository paiementRepository,
                                 PasserellePaiementResolver passerelles) {
        this.tarification = tarification;
        this.paiementRepository = paiementRepository;
        this.passerelles = passerelles;
    }

    public BigDecimal calculerPrix(int dureeMinutes) {
        return tarification.getPrixHeureConduite()
                .multiply(BigDecimal.valueOf(dureeMinutes))
                .divide(SOIXANTE, 2, RoundingMode.HALF_UP);
    }

    /** Fixe le prix de la réservation et enregistre son paiement initial via la passerelle active. */
    @Transactional
    public Paiement payerReservation(Reservation reservation) {
        if (paiementRepository.findByReservationId(reservation.getId()).isPresent()) {
            throw new BusinessException("Cette réservation est déjà payée.", HttpStatus.CONFLICT);
        }
        BigDecimal prix = calculerPrix(reservation.getDureeMinutes());
        reservation.setPrixSeance(prix);
        if (prix.signum() == 0) {
            return null;
        }

        PasserellePaiement passerelle = passerelles.active();
        Paiement paiement = new Paiement();
        paiement.setEleve(reservation.getEleve());
        paiement.setReservation(reservation);
        paiement.setTypePaiement(TypePaiement.HEURES_CONDUITE);
        paiement.setQuantiteHeures(BigDecimal.valueOf(reservation.getDureeMinutes())
                .divide(SOIXANTE, 1, RoundingMode.HALF_UP));
        paiement.setMontant(prix);
        paiement.setMethode(MethodePaiement.carte);
        paiement.setStatut(StatutPaiement.en_attente);
        paiement.setSimule(passerelle.estSimulee());

        ResultatPasserelle resultat = passerelle.encaisser(new PasserellePaiement.DemandeEncaissement(
                prix, paiement.getMethode(), "Séance de conduite #" + reservation.getId()));
        if (resultat.statut() == ResultatPasserelle.Statut.ECHEC) {
            throw new BusinessException("Le paiement de la séance a été refusé : " + resultat.message(),
                    HttpStatus.PAYMENT_REQUIRED);
        }
        if (resultat.statut() == ResultatPasserelle.Statut.CONFIRME) {
            paiement.setStatut(StatutPaiement.valide);
            paiement.setReference(resultat.reference());
        }
        return paiementRepository.save(paiement);
    }
}
