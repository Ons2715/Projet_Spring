package tn.fst.autoecole1.Entity;




import tn.fst.autoecole1.Entity.Enum.StatutReservation;


import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity @Table(name = "reservations")
@Getter @Setter @NoArgsConstructor
public class Reservation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "eleve_id")
    private Eleve eleve;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "moniteur_id")
    private Moniteur moniteur;

    @Column(name = "date_reservation", nullable = false)
    private LocalDateTime dateReservation;

    @Column(name = "duree_minutes", nullable = false)
    private int dureeMinutes = 60;

    @Column(name = "adresse_depart", columnDefinition = "TEXT")
    private String adresseDepart;

    // VARCHAR (et non ENUM MySQL) pour pouvoir ajouter des statuts sans casser la base
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private StatutReservation statut = StatutReservation.reservee;

    /** Prix de la séance figé au moment de la réservation (calculé côté serveur). */
    @Column(name = "prix_seance", precision = 10, scale = 2)
    private BigDecimal prixSeance;

    /** Date à laquelle le moniteur a validé la présence (scan du QR ou saisie du code). */
    @Column(name = "date_validation")
    private LocalDateTime dateValidation;

    /** "QR" ou "CODE". */
    @Column(name = "mode_validation", length = 10)
    private String modeValidation;

    @Column(name = "note_client", columnDefinition = "TEXT")
    private String noteClient;

    @Column(name = "code_validation", nullable = false, length = 6)
    private String codeValidation;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seance_id")
    private Seance seance;              // renseignée quand la réservation est confirmée

    @CreationTimestamp
    @Column(name = "date_creation", updatable = false)
    private LocalDateTime dateCreation;
}
