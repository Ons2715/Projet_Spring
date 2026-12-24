package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.fst.autoecole1.Entity.Seance;
import tn.fst.autoecole1.repository.SeanceRepository;

import java.util.List;

@Service
@Transactional
public class SeanceServiceImpl implements SeanceService {

    private final SeanceRepository seanceRepository;

    public SeanceServiceImpl(SeanceRepository seanceRepository) {
        this.seanceRepository = seanceRepository;
    }

    @Override
    public List<Seance> getAllSeances() {
        return seanceRepository.findAll();
    }

    @Override
    public Seance getSeanceById(Integer id) {
        return seanceRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("Séance introuvable"));
    }

    @Override
    public Seance saveSeance(Seance seance) {
        return seanceRepository.save(seance);
    }

    @Override
    public Seance updateSeance(Integer id, Seance seance) {
        getSeanceById(id);
        return seanceRepository.save(seance);
    }

    @Override
    public void deleteSeance(Integer id) {
        seanceRepository.delete(getSeanceById(id));
    }
}