package tn.fst.autoecole1.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Versement réel effectué par l'auto-école à un moniteur, enregistré par un administrateur. */
@Entity
@Table(name = "versements_moniteurs",
        uniqueConstraints = @UniqueConstraint(name = "uq_versement_reference", columnNames = "reference"))
@Getter @Setter @NoArgsConstructor
public class VersementMoniteur {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "moniteur_id", nullable = false)
    private Moniteur moniteur;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal montant;

    @Column(name = "date_versement", nullable = false)
    private LocalDateTime dateVersement;

    @Column(nullable = false, length = 100)
    private String reference;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enregistre_par_id", nullable = false)
    private Utilisateur enregistrePar;
}
