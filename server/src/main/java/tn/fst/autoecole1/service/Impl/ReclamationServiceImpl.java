package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.fst.autoecole1.Entity.Reclamation;
import tn.fst.autoecole1.repository.ReclamationRepository;

import java.util.List;

@Service
@Transactional
public class ReclamationServiceImpl implements ReclamationService {

    private final ReclamationRepository reclamationRepository;

    public ReclamationServiceImpl(
            ReclamationRepository reclamationRepository) {
        this.reclamationRepository = reclamationRepository;
    }

    @Override
    public List<Reclamation> getAllReclamations() {
        return reclamationRepository.findAll();
    }

    @Override
    public Reclamation getReclamationById(Integer id) {
        return reclamationRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Réclamation introuvable"));
    }

    @Override
    public Reclamation saveReclamation(Reclamation reclamation) {
        return reclamationRepository.save(reclamation);
    }

    @Override
    public Reclamation updateReclamation(
            Integer id, Reclamation reclamation) {
        getReclamationById(id);
        return reclamationRepository.save(reclamation);
    }

    @Override
    public void deleteReclamation(Integer id) {
        reclamationRepository.delete(getReclamationById(id));
    }
}