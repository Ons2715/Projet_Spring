package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Examen;
=======
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenRequest;
import java.util.List;

public interface ExamenService {

    List<ExamenDto> lister();

<<<<<<< HEAD
    private final ExamenRepository examenRepository;
    private final InscriptionExamenRepository inscriptionRepository;
    private final InscriptionExamenService inscriptionService;
    private final Clock clock;
    private final ExamenMapper mapper;

    public ExamenService(ExamenRepository examenRepository,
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
=======
    ExamenDto detail(Integer id);

    ExamenDto creer(ExamenRequest request);
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)

    ExamenDto modifier(Integer id, ExamenRequest request);

<<<<<<< HEAD
    @Transactional(readOnly = true)
    public ExamenDto detail(Integer id) {
        return toDto(examenRepository.findById(id).orElseThrow(ExamenService::introuvable));
    }

    @Transactional
    public ExamenDto creer(ExamenRequest request) {
        valider(request);
        exigerDateFuture(request.dateExamen());
        Examen examen = new Examen();
        mapper.appliquer(request, examen);
        return toDto(examenRepository.save(examen));
    }

    @Transactional
    public ExamenDto modifier(Integer id, ExamenRequest request) {
        valider(request);
        // Le verrou précède toute lecture : aucune place ne peut être prise pendant la vérification.
        Examen examen = examenRepository.findByIdForUpdate(id).orElseThrow(ExamenService::introuvable);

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

    @Transactional
    public void supprimer(Integer id) {
        Examen examen = examenRepository.findByIdForUpdate(id).orElseThrow(ExamenService::introuvable);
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
=======
    void supprimer(Integer id);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
