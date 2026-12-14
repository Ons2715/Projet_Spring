package tn.fst.autoecole1.Entity.Enum;

public enum StatutReservation {
    reservee,
    terminee,
    /** Statut historique (anciennes annulations, avant la gestion des remboursements). */
    annulee,
    /** Annulée par le moniteur : remboursement intégral du candidat. */
    ANNULEE_PAR_MONITEUR,
    /** Annulée par le candidat : remboursement selon le délai restant. */
    ANNULEE_PAR_CANDIDAT,
    /** Absence du candidat signalée par le moniteur (no-show). */
    ABSENT;

    /** Le créneau redevient-il disponible pour une autre réservation ? */
    public boolean libereCreneau() {
        return this == annulee || this == ANNULEE_PAR_MONITEUR || this == ANNULEE_PAR_CANDIDAT;
    }
}
