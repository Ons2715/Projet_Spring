package tn.fst.autoecole1.service;

import java.time.LocalDate;
import java.util.List;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.HistoriqueDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.MotDePasseRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.StatutRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.TableauDeBordDto;
import tn.fst.autoecole1.dto.commun.PageDto;

public interface AdminService {

    List<CompteDto> listerComptes();

    PageDto<CompteDto> listerCandidatsPagines(int page, int size, String recherche);

    HistoriqueDto historique(Integer id);

    CompteDto creerCompte(CompteRequest request);

    CompteDto modifierCompte(Integer id, CompteRequest request);

    CompteDto changerStatut(Integer id, StatutRequest request);

    void reinitialiserMotDePasse(Integer id, MotDePasseRequest request);

    void supprimerCompte(Integer id);

    TableauDeBordDto tableauDeBord(LocalDate du, LocalDate au);
}
