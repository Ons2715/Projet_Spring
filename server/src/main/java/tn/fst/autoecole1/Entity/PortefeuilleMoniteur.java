package tn.fst.autoecole1.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Solde interne représentant les indemnités dues à un moniteur.
 * Les paiements des candidats restent centralisés au niveau de l'auto-école.
 */
@Entity
@Table(name = "portefeuilles_moniteurs",
        uniqueConstraints = @UniqueConstraint(name = "uq_portefeuille_moniteur", columnNames = "moniteur_id"))
@Getter @Setter @NoArgsConstructor
public class PortefeuilleMoniteur {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "moniteur_id", nullable = false)
    private Moniteur moniteur;

    /** Montant dû au moniteur (indemnités créditées - versements effectués). */
    @Column(name = "solde_disponible", nullable = false, precision = 12, scale = 2)
    private BigDecimal soldeDisponible = BigDecimal.ZERO;

    @Column(name = "montant_total_credite", nullable = false, precision = 12, scale = 2)
    private BigDecimal montantTotalCredite = BigDecimal.ZERO;

    @Column(name = "montant_total_verse", nullable = false, precision = 12, scale = 2)
    private BigDecimal montantTotalVerse = BigDecimal.ZERO;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Version
    private Long version;
}
