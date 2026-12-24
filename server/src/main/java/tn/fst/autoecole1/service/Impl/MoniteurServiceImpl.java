package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.repository.MoniteurRepository;

import java.util.List;

@Service
@Transactional
public class MoniteurServiceImpl implements MoniteurService {

    private final MoniteurRepository moniteurRepository;

    public MoniteurServiceImpl(MoniteurRepository moniteurRepository) {
        this.moniteurRepository = moniteurRepository;
    }

    @Override
    public List<Moniteur> getAllMoniteurs() {
        return moniteurRepository.findAll();
    }

    @Override
    public Moniteur getMoniteurById(Integer id) {
        return moniteurRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Moniteur introuvable"));
    }

    @Override
    public Moniteur saveMoniteur(Moniteur moniteur) {
        return moniteurRepository.save(moniteur);
    }

    @Override
    public Moniteur updateMoniteur(Integer id, Moniteur moniteur) {
        getMoniteurById(id);
        return moniteurRepository.save(moniteur);
    }

    @Override
    public void deleteMoniteur(Integer id) {
        moniteurRepository.delete(getMoniteurById(id));
    }
}