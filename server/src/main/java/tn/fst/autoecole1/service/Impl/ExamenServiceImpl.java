package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Examen;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenRequest;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
import tn.fst.autoecole1.mapper.ExamenMapper;
import tn.fst.autoecole1.repository.ExamenRepository;
import tn.fst.autoecole1.repository.InscriptionExamenRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Sessions d'examen (création, modification et suppression par l'administrateur). */
@Service
public class ExamenServiceImpl implements ExamenService {

    private static final int LIEU_MAX = 255;

    private final ExamenRepository examenRepository;
    private final InscriptionExamenRepository inscriptionRepository;
    private final InscriptionExamenService inscriptionService;
    private final Clock clock;
    private final ExamenMapper mapper;

    public ExamenServiceImpl(ExamenRepository examenRepository,
                         InscriptionExamenRepository inscriptionRepository,
                         InscriptionExamenService inscriptionService,
                         Clock clock,
                         ExamenMapper mapper) {
        this.examenRepository = examenRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.inscriptionService = inscriptionService;
        this.clock = clock;
        this.mapper = mapper;
    }

    /** Toutes les sessions, de la plus récente à la plus ancienne, avec leurs places occupées. */
    @Transactional(readOnly = true)
    @Override
    public List<ExamenDto> lister() {
        List<Examen> examens = examenRepository.findAll(Sort.by(Sort.Direction.DESC, "dateExamen"));
        Map<Integer, Long> occupees = inscriptionService.placesOccupees(examens);
        return examens.stream().map(e -> mapper.toDto(e, occupees.getOrDefault(e.getId(), 0L))).toList();
    }

    /** Charge la session, ou lève une erreur « introuvable ». */
    @Transactional(readOnly = true)
    @Override
    public ExamenDto detail(Integer id) {
        return toDto(examenRepository.findById(id).orElseThrow(ExamenServiceImpl::introuvable));
    }

    /** Vérifie les champs et la date (dans le futur), puis enregistre la session. */
    @Transactional
    @Override
    public ExamenDto creer(ExamenRequest request) {
        valider(request);
        exigerDateFuture(request.dateExamen());
        Examen examen = new Examen();
        mapper.appliquer(request, examen);
        return toDto(examenRepository.save(examen));
    }

    /**
     * Refuse de changer le type s'il y a des inscriptions, ou de réduire la capacité sous le nombre de places
     * occupées. Un changement de date recalcule les dates limites de réponse.
     */
    @Transactional
    @Override
    public ExamenDto modifier(Integer id, ExamenRequest request) {
        valider(request);
        // Le verrou précède toute lecture : aucune place ne peut être prise pendant la vérification.
        Examen examen = examenRepository.findByIdForUpdate(id).orElseThrow(ExamenServiceImpl::introuvable);

        boolean dateModifiee = !request.dateExamen().equals(examen.getDateExamen());
        if (dateModifiee) {
            exigerDateFuture(request.dateExamen());
        }
        if (request.typeExamen() != examen.getTypeExamen() && inscriptionRepository.countByExamenId(id) > 0) {
            throw new BusinessException("Le type d'une session qui a des inscriptions ne peut pas être modifié.",
                    HttpStatus.CONFLICT);
        }
        long occupees = placesOccupees(examen);
        if (request.capacite() < occupees) {
            throw new BusinessException("La capacité ne peut pas être inférieure aux " + occupees
                    + " place(s) déjà occupée(s).", HttpStatus.CONFLICT);
        }

        mapper.appliquer(request, examen);
        if (dateModifiee) {
            inscriptionService.recalculerDatesLimites(examen);
        }
        return toDto(examen);
    }

    /** Verrouille la session, puis la supprime seulement si elle n'a aucune inscription. */
    @Transactional
    @Override
    public void supprimer(Integer id) {
        Examen examen = examenRepository.findByIdForUpdate(id).orElseThrow(ExamenServiceImpl::introuvable);
        if (inscriptionRepository.countByExamenId(id) > 0) {
            throw new BusinessException("Cette session a des inscriptions : annulez-la au lieu de la supprimer.",
                    HttpStatus.CONFLICT);
        }
        examenRepository.delete(examen);
    }

    // ------------------------------------------------------------------ Interne

    /** Vérifie les champs obligatoires : type, date, lieu et capacité. */
    private static void valider(ExamenRequest request) {
        if (request.typeExamen() == null) {
            throw invalide("Le type d'examen est obligatoire.");
        }
        if (request.dateExamen() == null) {
            throw invalide("La date de l'examen est obligatoire.");
        }
        if (request.lieu() == null || request.lieu().isBlank()) {
            throw invalide("Le lieu de l'examen est obligatoire.");
        }
        if (request.lieu().trim().length() > LIEU_MAX) {
            throw invalide("Le lieu ne peut pas dépasser " + LIEU_MAX + " caractères.");
        }
        if (request.capacite() == null || request.capacite() < 1) {
            throw invalide("La capacité doit être d'au moins une place.");
        }
    }

    /** Refuse une date passée. */
    private void exigerDateFuture(LocalDateTime date) {
        if (!date.isAfter(LocalDateTime.now(clock))) {
            throw invalide("La date de l'examen doit être dans le futur.");
        }
    }

    /** Nombre de places occupées d'une seule session. */
    private long placesOccupees(Examen examen) {
        return inscriptionService.placesOccupees(List.of(examen)).getOrDefault(examen.getId(), 0L);
    }

    /** Convertit la session en DTO avec ses places occupées. */
    private ExamenDto toDto(Examen examen) {
        return mapper.toDto(examen, placesOccupees(examen));
    }

    /** Erreur 400 (requête invalide) avec ce message. */
    private static BusinessException invalide(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST);
    }

    /** Erreur 404 : la session n'existe pas. */
    private static NotFoundException introuvable() {
        return new NotFoundException("Examen introuvable.");
    }
}
