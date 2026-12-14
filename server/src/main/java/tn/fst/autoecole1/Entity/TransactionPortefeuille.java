package tn.fst.autoecole1.Entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import tn.fst.autoecole1.Entity.Enum.TypeTransaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mouvement d'un portefeuille moniteur. Un crédit est lié à une annulation (au plus un
 * crédit par annulation) et un débit à un versement (au plus un débit par versement).
 */
@Entity
@Table(name = "transactions_portefeuille",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_transaction_annulation", columnNames = "annulation_id"),
                @UniqueConstraint(name = "uq_transaction_versement", columnNames = "versement_id")
        })
@Getter @Setter @NoArgsConstructor
public class TransactionPortefeuille {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "portefeuille_id", nullable = false)
    private PortefeuilleMoniteur portefeuille;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 10)
    private TypeTransaction type;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(name = "date_transaction", nullable = false)
    private LocalDateTime dateTransaction;

    /** Solde du portefeuille juste après ce mouvement (traçabilité). */
    @Column(name = "solde_apres", nullable = false, precision = 12, scale = 2)
    private BigDecimal soldeApres;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "annulation_id")
    private Annulation annulation;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "versement_id")
    private VersementMoniteur versement;
}
