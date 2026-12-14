package tn.fst.autoecole1.Entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Demande de réinitialisation du mot de passe.
 * Le code à 6 chiffres n'est jamais stocké en clair : seul son hash BCrypt est conservé.
 */
@Entity
@Table(name = "reinitialisations_mot_de_passe",
        indexes = @Index(name = "idx_reinit_utilisateur", columnList = "utilisateur_id"))
@Getter @Setter @NoArgsConstructor
public class ReinitialisationMotDePasse {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Column(name = "code_hash", nullable = false)
    private String codeHash;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Column(name = "date_expiration", nullable = false)
    private LocalDateTime dateExpiration;

    @Column(nullable = false)
    private int tentatives = 0;

    @Column(nullable = false)
    private boolean utilise = false;
}
