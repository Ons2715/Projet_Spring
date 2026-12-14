package tn.fst.autoecole1.Entity.Enum;

public enum StatutRemboursement {
    /** Demande enregistrée, aucune confirmation de la passerelle. */
    EN_ATTENTE,
    /** Confirmé par la passerelle de paiement (ou par l'administrateur pour un remboursement manuel). */
    EFFECTUE,
    /** Refusé ou en erreur côté passerelle : peut être relancé par l'administrateur. */
    ECHEC
}
