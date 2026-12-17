package tn.fst.autoecole1.Entity.Enum;

public enum StatutInscriptionExamen {
    inscrite,
    presente,
    absente,
    reussie,
    echouee,
    /** Demande du candidat, en attente de réponse de l'admin ou d'un moniteur. */
    en_attente,
    /** Demande refusée (motif obligatoire). */
    refusee,
    /** Demande restée sans réponse jusqu'à sa date limite. */
    expiree
}
