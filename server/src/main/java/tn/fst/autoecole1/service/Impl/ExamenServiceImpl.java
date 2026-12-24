package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Enum.StatutExamen;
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
    private final ExamenMapper mapper;
    private final Clock clock;

    public ExamenServiceImpl(ExamenRepository examenRepository,
                             InscriptionExamenRepository inscriptionRepository,
                             InscriptionExamenService inscriptionService,
                             ExamenMapper mapper,
                             Clock clock) {
        this.examenRepository = examenRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.inscriptionService = inscriptionService;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    @Override
    public List<ExamenDto> lister() {
        List<Examen> examens = examenRepository.findAll(Sort.by(Sort.Direction.DESC, "dateExamen"));
        Map<Integer, Long> occupees = inscriptionService.placesOccupees(examens);
        return examens.stream().map(e -> mapper.toDto(e, occupees.getOrDefault(e.getId(), 0L))).toList();
    }

    @Transactional(readOnly = true)
    @Override
    public ExamenDto detail(Integer id) {
        return toDto(examenRepository.findById(id).orElseThrow(ExamenServiceImpl::introuvable));
    }

    @Transactional
    @Override
    public ExamenDto creer(ExamenRequest request) {
        valider(request);
        exigerDateFuture(request.dateExamen());
        Examen examen = new Examen();
        appliquer(examen, request);
        return toDto(examenRepository.save(examen));
    }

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

        appliquer(examen, request);
        if (dateModifiee) {
            inscriptionService.recalculerDatesLimites(examen);
        }
        return toDto(examen);
    }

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

    private void exigerDateFuture(LocalDateTime date) {
        if (!date.isAfter(LocalDateTime.now(clock))) {
            throw invalide("La date de l'examen doit être dans le futur.");
        }
    }

    /** Sans statut dans la requête, le statut actuel est conservé ("programme" pour une nouvelle session). */
    private static void appliquer(Examen examen, ExamenRequest request) {
        examen.setTypeExamen(request.typeExamen());
        examen.setDateExamen(request.dateExamen());
        examen.setLieu(request.lieu().trim());
        examen.setCapacite(request.capacite());
        StatutExamen statut = request.statut();
        if (statut != null) {
            examen.setStatut(statut);
        }
    }

    private long placesOccupees(Examen examen) {
        return inscriptionService.placesOccupees(List.of(examen)).getOrDefault(examen.getId(), 0L);
    }

    private ExamenDto toDto(Examen examen) {
        return mapper.toDto(examen, placesOccupees(examen));
    }

    private static BusinessException invalide(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST);
    }

    private static NotFoundException introuvable() {
        return new NotFoundException("Examen introuvable.");
    }
}