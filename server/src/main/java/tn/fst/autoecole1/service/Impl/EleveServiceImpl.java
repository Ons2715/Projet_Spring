package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.repository.EleveRepository;

import java.util.List;

@Service
@Transactional
public class EleveServiceImpl implements EleveService {

    private final EleveRepository eleveRepository;

    public EleveServiceImpl(EleveRepository eleveRepository) {
        this.eleveRepository = eleveRepository;
    }

    @Override
    public List<Eleve> getAllEleves() {
        return eleveRepository.findAll();
    }

    @Override
    public Eleve getEleveById(Integer id) {
        return eleveRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Élève introuvable"));
    }

    @Override
    public Eleve saveEleve(Eleve eleve) {
        return eleveRepository.save(eleve);
    }

    @Override
    public Eleve updateEleve(Integer id, Eleve eleve) {
        getEleveById(id);
        return eleveRepository.save(eleve);
    }

    @Override
    public void deleteEleve(Integer id) {
        eleveRepository.delete(getEleveById(id));
    }
}