package tn.fst.autoecole1.service;

import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenDto;
import tn.fst.autoecole1.dto.examen.ExamenDtos.ExamenRequest;
import java.util.List;

public interface ExamenService {

    /** Toutes les sessions d'examen avec leur nombre de places occupées. */
    List<ExamenDto> lister();

    /** La session d'examen qui a cet id. */
    ExamenDto detail(Integer id);

    /** Crée une session d'examen à une date future. */
    ExamenDto creer(ExamenRequest request);

    /** Modifie une session d'examen, dans la limite des inscriptions déjà prises. */
    ExamenDto modifier(Integer id, ExamenRequest request);

    /** Supprime une session d'examen sans inscription. */
    void supprimer(Integer id);
}
