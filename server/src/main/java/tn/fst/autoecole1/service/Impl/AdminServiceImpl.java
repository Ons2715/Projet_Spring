package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Annulation;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.AnnulePar;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Enum.StatutPaiement;
import tn.fst.autoecole1.Entity.Enum.StatutReservation;
import tn.fst.autoecole1.Entity.Enum.TypeAnnulation;
import tn.fst.autoecole1.Entity.Enum.TypePaiement;
import tn.fst.autoecole1.Entity.Enum.Voiture;
import tn.fst.autoecole1.Entity.Formation;
import tn.fst.autoecole1.Entity.InscriptionExamen;
import tn.fst.autoecole1.Entity.Moniteur;
import tn.fst.autoecole1.Entity.Paiement;
import tn.fst.autoecole1.Entity.Reservation;
import tn.fst.autoecole1.Entity.Utilisateur;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.ComptesDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.HistoriqueDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.IndicateursDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.JourDto;
import tn.fst.autoecole1.dto.admin.AdminDtos.MotDePasseRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.StatutRequest;
import tn.fst.autoecole1.dto.admin.AdminDtos.TableauDeBordDto;
import tn.fst.autoecole1.dto.commun.PageDto;
import org.springframework.dao.DataIntegrityViolationException;
import tn.fst.autoecole1.dto.admin.AdminDtos.CompteDto;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
import tn.fst.autoecole1.mapper.AdminMapper;
import tn.fst.autoecole1.mapper.UtilisateurMapper;
import tn.fst.autoecole1.repository.AnnulationRepository;
import tn.fst.autoecole1.repository.EleveRepository;
import tn.fst.autoecole1.repository.FormationRepository;
import tn.fst.autoecole1.repository.InscriptionExamenRepository;
import tn.fst.autoecole1.repository.MoniteurRepository;
import tn.fst.autoecole1.repository.PaiementRepository;
import tn.fst.autoecole1.repository.ReservationRepository;
import tn.fst.autoecole1.repository.UtilisateurRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Gestion des comptes utilisateurs et tableau de bord réservations / annulations (administrateur). */
@Service
public class AdminServiceImpl implements AdminService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern TELEPHONE = Pattern.compile("^\\d{8}$");
    private static final int PERIODE_MAX_JOURS = 366;

    private final UtilisateurRepository utilisateurRepository;
    private final EleveRepository eleveRepository;
    private final MoniteurRepository moniteurRepository;
    private final FormationRepository formationRepository;
    private final ReservationRepository reservationRepository;
    private final AnnulationRepository annulationRepository;
    private final PaiementRepository paiementRepository;
    private final InscriptionExamenRepository inscriptionExamenRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUser;
    private final Clock clock;
    private final AdminMapper mapper;
    private final UtilisateurMapper utilisateurMapper;

    public AdminServiceImpl(UtilisateurRepository utilisateurRepository,
                        EleveRepository eleveRepository,
                        MoniteurRepository moniteurRepository,
                        FormationRepository formationRepository,
                        ReservationRepository reservationRepository,
                        AnnulationRepository annulationRepository,
                        PaiementRepository paiementRepository,
                        InscriptionExamenRepository inscriptionExamenRepository,
                        PasswordEncoder passwordEncoder,
                        CurrentUserService currentUser,
                        Clock clock,
                        AdminMapper mapper,
                        UtilisateurMapper utilisateurMapper) {
        this.utilisateurRepository = utilisateurRepository;
        this.eleveRepository = eleveRepository;
        this.moniteurRepository = moniteurRepository;
        this.formationRepository = formationRepository;
        this.reservationRepository = reservationRepository;
        this.annulationRepository = annulationRepository;
        this.paiementRepository = paiementRepository;
        this.inscriptionExamenRepository = inscriptionExamenRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
        this.clock = clock;
        this.mapper = mapper;
        this.utilisateurMapper = utilisateurMapper;
    }

    // ------------------------------------------------------------------ Comptes

    /** Charge tous les comptes, triés par id décroissant, avec leur formation et leurs statistiques. */
    @Transactional(readOnly = true)
    @Override
    public List<CompteDto> listerComptes() {
        currentUser.requireRole(Role.admin);
        List<Utilisateur> utilisateurs = utilisateurRepository.findAll().stream()
                .sorted(Comparator.comparing(Utilisateur::getId).reversed())
                .toList();
        return enrichirComptes(utilisateurs);
    }

    /**
     * Pagination de la liste des candidats (dashboard admin).
     *
     * @param page      numéro de la page (commence à 0)
     * @param size      nombre de candidats par page
     * @param recherche filtre optionnel sur le nom ou l'email
     */
    @Transactional(readOnly = true)
    @Override
    public PageDto<CompteDto> listerCandidatsPagines(int page, int size, String recherche) {
        currentUser.requireRole(Role.admin);
        int taille = Math.min(Math.max(size, 1), 100);
        Pageable pageable = PageRequest.of(Math.max(page, 0), taille, Sort.by("id").descending());
        String filtre = recherche == null ? "" : recherche.trim();

        Page<Utilisateur> resultat = utilisateurRepository.rechercherParRole(Role.eleve, filtre, pageable);

        return new PageDto<>(enrichirComptes(resultat.getContent()), resultat.getNumber(), resultat.getSize(),
                resultat.getTotalElements(), resultat.getTotalPages());
    }

    /** Ajoute à chaque compte sa formation, son moniteur et le résumé de ses séances et examens. */
    private List<CompteDto> enrichirComptes(List<Utilisateur> utilisateurs) {
        Map<Integer, Eleve> eleves = eleveRepository.findAll().stream()
                .collect(Collectors.toMap(Eleve::getId, Function.identity()));
        Map<Integer, Moniteur> moniteurs = moniteurRepository.findAll().stream()
                .collect(Collectors.toMap(Moniteur::getId, Function.identity()));
        Map<Integer, Long> reservationsParUtilisateur = new HashMap<>();
        Map<Integer, List<Reservation>> seancesParUtilisateur = new HashMap<>();
        for (Reservation r : reservationRepository.findAll()) {
            if (r.getEleve() != null) {
                reservationsParUtilisateur.merge(r.getEleve().getId(), 1L, Long::sum);
                seancesParUtilisateur.computeIfAbsent(r.getEleve().getId(), k -> new ArrayList<>()).add(r);
            }
            if (r.getMoniteur() != null) {
                reservationsParUtilisateur.merge(r.getMoniteur().getId(), 1L, Long::sum);
                seancesParUtilisateur.computeIfAbsent(r.getMoniteur().getId(), k -> new ArrayList<>()).add(r);
            }
        }
        List<InscriptionExamen> inscriptions = inscriptionExamenRepository.findAll();

        return utilisateurs.stream()
                .map(u -> {
                    Eleve eleve = eleves.get(u.getId());
                    Moniteur moniteur = moniteurs.get(u.getId());
                    return mapper.toCompte(u, eleve, moniteur, moniteurs.values(),
                            reservationsParUtilisateur.getOrDefault(u.getId(), 0L),
                            mapper.resumeSeances(seancesParUtilisateur.getOrDefault(u.getId(), List.of())),
                            mapper.resumeExamens(examensConcernes(u, moniteur, inscriptions)));
                })
                .toList();
    }

    // ------------------------------------------------------------------ Historiques

    /** Historique complet des séances et des examens d'un candidat ou d'un moniteur. */
    @Transactional(readOnly = true)
    @Override
    public HistoriqueDto historique(Integer id) {
        currentUser.requireRole(Role.admin);
        Utilisateur u = trouverUtilisateur(id);
        Moniteur moniteur = u.getRole() == Role.moniteur ? moniteurRepository.findById(id).orElse(null) : null;

        List<Reservation> seances = new ArrayList<>(u.getRole() == Role.moniteur
                ? reservationRepository.findByMoniteurIdOrderByDateReservation(id)
                : reservationRepository.findByEleveIdOrderByDateReservation(id));
        seances.sort(Comparator.comparing(Reservation::getDateReservation,
                Comparator.nullsLast(Comparator.reverseOrder())));
        Map<Integer, Annulation> annulations = new HashMap<>();
        seances.forEach(r -> annulationRepository.findByReservationId(r.getId())
                .ifPresent(a -> annulations.put(r.getId(), a)));

        List<InscriptionExamen> examens = new ArrayList<>(examensConcernes(u, moniteur,
                u.getRole() == Role.eleve ? inscriptionExamenRepository.findByEleveId(id)
                        : inscriptionExamenRepository.findAll()));
        examens.sort(Comparator.comparing((InscriptionExamen i) -> i.getExamen().getDateExamen(),
                Comparator.nullsLast(Comparator.reverseOrder())));

        String formation = moniteur != null && moniteur.getFormation() != null
                ? moniteur.getFormation().getNom()
                : eleveRepository.findById(id).map(e -> e.getFormation() == null ? null : e.getFormation().getNom()).orElse(null);
        return new HistoriqueDto(u.getId(), u.getNom(), u.getRole().name(), formation,
                mapper.resumeSeances(seances), mapper.resumeExamens(examens),
                seances.stream().map(r -> mapper.toSeanceHistorique(r, annulations.get(r.getId()))).toList(),
                examens.stream().map(i -> mapper.toExamenHistorique(i, moniteur)).toList());
    }

    /**
     * Examens rattachés au compte : ceux du candidat, ou pour un moniteur ceux des candidats
     * de sa formation (mêmes règles que « Encadré(e) par ») et ceux auxquels il a répondu.
     */
    private List<InscriptionExamen> examensConcernes(Utilisateur u, Moniteur moniteur, List<InscriptionExamen> inscriptions) {
        if (u.getRole() == Role.eleve) {
            return inscriptions.stream().filter(i -> u.getId().equals(i.getEleve().getId())).toList();
        }
        if (moniteur == null) return List.of();
        Integer formationId = moniteur.getFormation() == null ? null : moniteur.getFormation().getId();
        return inscriptions.stream()
                .filter(i -> moniteur.getId().equals(i.getReponduParId())
                        || (formationId != null && i.getEleve().getFormation() != null
                            && formationId.equals(i.getEleve().getFormation().getId())))
                .toList();
    }

    /**
     * Vérifie les données, crée l'utilisateur (mot de passe haché), puis son profil élève ou moniteur. Un
     * compte administrateur ne peut pas être créé ici.
     */
    @Transactional
    @Override
    public CompteDto creerCompte(CompteRequest request) {
        currentUser.requireRole(Role.admin);
        if (request == null) throw invalide("Données manquantes.");
        Role role = parseRole(request.role());
        if (role == Role.admin) throw invalide("Seuls des candidats ou des moniteurs peuvent être créés ici.");
        String email = normaliserEmail(request.email());
        if (utilisateurRepository.existsByEmail(email)) {
            throw new BusinessException("Cette adresse email existe déjà.", HttpStatus.CONFLICT);
        }
        verifierMotDePasse(request.password());

        CompteRequest verifie = new CompteRequest(role.name(), verifierNom(request.nom()), email,
                verifierTelephone(request.telephone()), request.adresse(), null, null, null, verifierPhoto(request.photo()));
        Utilisateur u = utilisateurRepository.saveAndFlush(
                mapper.nouveauCompte(verifie, passwordEncoder.encode(request.password())));

        Formation formation = trouverFormation(request.formationId(), role == Role.moniteur);
        if (role == Role.eleve) {
            eleveRepository.save(utilisateurMapper.nouvelEleve(u, formation, LocalDate.now(clock)));
        } else {
            moniteurRepository.save(utilisateurMapper.nouveauMoniteur(u, formation, parseVoiture(request.voiture())));
        }
        return compte(u.getId());
    }

    /**
     * Met à jour les champs fournis, puis la formation de l'élève, ou la formation et la voiture du moniteur.
     * Le nouvel email ne doit pas appartenir à un autre compte.
     */
    @Transactional
    @Override
    public CompteDto modifierCompte(Integer id, CompteRequest request) {
        currentUser.requireRole(Role.admin);
        if (request == null) throw invalide("Données manquantes.");
        Utilisateur u = trouverUtilisateur(id);
        String nom = request.nom() == null ? null : verifierNom(request.nom());
        String email = null;
        if (request.email() != null) {
            email = normaliserEmail(request.email());
            utilisateurRepository.findByEmail(email)
                    .filter(autre -> !autre.getId().equals(id))
                    .ifPresent(autre -> {
                        throw new BusinessException("Cette adresse email existe déjà.", HttpStatus.CONFLICT);
                    });
        }
        String telephone = request.telephone() == null ? null : verifierTelephone(request.telephone());
        mapper.modifierCompte(new CompteRequest(null, nom, email, telephone, request.adresse(),
                null, null, null, verifierPhoto(request.photo())), u);

        // Les comptes créés sans profil (ancienne création générique) reçoivent leur profil ici.
        if (u.getRole() == Role.eleve && request.formationId() != null) {
            Eleve eleve = eleveRepository.findById(id)
                    .orElseGet(() -> utilisateurMapper.nouvelEleve(u, null, LocalDate.now(clock)));
            eleve.setFormation(trouverFormation(request.formationId(), true));
            eleveRepository.save(eleve);
        }
        if (u.getRole() == Role.moniteur) {
            Moniteur moniteur = moniteurRepository.findById(id)
                    .orElseGet(() -> utilisateurMapper.nouveauMoniteur(u, null, null));
            Formation formation = request.formationId() == null ? null : trouverFormation(request.formationId(), true);
            Voiture voiture = request.voiture() == null || request.voiture().isBlank() ? null : parseVoiture(request.voiture());
            utilisateurMapper.modifier(formation, voiture, moniteur);
            moniteurRepository.save(moniteur);
        }
        utilisateurRepository.saveAndFlush(u);
        return compte(id);
    }

    /** Active ou désactive un compte. Un compte désactivé est déconnecté et ne peut plus se connecter. */
    @Transactional
    @Override
    public CompteDto changerStatut(Integer id, StatutRequest request) {
        Utilisateur admin = currentUser.requireRole(Role.admin);
        boolean actif = request != null && request.actif();
        if (admin.getId().equals(id) && !actif) {
            throw invalide("Vous ne pouvez pas désactiver votre propre compte.");
        }
        Utilisateur u = trouverUtilisateur(id);
        u.setActif(actif);
        if (!actif) u.revoquerJetons(); // déconnexion immédiate
        utilisateurRepository.saveAndFlush(u);
        return compte(id);
    }

    /** Enregistre le nouveau mot de passe haché et révoque les jetons : l'utilisateur doit se reconnecter. */
    @Transactional
    @Override
    public void reinitialiserMotDePasse(Integer id, MotDePasseRequest request) {
        currentUser.requireRole(Role.admin);
        String motDePasse = request == null ? null : request.password();
        verifierMotDePasse(motDePasse);
        Utilisateur u = trouverUtilisateur(id);
        u.setMotDePasse(passwordEncoder.encode(motDePasse));
        u.revoquerJetons();
        utilisateurRepository.saveAndFlush(u);
    }

    /**
     * Supprime un compte sans historique. Un compte lié à des réservations ou des paiements
     * est conservé pour la traçabilité financière : il faut le désactiver.
     */
    @Transactional
    @Override
    public void supprimerCompte(Integer id) {
        Utilisateur admin = currentUser.requireRole(Role.admin);
        if (admin.getId().equals(id)) throw invalide("Vous ne pouvez pas supprimer votre propre compte.");
        Utilisateur u = trouverUtilisateur(id);
        if (u.getRole() == Role.admin) throw invalide("Un compte administrateur ne peut pas être supprimé ici.");

        boolean historique = !reservationRepository.findByEleveId(id).isEmpty()
                || !reservationRepository.findByMoniteurIdOrderByDateReservation(id).isEmpty()
                || paiementRepository.findAll().stream()
                        .anyMatch(p -> p.getEleve() != null && id.equals(p.getEleve().getId()));
        if (historique) {
            throw new BusinessException("Ce compte possède un historique (réservations ou paiements) : "
                    + "désactivez-le plutôt que de le supprimer.", HttpStatus.CONFLICT);
        }
        eleveRepository.findById(id).ifPresent(eleveRepository::delete);
        moniteurRepository.findById(id).ifPresent(moniteurRepository::delete);
        utilisateurRepository.delete(u);
        try {
            utilisateurRepository.flush();
        } catch (DataIntegrityViolationException e) {
            // Données liées (documents, examens, réclamations...) : la transaction est annulée.
            throw new BusinessException("Ce compte est lié à d'autres données : désactivez-le plutôt "
                    + "que de le supprimer.", HttpStatus.CONFLICT);
        }
    }

    /**
     * Recharge un compte pour le renvoyer après une création ou une modification (sans les résumés de séances
     * et d'examens).
     */
    private CompteDto compte(Integer id) {
        Utilisateur u = trouverUtilisateur(id);
        List<Moniteur> moniteurs = moniteurRepository.findAll();
        long nbReservations = reservationRepository.findByEleveId(id).size()
                + reservationRepository.findByMoniteurIdOrderByDateReservation(id).size();
        return mapper.toCompte(u, eleveRepository.findById(id).orElse(null),
                moniteurRepository.findById(id).orElse(null), moniteurs, nbReservations, null, null);
    }

    // ------------------------------------------------------------------ Tableau de bord

    /**
     * Statistiques réservations / annulations sur une période (par défaut les 30 derniers jours).
     * Les réservations sont rattachées à leur date de création, les annulations à leur date d'annulation.
     */
    @Transactional(readOnly = true)
    @Override
    public TableauDeBordDto tableauDeBord(LocalDate du, LocalDate au) {
        currentUser.requireRole(Role.admin);
        LocalDate fin = au != null ? au : LocalDate.now(clock);
        LocalDate debut = du != null ? du : fin.minusDays(29);
        if (debut.isAfter(fin)) throw invalide("La date de début doit précéder la date de fin.");
        if (ChronoUnit.DAYS.between(debut, fin) > PERIODE_MAX_JOURS) {
            throw invalide("Période trop longue (" + PERIODE_MAX_JOURS + " jours maximum).");
        }
        LocalDateTime borneDebut = debut.atStartOfDay();
        LocalDateTime borneFin = fin.plusDays(1).atStartOfDay();
        LocalDateTime maintenant = LocalDateTime.now(clock);

        List<Reservation> toutes = reservationRepository.findAll();
        List<Reservation> reservations = toutes.stream()
                .filter(r -> dansPeriode(AdminMapper.dateCreation(r), borneDebut, borneFin))
                .sorted(Comparator.comparing(AdminMapper::dateCreation, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        List<Annulation> annulations = annulationRepository.findAllDetaillees().stream()
                .filter(a -> dansPeriode(a.getDateAnnulation(), borneDebut, borneFin))
                .toList();
        List<Paiement> paiements = paiementRepository.findAll().stream()
                .filter(p -> p.getTypePaiement() == TypePaiement.HEURES_CONDUITE)
                .filter(p -> p.getStatut() != StatutPaiement.en_attente)
                .filter(p -> dansPeriode(p.getDatePaiement(), borneDebut, borneFin))
                .toList();

        long nbAnnulations = annulations.stream().filter(a -> a.getType() == TypeAnnulation.ANNULATION).count();
        long nbAbsences = annulations.stream().filter(a -> a.getType() == TypeAnnulation.ABSENCE).count();
        long parCandidat = annulations.stream()
                .filter(a -> a.getType() == TypeAnnulation.ANNULATION && a.getAnnulePar() == AnnulePar.CANDIDAT).count();
        long parMoniteur = annulations.stream()
                .filter(a -> a.getType() == TypeAnnulation.ANNULATION && a.getAnnulePar() == AnnulePar.MONITEUR).count();
        BigDecimal encaisse = paiements.stream().map(Paiement::getMontant)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal rembourse = annulations.stream().map(Annulation::getMontantRemboursement)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal indemnites = annulations.stream().map(Annulation::getIndemniteMoniteur)
                .filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        long aVenir = toutes.stream()
                .filter(r -> r.getStatut() == StatutReservation.reservee)
                .filter(r -> r.getDateReservation() != null && r.getDateReservation().isAfter(maintenant))
                .count();

        Map<String, Long> parStatut = new LinkedHashMap<>();
        for (StatutReservation s : StatutReservation.values()) parStatut.put(s.name(), 0L);
        reservations.forEach(r -> parStatut.merge(r.getStatut() == null ? "reservee" : r.getStatut().name(), 1L, Long::sum));
        parStatut.values().removeIf(v -> v == 0L);

        // Série quotidienne : réservations créées vs annulations (absences comprises).
        Map<LocalDate, long[]> parJour = new LinkedHashMap<>();
        for (LocalDate d = debut; !d.isAfter(fin); d = d.plusDays(1)) parJour.put(d, new long[2]);
        reservations.forEach(r -> parJour.computeIfPresent(AdminMapper.dateCreation(r).toLocalDate(), (k, v) -> { v[0]++; return v; }));
        annulations.forEach(a -> parJour.computeIfPresent(a.getDateAnnulation().toLocalDate(), (k, v) -> { v[1]++; return v; }));
        List<JourDto> serie = new ArrayList<>();
        parJour.forEach((jour, v) -> serie.add(new JourDto(jour.toString(), v[0], v[1])));

        BigDecimal tauxAnnulation = reservations.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(nbAnnulations * 100L)
                        .divide(BigDecimal.valueOf(reservations.size()), 1, RoundingMode.HALF_UP);
        IndicateursDto kpis = new IndicateursDto(reservations.size(), aVenir,
                reservations.stream().filter(r -> r.getStatut() == StatutReservation.terminee).count(),
                nbAnnulations, nbAbsences, parCandidat, parMoniteur, tauxAnnulation,
                encaisse, rembourse, indemnites, encaisse.subtract(rembourse));

        List<Utilisateur> utilisateurs = utilisateurRepository.findAll();
        ComptesDto comptes = new ComptesDto(
                utilisateurs.stream().filter(u -> u.getRole() == Role.eleve).count(),
                utilisateurs.stream().filter(u -> u.getRole() == Role.moniteur).count(),
                utilisateurs.stream().filter(u -> !u.isActif()).count());

        return new TableauDeBordDto(debut.toString(), fin.toString(), kpis, comptes, parStatut, serie,
                reservations.stream().map(mapper::toReservationLigne).toList(),
                annulations.stream().map(mapper::toAnnulationLigne).toList());
    }

    /** Vrai si la date est dans la période : début inclus, fin exclue. */
    private static boolean dansPeriode(LocalDateTime date, LocalDateTime debut, LocalDateTime finExclue) {
        return date != null && !date.isBefore(debut) && date.isBefore(finExclue);
    }

    // ------------------------------------------------------------------ Validation

    /** Cherche l'utilisateur par son id, ou lève une erreur « introuvable ». */
    private Utilisateur trouverUtilisateur(Integer id) {
        return utilisateurRepository.findById(id).orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
    }

    /** Cherche la formation ; sans id, renvoie null ou lève une erreur si elle est obligatoire. */
    private Formation trouverFormation(Integer id, boolean obligatoire) {
        if (id == null) {
            if (obligatoire) throw invalide("Choisissez une formation.");
            return null;
        }
        return formationRepository.findById(id).orElseThrow(() -> invalide("Formation introuvable."));
    }

    /** Convertit le texte reçu en rôle, ou lève une erreur 400. */
    private static Role parseRole(String role) {
        try {
            return Role.valueOf(role == null ? "" : role.trim());
        } catch (IllegalArgumentException e) {
            throw invalide("Rôle invalide.");
        }
    }

    /** Convertit le libellé reçu en voiture, ou lève une erreur 400. */
    private static Voiture parseVoiture(String voiture) {
        if (voiture == null || voiture.isBlank()) throw invalide("Choisissez la voiture du moniteur.");
        try {
            return Voiture.fromLibelle(voiture);
        } catch (IllegalArgumentException e) {
            throw invalide("Voiture inconnue.");
        }
    }

    /** Nettoie les espaces du nom et vérifie sa longueur (1 à 100 caractères). */
    private static String verifierNom(String nom) {
        String valeur = nom == null ? "" : nom.trim().replaceAll("\\s+", " ");
        if (valeur.isEmpty() || valeur.length() > 100) throw invalide("Nom invalide.");
        return valeur;
    }

    /** Met l'email en minuscules sans espaces autour et vérifie son format. */
    private static String normaliserEmail(String email) {
        String valeur = email == null ? "" : email.trim().toLowerCase();
        if (valeur.length() > 100 || !EMAIL.matcher(valeur).matches()) throw invalide("Adresse email invalide.");
        return valeur;
    }

    /** Vérifie que le téléphone contient exactement 8 chiffres. */
    private static String verifierTelephone(String telephone) {
        String valeur = telephone == null ? "" : telephone.trim();
        if (!TELEPHONE.matcher(valeur).matches()) throw invalide("Le téléphone doit contenir exactement 8 chiffres.");
        return valeur;
    }

    /** Vérifie que le mot de passe a au moins 8 caractères. */
    private static void verifierMotDePasse(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < 8) {
            throw invalide("Le mot de passe doit contenir au moins 8 caractères.");
        }
    }

    /** Renvoie null si la photo est absente et refuse une photo trop volumineuse. */
    private static String verifierPhoto(String photo) {
        if (photo == null || photo.isBlank()) return null;
        if (photo.length() > 2_000_000) throw invalide("La photo est trop volumineuse.");
        return photo;
    }

    /** Erreur 400 (requête invalide) avec ce message. */
    private static BusinessException invalide(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST);
    }
}
