package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Enum.StatutReclamation;
import tn.fst.autoecole1.Entity.Reclamation;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.reclamation.ReclamationDto;
import tn.fst.autoecole1.dto.reclamation.ReclamationRequest;
import tn.fst.autoecole1.dto.reclamation.ReclamationStatutDto;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
import tn.fst.autoecole1.mapper.ReclamationMapper;
import tn.fst.autoecole1.repository.ReclamationRepository;
import tn.fst.autoecole1.repository.ReservationRepository;
import tn.fst.autoecole1.repository.UtilisateurRepository;

import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Transactional
public class ReclamationServiceImpl implements ReclamationService {

    private static final Pattern RESERVATION_REFERENCE = Pattern.compile("^booking#(\\d+)$");
    private static final int PIECE_MAX_OCTETS = 2 * 1024 * 1024;

    private final ReclamationRepository reclamationRepository;
    private final ReservationRepository reservationRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final StorageService storageService;
    private final CurrentUserService currentUser;
    private final ReclamationMapper mapper;

    public ReclamationServiceImpl(ReclamationRepository reclamationRepository,
                              ReservationRepository reservationRepository,
                              UtilisateurRepository utilisateurRepository,
                              StorageService storageService,
                              CurrentUserService currentUser,
                              ReclamationMapper mapper) {
        this.reclamationRepository = reclamationRepository;
        this.reservationRepository = reservationRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.storageService = storageService;
        this.currentUser = currentUser;
        this.mapper = mapper;
    }

    /** Vérifie le rôle administrateur, puis renvoie toutes les réclamations. */
    @Transactional(readOnly = true)
    @Override
    public List<ReclamationDto> toutes() {
        currentUser.requireRole(Role.admin);
        return reclamationRepository.findAll().stream().map(this::versDto).toList();
    }

    /**
     * Trouve la personne concernée à partir de la réservation ou de son id, ajoute la pièce jointe éventuelle
     * et enregistre la réclamation.
     */
    @Override
    public ReclamationDto creer(ReclamationRequest request) {
        Utilisateur auteur = currentUser.requireUser();
        if (request == null || request.raison() == null || request.raison().isBlank()) {
            throw invalide("Veuillez saisir la raison de la réclamation.");
        }

        Reservation reservation = null;
        Utilisateur personneConcernee;
        if (request.reservationRef() != null && !request.reservationRef().isBlank()) {
            reservation = trouverReservation(request.reservationRef().trim());
            personneConcernee = autrePartie(reservation, auteur);
        } else if (request.personneConcerneeId() != null) {
            personneConcernee = personneConcernee(auteur, request.personneConcerneeId());
        } else {
            throw invalide("Personne concernée manquante.");
        }
        Reclamation reclamation = mapper.nouvelle(request, auteur, reservation, personneConcernee);
        joindrePiece(reclamation, request);
        return versDto(reclamationRepository.saveAndFlush(reclamation));
    }

    /** Vérifie le rôle administrateur, puis passe la réclamation au statut « traitée ». */
    @Override
    public ReclamationStatutDto traiter(Integer id) {
        currentUser.requireRole(Role.admin);
        Reclamation reclamation = reclamationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Réclamation introuvable."));
        reclamation.setStatut(StatutReclamation.traitee);
        return mapper.toStatut(reclamation);
    }

    /** Retrouve la réservation à partir d'une référence de la forme "booking#12". */
    private Reservation trouverReservation(String reference) {
        Matcher matcher = RESERVATION_REFERENCE.matcher(reference);
        if (!matcher.matches()) {
            throw invalide("Référence de réservation invalide.");
        }
        Integer id;
        try {
            id = Integer.valueOf(matcher.group(1));
        } catch (NumberFormatException e) {
            throw invalide("Réservation invalide.");
        }
        return reservationRepository.findById(id).orElseThrow(() -> invalide("Réservation introuvable."));
    }

    /** L'autre participant de la séance : le moniteur pour le candidat, le candidat pour le moniteur. */
    private static Utilisateur autrePartie(Reservation reservation, Utilisateur auteur) {
        if (auteur.getRole() == Role.eleve && reservation.getEleve().getId().equals(auteur.getId())) {
            return reservation.getMoniteur().getUtilisateur();
        }
        if (auteur.getRole() == Role.moniteur && reservation.getMoniteur().getId().equals(auteur.getId())) {
            return reservation.getEleve().getUtilisateur();
        }
        throw new BusinessException("Cette réservation ne vous appartient pas.", HttpStatus.FORBIDDEN);
    }

    /** Sans réservation : un candidat peut réclamer un moniteur, et un moniteur un candidat. */
    private Utilisateur personneConcernee(Utilisateur auteur, Integer id) {
        return utilisateurRepository.findById(id)
                .filter(p -> (auteur.getRole() == Role.eleve && p.getRole() == Role.moniteur)
                        || (auteur.getRole() == Role.moniteur && p.getRole() == Role.eleve))
                .orElseThrow(() -> invalide("Personne concernée invalide."));
    }

    /**
     * Décode la pièce jointe (data URL en base64), vérifie sa taille (2 Mo maximum) et l'enregistre. Ne fait
     * rien s'il n'y en a pas.
     */
    private void joindrePiece(Reclamation reclamation, ReclamationRequest request) {
        if (request.pieceData() == null || request.pieceData().isBlank()) {
            return;
        }
        String[] dataUrl = request.pieceData().split(",", 2);
        if (dataUrl.length != 2 || !dataUrl[0].startsWith("data:")) {
            throw invalide("Format de pièce jointe invalide.");
        }
        byte[] contenu;
        try {
            contenu = Base64.getDecoder().decode(dataUrl[1]);
        } catch (IllegalArgumentException e) {
            throw invalide("Contenu de pièce jointe invalide.");
        }
        if (contenu.length == 0) {
            throw invalide("La pièce jointe est vide.");
        }
        if (contenu.length > PIECE_MAX_OCTETS) {
            throw invalide("La pièce jointe ne doit pas dépasser 2 Mo.");
        }
        mapper.joindrePiece(request, storageService.store(contenu, request.pieceNom()), reclamation);
    }

    /** Convertit la réclamation en DTO, en lisant sa pièce jointe dans le stockage. */
    private ReclamationDto versDto(Reclamation reclamation) {
        return mapper.toDto(reclamation, storageService::load);
    }

    /** Erreur 400 (requête invalide) avec ce message. */
    private static BusinessException invalide(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST);
    }
}
