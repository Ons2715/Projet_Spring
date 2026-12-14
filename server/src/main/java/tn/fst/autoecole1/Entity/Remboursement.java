package tn.fst.autoecole1.Entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tn.fst.autoecole1.Entity.Enum.StatutRemboursement;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Demande de remboursement d'un paiement. Le statut ne passe à EFFECTUE qu'après
 * confirmation de la passerelle de paiement (ou confirmation manuelle d'un administrateur).
 */
@Entity
@Table(name = "remboursements",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_remboursement_annulation", columnNames = "annulation_id"),
                @UniqueConstraint(name = "uq_remboursement_reference", columnNames = "reference_transaction")
        })
@Getter @Setter @NoArgsConstructor
public class Remboursement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paiement_id", nullable = false)
    private Paiement paiement;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "annulation_id", nullable = false)
    private Annulation annulation;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private StatutRemboursement statut = StatutRemboursement.EN_ATTENTE;

    @Column(name = "date_demande", nullable = false)
    private LocalDateTime dateDemande;

    @Column(name = "date_remboursement")
    private LocalDateTime dateRemboursement;

    /** Référence renvoyée par la passerelle lors de la confirmation. */
    @Column(name = "reference_transaction", length = 100)
    private String referenceTransaction;

    /** Code de la passerelle utilisée (ex. "simulation", "manuel"). */
    @Column(length = 40)
    private String passerelle;

    /** true si le remboursement a été confirmé par la passerelle simulée (test). */
    @Column(nullable = false)
    private boolean simule;

    @Column(name = "message_passerelle", columnDefinition = "TEXT")
    private String messagePasserelle;

    @Column(nullable = false)
    private int tentatives;

    /** Administrateur ayant confirmé manuellement ou relancé le remboursement. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "traite_par_id")
    private Utilisateur traitePar;

    @Version
    private Long version;
}
