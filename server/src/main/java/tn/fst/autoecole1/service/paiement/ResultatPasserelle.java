package tn.fst.autoecole1.service.paiement;

/** Réponse d'une passerelle : seul CONFIRME permet de considérer l'opération comme effectuée. */
public record ResultatPasserelle(Statut statut, String reference, String message) {

    public enum Statut {
        /** La passerelle a confirmé l'opération. */
        CONFIRME,
        /** Opération acceptée mais pas encore confirmée (traitement asynchrone, ou manuel). */
        EN_ATTENTE,
        /** Opération refusée ou en erreur. */
        ECHEC
    }

    /** Résultat d'une opération confirmée, avec sa référence de transaction. */
    public static ResultatPasserelle confirme(String reference, String message) {
        return new ResultatPasserelle(Statut.CONFIRME, reference, message);
    }

    /** Résultat d'une opération pas encore confirmée, donc sans référence. */
    public static ResultatPasserelle enAttente(String message) {
        return new ResultatPasserelle(Statut.EN_ATTENTE, null, message);
    }

    /** Résultat d'une opération refusée ou en erreur, sans référence. */
    public static ResultatPasserelle echec(String message) {
        return new ResultatPasserelle(Statut.ECHEC, null, message);
    }
}
