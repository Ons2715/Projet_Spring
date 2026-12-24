package tn.fst.autoecole1.dto.utilisateur;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

/** Profil de l'utilisateur connecté ; les champs propres à un rôle sont omis lorsqu'ils sont absents. */
public record ProfilDto(
        Integer id,
        String nom,
        String name,
        String firstName,
        String lastName,
        String email,
        String telephone,
        String phone,
        String adresse,
        String address,
        String photo,
        String role,
        @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("heures_effectuees") BigDecimal heuresEffectuees,
        @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("heures_totales") Integer heuresTotales,
        @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("formation_nom") String formationNom,
        @JsonInclude(JsonInclude.Include.NON_NULL) @JsonProperty("id_formation") Integer idFormation,
        @JsonInclude(JsonInclude.Include.NON_NULL) String voiture) { }
