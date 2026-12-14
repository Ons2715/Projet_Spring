package tn.fst.autoecole1.Entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import tn.fst.autoecole1.Entity.Enum.StatutPaiement;
import tn.fst.autoecole1.Entity.Enum.MethodePaiement;
import tn.fst.autoecole1.Entity.Enum.TypePaiement;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name = "paiements")
@Getter @Setter @NoArgsConstructor
public class Paiement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    /** Tranche de formation : absente pour le paiement d'une séance de conduite. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tranche_id")
    private TranchePaiement tranche;

    /** Colonne existante paiements.eleve_id. */
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "eleve_id")
    private Eleve eleve;

    /** Réservation payée (paiement initial d'une séance). Un seul paiement par réservation. */
    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_id", unique = true)
    private Reservation reservation;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_paiement", nullable = false)
    private TypePaiement typePaiement = TypePaiement.TRANCHE_FORMATION;

    @Column(name = "quantite_heures", precision = 4, scale = 1)
    private BigDecimal quantiteHeures;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal montant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutPaiement statut = StatutPaiement.en_attente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MethodePaiement methode = MethodePaiement.especes;

    @CreationTimestamp
    @Column(name = "date_paiement", updatable = false)
    private LocalDateTime datePaiement;

    /** Référence de transaction fournie par la passerelle (préfixe SIM- en simulation). */
    private String reference;

    /** true si le paiement a été traité par la passerelle simulée (environnement de test). */
    @Column(name = "simule")
    private Boolean simule;
}
