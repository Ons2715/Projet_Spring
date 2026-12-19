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
import java.time.Clock;
import java.time.YearMonth;

/** Tarification et paiement initial d'une séance de conduite (montants calculés côté serveur). */
@Service
public class PaiementSeanceService {

    private static final BigDecimal SOIXANTE = new BigDecimal("60");

    private final TarificationProperties tarification;
    private final PaiementRepository paiementRepository;
    private final PasserellePaiementResolver passerelles;
    private final Clock clock;

    public PaiementSeanceService(TarificationProperties tarification,
                                 PaiementRepository paiementRepository,
                                 PasserellePaiementResolver passerelles,
                                 Clock clock) {
        this.tarification = tarification;
        this.paiementRepository = paiementRepository;
        this.passerelles = passerelles;
        this.clock = clock;
    }

    /**
     * Carte saisie par le candidat au moment de confirmer sa réservation.
     * Le numéro complet et le CVV ne sont jamais enregistrés : seuls les 4 derniers
     * chiffres apparaissent dans le libellé envoyé à la passerelle.
     */
    public record CarteBancaire(String titulaire, String numero, String expiration, String cvv) {
        public String derniersChiffres() {
            String chiffres = numero == null ? "" : numero.replaceAll("\\D", "");
            return chiffres.length() >= 4 ? chiffres.substring(chiffres.length() - 4) : chiffres;
        }
    }

    public BigDecimal calculerPrix(int dureeMinutes) {
        return tarification.getPrixHeureConduite()
                .multiply(BigDecimal.valueOf(dureeMinutes))
                .divide(SOIXANTE, 2, RoundingMode.HALF_UP);
    }

    /** Vérifie la carte saisie par le candidat (format, clé de Luhn, date d'expiration, CVV). */
    public void validerCarte(CarteBancaire carte) {
        if (carte == null) {
            throw new BusinessException("Le paiement de la séance est obligatoire pour confirmer la réservation.",
                    HttpStatus.PAYMENT_REQUIRED);
        }
        if (carte.titulaire() == null || carte.titulaire().isBlank() || carte.titulaire().trim().length() > 100) {
            throw invalide("Nom du titulaire de la carte invalide.");
        }
        String numero = carte.numero() == null ? "" : carte.numero().replaceAll("[\\s-]", "");
        if (!numero.matches("\\d{16}") || !luhnValide(numero)) {
            throw invalide("Numéro de carte invalide.");
        }
        String expiration = carte.expiration() == null ? "" : carte.expiration().trim();
        if (!expiration.matches("(0[1-9]|1[0-2])/\\d{2}")) {
            throw invalide("Date d'expiration invalide (format MM/AA).");
        }
        YearMonth exp = YearMonth.of(2000 + Integer.parseInt(expiration.substring(3)),
                Integer.parseInt(expiration.substring(0, 2)));
        if (exp.isBefore(YearMonth.now(clock))) {
            throw invalide("La carte est expirée.");
        }
        if (carte.cvv() == null || !carte.cvv().trim().matches("\\d{3}")) {
            throw invalide("Code de sécurité (CVV) invalide.");
        }
    }

    /** Paiement initial avec la carte saisie par le candidat (validée avant l'encaissement). */
    @Transactional
    public Paiement payerReservation(Reservation reservation, CarteBancaire carte) {
        validerCarte(carte);
        return payer(reservation, " - carte **** " + carte.derniersChiffres());
    }

    /** Fixe le prix de la réservation et enregistre son paiement initial via la passerelle active. */
    @Transactional
    public Paiement payerReservation(Reservation reservation) {
        return payer(reservation, "");
    }

    private Paiement payer(Reservation reservation, String detailCarte) {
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
                prix, paiement.getMethode(), "Séance de conduite #" + reservation.getId() + detailCarte));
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

    private static boolean luhnValide(String numero) {
        int somme = 0;
        boolean doubler = false;
        for (int i = numero.length() - 1; i >= 0; i--) {
            int chiffre = numero.charAt(i) - '0';
            if (doubler) {
                chiffre *= 2;
                if (chiffre > 9) {
                    chiffre -= 9;
                }
            }
            somme += chiffre;
            doubler = !doubler;
        }
        return somme % 10 == 0;
    }

    private static BusinessException invalide(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST);
    }
}
