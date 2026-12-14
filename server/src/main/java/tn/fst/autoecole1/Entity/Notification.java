package tn.fst.autoecole1.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** Notification interne affichée dans l'espace de l'utilisateur. */
@Entity
@Table(name = "notifications")
@Getter @Setter @NoArgsConstructor
public class Notification {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "reservation_id")
    private Integer reservationId;

    @Column(nullable = false)
    private boolean lue;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;
}
