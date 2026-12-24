package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Enum.StatutReservation;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.formation.FormationDtos.ChoixFormationDto;
import tn.fst.autoecole1.dto.formation.FormationDtos.ChoixFormationRequest;
import tn.fst.autoecole1.dto.moniteur.CandidatDto;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
import tn.fst.autoecole1.mapper.MoniteurMapper;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.FormationRepository;
import tn.fst.autoecole1.repository.ReservationRepository;

import java.util.List;

@Service
@Transactional
public class EleveServiceImpl implements EleveService {

    private final EleveRepository eleveRepository;
    private final FormationRepository formationRepository;
    private final ReservationRepository reservationRepository;
    private final CurrentUserService currentUser;
    private final MoniteurMapper mapper;

    public EleveServiceImpl(EleveRepository eleveRepository, FormationRepository formationRepository,
                        ReservationRepository reservationRepository, CurrentUserService currentUser,
                        MoniteurMapper mapper) {
        this.eleveRepository = eleveRepository;
        this.formationRepository = formationRepository;
        this.reservationRepository = reservationRepository;
        this.currentUser = currentUser;
        this.mapper = mapper;
    }

    /** Candidats de la formation du moniteur connecté. */
    @Transactional(readOnly = true)
    @Override
    public List<CandidatDto> mesCandidats() {
        Integer moniteurId = currentUser.requireRole(Role.moniteur).getId();
        return eleveRepository.findStudentsByMonitorId(moniteurId).stream()
                .map(eleve -> mapper.toCandidat(eleve, heuresConduiteEffectuees(eleve.getId())))
                .toList();
    }

    /** Un élève choisit sa propre formation ; l'administrateur peut choisir celle de n'importe quel élève. */
    @Override
    public ChoixFormationDto choisirFormation(Integer eleveId, ChoixFormationRequest request) {
        Utilisateur utilisateur = currentUser.requireUser();
        if (utilisateur.getRole() != Role.admin && !utilisateur.getId().equals(eleveId)) {
            throw new BusinessException("Vous ne pouvez modifier que votre propre formation.", HttpStatus.FORBIDDEN);
        }
        if (request == null || request.formationId() == null) {
            throw new BusinessException("Veuillez choisir une formation.", HttpStatus.BAD_REQUEST);
        }
        Eleve eleve = eleveRepository.findById(eleveId)
                .orElseThrow(() -> new NotFoundException("Élève introuvable."));
        Formation formation = formationRepository.findById(request.formationId())
                .orElseThrow(() -> new BusinessException("Formation introuvable.", HttpStatus.BAD_REQUEST));
        eleve.setFormation(formation);
        return new ChoixFormationDto("Formation affectée avec succès.", eleve.getId(), formation.getId());
    }

    /** Heures de conduite : 0 au départ, +1 par séance effectuée (terminée, validée par le moniteur). */
    private long heuresConduiteEffectuees(Integer eleveId) {
        return reservationRepository.findByEleveId(eleveId).stream()
                .filter(r -> r.getStatut() == StatutReservation.terminee)
                .count();
    }
}
