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
        public String derniersChiffres() {
            String chiffres = numero == null ? "" : numero.replaceAll("\\D", "");
            return chiffres.length() >= 4 ? chiffres.substring(chiffres.length() - 4) : chiffres;
        }
    }

    BigDecimal calculerPrix(int dureeMinutes);

    void validerCarte(CarteBancaire carte);

    Paiement payerReservation(Reservation reservation, CarteBancaire carte);

    Paiement payerReservation(Reservation reservation);
}