package tn.fst.autoecole1.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.auth.AuthDtos.AuthResponse;
import tn.fst.autoecole1.dto.auth.AuthDtos.UserDto;

/** Conversion Utilisateur -> réponse d'authentification (login / inscription). */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface AuthMapper {

    @Mapping(target = "name", source = "nom")
    @Mapping(target = "firstName", source = "nom")
    @Mapping(target = "photo", source = "photoProfil")
    UserDto toUser(Utilisateur utilisateur);

    @Mapping(target = "user", source = "utilisateur")
    @Mapping(target = "token", source = "token")
    AuthResponse toAuthResponse(Utilisateur utilisateur, String token);
}
