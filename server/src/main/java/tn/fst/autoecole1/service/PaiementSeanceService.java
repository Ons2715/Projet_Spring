package tn.fst.autoecole1.service;

import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Reservation;
import java.math.BigDecimal;

public interface PaiementSeanceService {

    /**
     * Carte saisie par le candidat au moment de confirmer sa réservation.
     * Le numéro complet et le CVV ne sont jamais enregistrés : seuls les 4 derniers
     * chiffres apparaissent dans le libellé envoyé à la passerelle.
     */
    record CarteBancaire(String titulaire, String numero, String expiration, String cvv) {
        /** Les 4 derniers chiffres du numéro de carte, seuls à pouvoir être affichés. */
        public String derniersChiffres() {
            String chiffres = numero == null ? "" : numero.replaceAll("\\D", "");
            return chiffres.length() >= 4 ? chiffres.substring(chiffres.length() - 4) : chiffres;
        }
    }

    /** Prix d'une séance selon sa durée en minutes. */
    BigDecimal calculerPrix(int dureeMinutes);

    /** Vérifie les informations de la carte ; lève une erreur si l'une d'elles est invalide. */
    void validerCarte(CarteBancaire carte);

    /** Paie une réservation avec la carte saisie par le candidat. */
    Paiement payerReservation(Reservation reservation, CarteBancaire carte);

    /** Paie une réservation sans informations de carte. */
    Paiement payerReservation(Reservation reservation);
}