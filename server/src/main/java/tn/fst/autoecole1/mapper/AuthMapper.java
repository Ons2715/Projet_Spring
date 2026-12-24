package tn.fst.autoecole1.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.auth.AuthDtos.AuthResponse;
import tn.fst.autoecole1.dto.auth.AuthDtos.UserDto;
import tn.fst.autoecole1.dto.auth.RegisterRequest;

import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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

    /** Une inscription publique crée toujours un élève. */
    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "nom", source = "request", qualifiedByName = "nomComplet")
    @Mapping(target = "email", source = "request.email")
    @Mapping(target = "telephone", source = "request.telephone")
    @Mapping(target = "adresse", source = "request.adresse", defaultValue = "")
    @Mapping(target = "photoProfil", source = "request.photo")
    @Mapping(target = "motDePasse", source = "motDePasseHache")
    @Mapping(target = "role", constant = "eleve")
    Utilisateur nouveauCandidat(RegisterRequest request, String motDePasseHache);

    @Named("nomComplet")
    static String nomComplet(RegisterRequest request) {
        return Stream.of(request.firstName, request.lastName)
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));
    }
}
