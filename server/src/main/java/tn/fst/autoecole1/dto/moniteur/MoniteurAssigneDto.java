package tn.fst.autoecole1.dto.moniteur;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import tn.fst.autoecole1.Entity.Moniteur;

/** Moniteur affecté à la formation de l'élève connecté (noms de champs attendus par le frontend). */
public record MoniteurAssigneDto(
        boolean assigned,
        @JsonInclude(JsonInclude.Include.NON_NULL) Integer id,
        String nom,
        String firstName,
        String lastName,
        String telephone,
        String phone,
        String email,
        String photo,
        @JsonProperty("formation_nom") String formationNom,
        @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("formation_id") Integer formationId,
        @JsonInclude(JsonInclude.Include.NON_NULL) String message) { }
