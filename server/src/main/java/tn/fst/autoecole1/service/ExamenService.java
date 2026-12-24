package tn.fst.autoecole1.service;

import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenRequest;
import java.util.List;

public interface ExamenService {

    List<ExamenDto> lister();

    ExamenDto detail(Integer id);

    ExamenDto creer(ExamenRequest request);

    ExamenDto modifier(Integer id, ExamenRequest request);

    void supprimer(Integer id);
}
