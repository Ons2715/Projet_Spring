package tn.fst.autoecole1.service;

<<<<<<< HEAD
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.Entity.Formation;

=======
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
import tn.fst.autoecole1.dto.auth.RegisterRequest;
import tn.fst.autoecole1.dto.auth.AuthDtos.AuthResponse;
import tn.fst.autoecole1.dto.auth.LoginRequest;

<<<<<<< HEAD
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.mapper.AuthMapper;
import tn.fst.autoecole1.mapper.UtilisateurMapper;
import tn.fst.autoecole1.security.JwtService;
import tn.fst.autoecole1.repository.UtilisateurRepository;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.FormationRepository;
=======
public interface AuthService {
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

<<<<<<< HEAD
    private final UtilisateurRepository utilisateurRepository;
    private final EleveRepository eleveRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final FormationRepository formationRepository;
    private final AuthMapper mapper;
    private final UtilisateurMapper utilisateurMapper;

    public AuthService(
            UtilisateurRepository utilisateurRepository,
            EleveRepository eleveRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            FormationRepository formationRepository,
            AuthMapper mapper,
            UtilisateurMapper utilisateurMapper) {

        this.utilisateurRepository = utilisateurRepository;
        this.eleveRepository = eleveRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.formationRepository = formationRepository;
        this.mapper = mapper;
        this.utilisateurMapper = utilisateurMapper;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        if (request.formationId == null || request.photo == null || request.photo.isBlank()) {
            throw new BusinessException(
                    "Choisissez une formation et ajoutez une photo avant de finaliser l'inscription.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (utilisateurRepository.existsByEmail(request.email)) {
            throw new BusinessException(
                    "Cette adresse email existe déjà.",
                    HttpStatus.CONFLICT
            );
        }

        if (request.photo.length() > 2_000_000) {
            throw new BusinessException("La photo est trop volumineuse.", HttpStatus.BAD_REQUEST);
        }
        Formation formation = formationRepository.findById(request.formationId)
                .orElseThrow(() -> new BusinessException("Formation introuvable.", HttpStatus.BAD_REQUEST));

        Utilisateur utilisateur = utilisateurRepository.save(
                mapper.nouveauCandidat(request, passwordEncoder.encode(request.password)));
        eleveRepository.save(utilisateurMapper.nouvelEleve(utilisateur, formation, LocalDate.now()));

        return createResponse(utilisateur);
    }

    public AuthResponse login(LoginRequest request) {

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(request.email)
                .orElseThrow(() -> new BusinessException(
                        "Email ou mot de passe incorrect.",
                        HttpStatus.UNAUTHORIZED
                ));

        if (!passwordEncoder.matches(
                request.password,
                utilisateur.getMotDePasse())) {

            throw new BusinessException(
                    "Email ou mot de passe incorrect.",
                    HttpStatus.UNAUTHORIZED
            );
        }

        if (!utilisateur.isActif()) {
            throw new BusinessException(
                    "Votre compte a été désactivé par l'administrateur.",
                    HttpStatus.FORBIDDEN
            );
        }

        return createResponse(utilisateur);
    }

    /** Vérifie, avant la suite du parcours d'inscription, qu'aucun compte n'utilise déjà cet email. */
    @Transactional(readOnly = true)
    public boolean emailDisponible(String email) {
        return email != null && !email.isBlank() && !utilisateurRepository.existsByEmail(email.trim());
    }

    private AuthResponse createResponse(Utilisateur utilisateur) {
        return mapper.toAuthResponse(utilisateur, jwtService.genererJeton(utilisateur));
    }
}
=======
    boolean emailDisponible(String email);
}
>>>>>>> 658930f (Séparer les services en interfaces et implémentations)
