package tn.fst.autoecole1.Entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tn.fst.autoecole1.Entity.Enum.AnnulePar;
import tn.fst.autoecole1.Entity.Enum.TypeAnnulation;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Trace d'une annulation (ou d'une absence signalée) avec le détail du calcul financier.
 * Une réservation ne peut avoir qu'une seule annulation (contrainte d'unicité).
 */
@Entity
@Table(name = "annulations",
        uniqueConstraints = @UniqueConstraint(name = "uq_annulation_reservation", columnNames = "reservation_id"))
@Getter @Setter @NoArgsConstructor
public class Annulation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "annule_par", nullable = false, length = 20)
    private AnnulePar annulePar;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "type_annulation", nullable = false, length = 20)
    private TypeAnnulation type = TypeAnnulation.ANNULATION;

    /** Utilisateur ayant effectué l'action (candidat ou moniteur). */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auteur_id", nullable = false)
    private Utilisateur auteur;

    @Column(columnDefinition = "TEXT")
    private String motif;

    @Column(name = "date_annulation", nullable = false)
    private LocalDateTime dateAnnulation;

    /** Délai restant avant la séance au moment de l'annulation (négatif pour une absence). */
    @Column(name = "delai_minutes", nullable = false)
    private long delaiMinutes;

    /** Montant réellement payé pour la séance (lu en base, jamais reçu du frontend). */
    @Column(name = "montant_seance", nullable = false, precision = 10, scale = 2)
    private BigDecimal montantSeance = BigDecimal.ZERO;

    @Column(name = "pourcentage_remboursement", nullable = false)
    private int pourcentageRemboursement;

    @Column(name = "frais_annulation", nullable = false, precision = 10, scale = 2)
    private BigDecimal fraisAnnulation = BigDecimal.ZERO;

    @Column(name = "montant_remboursement", nullable = false, precision = 10, scale = 2)
    private BigDecimal montantRemboursement = BigDecimal.ZERO;

    @Column(name = "indemnite_moniteur", nullable = false, precision = 10, scale = 2)
    private BigDecimal indemniteMoniteur = BigDecimal.ZERO;

    /**
     * Indemnité du moniteur validée par l'administrateur (créditée sur son portefeuille).
     * Les annulations antérieures à cette règle avaient été créditées immédiatement : DEFAULT TRUE.
     */
    @Column(name = "indemnite_validee", nullable = false, columnDefinition = "BOOLEAN NOT NULL DEFAULT TRUE")
    private boolean indemniteValidee = false;
}
