package tn.fst.autoecole1.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.Annulation;
import tn.fst.autoecole1.Entity.Eleve;
import tn.fst.autoecole1.Entity.Enum.AnnulePar;
import tn.fst.autoecole1.Entity.Enum.Role;
import tn.fst.autoecole1.Entity.Enum.StatutInscriptionExamen;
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
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.exception.NotFoundException;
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
public class AdminService {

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
    private final AuthSessionService authSessionService;
    private final Clock clock;

    public AdminService(UtilisateurRepository utilisateurRepository,
                        EleveRepository eleveRepository,
                        MoniteurRepository moniteurRepository,
                        FormationRepository formationRepository,
                        ReservationRepository reservationRepository,
                        AnnulationRepository annulationRepository,
                        PaiementRepository paiementRepository,
                        InscriptionExamenRepository inscriptionExamenRepository,
                        PasswordEncoder passwordEncoder,
                        AuthSessionService authSessionService,
                        Clock clock) {
        this.utilisateurRepository = utilisateurRepository;
        this.eleveRepository = eleveRepository;
        this.moniteurRepository = moniteurRepository;
        this.formationRepository = formationRepository;
        this.reservationRepository = reservationRepository;
        this.annulationRepository = annulationRepository;
        this.paiementRepository = paiementRepository;
        this.inscriptionExamenRepository = inscriptionExamenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authSessionService = authSessionService;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ Comptes

    public static class CompteRequest {
        public String role;
        public String nom;
        public String email;
        public String telephone;
        public String adresse;
        public String password;
        public Integer formationId;
        public String voiture;
        public String photo;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listerComptes() {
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

        return utilisateurRepository.findAll().stream()
                .sorted(Comparator.comparing(Utilisateur::getId).reversed())
                .map(u -> {
                    Eleve eleve = eleves.get(u.getId());
                    Moniteur moniteur = moniteurs.get(u.getId());
                    Map<String, Object> compte = toCompte(u, eleve, moniteur, moniteurs.values(),
                            reservationsParUtilisateur.getOrDefault(u.getId(), 0L));
                    compte.put("resume_seances", resumeSeances(seancesParUtilisateur.getOrDefault(u.getId(), List.of())));
                    compte.put("resume_examens", resumeExamens(examensConcernes(u, moniteur, inscriptions)));
                    return compte;
                })
                .toList();
    }

    // ------------------------------------------------------------------ Historiques

    /** Historique complet des séances et des examens d'un candidat ou d'un moniteur. */
    @Transactional(readOnly = true)
    public Map<String, Object> historique(Integer id) {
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

        Map<String, Object> reponse = new LinkedHashMap<>();
        reponse.put("id", u.getId());
        reponse.put("nom", u.getNom());
        reponse.put("role", u.getRole().name());
        reponse.put("formation_nom", moniteur != null && moniteur.getFormation() != null
                ? moniteur.getFormation().getNom()
                : eleveRepository.findById(id).map(e -> e.getFormation() == null ? null : e.getFormation().getNom()).orElse(null));
        reponse.put("resume_seances", resumeSeances(seances));
        reponse.put("resume_examens", resumeExamens(examens));
        reponse.put("seances", seances.stream().map(r -> {
            Map<String, Object> m = toReservationLigne(r);
            Annulation a = annulations.get(r.getId());
            if (a != null) {
                m.put("annulation_par", a.getType() == TypeAnnulation.ABSENCE ? "ABSENCE" : a.getAnnulePar().name());
                m.put("annulation_motif", a.getMotif());
                m.put("montant_rembourse", a.getMontantRemboursement());
            }
            m.put("date_validation", r.getDateValidation());
            m.put("adresse_depart", r.getAdresseDepart());
            return m;
        }).toList());
        reponse.put("examens", examens.stream().map(i -> {
            Map<String, Object> m = new HashMap<>();
            m.put("id", i.getId());
            m.put("type", i.getExamen().getTypeExamen().name());
            m.put("date_examen", i.getExamen().getDateExamen());
            m.put("lieu", i.getExamen().getLieu());
            m.put("statut_examen", i.getExamen().getStatut().name());
            m.put("statut", i.getStatut().name());
            m.put("note", i.getNote());
            m.put("remarque", i.getRemarque());
            m.put("motif_refus", i.getMotifRefus());
            m.put("candidat", i.getEleve().getUtilisateur().getNom());
            m.put("repondu_par_ce_moniteur", moniteur != null && moniteur.getId().equals(i.getReponduParId()));
            return m;
        }).toList());
        return reponse;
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

    private static Map<String, Object> resumeSeances(List<Reservation> seances) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", seances.size());
        m.put("terminees", seances.stream().filter(r -> r.getStatut() == StatutReservation.terminee).count());
        m.put("a_venir", seances.stream().filter(r -> r.getStatut() == StatutReservation.reservee).count());
        m.put("annulees", seances.stream().filter(r -> r.getStatut() != null && r.getStatut().libereCreneau()).count());
        m.put("absences", seances.stream().filter(r -> r.getStatut() == StatutReservation.ABSENT).count());
        return m;
    }

    private static Map<String, Object> resumeExamens(List<InscriptionExamen> examens) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", examens.size());
        m.put("reussis", examens.stream().filter(i -> i.getStatut() == StatutInscriptionExamen.reussie).count());
        m.put("echoues", examens.stream().filter(i -> i.getStatut() == StatutInscriptionExamen.echouee).count());
        m.put("en_cours", examens.stream().filter(i -> i.getStatut() == StatutInscriptionExamen.inscrite
                || i.getStatut() == StatutInscriptionExamen.en_attente).count());
        return m;
    }

    @Transactional
    public Map<String, Object> creerCompte(CompteRequest request) {
        if (request == null) throw invalide("Données manquantes.");
        Role role = parseRole(request.role);
        if (role == Role.admin) throw invalide("Seuls des candidats ou des moniteurs peuvent être créés ici.");
        String email = normaliserEmail(request.email);
        if (utilisateurRepository.existsByEmail(email)) {
            throw new BusinessException("Cette adresse email existe déjà.", HttpStatus.CONFLICT);
        }
        verifierMotDePasse(request.password);

        Utilisateur u = new Utilisateur();
        u.setRole(role);
        u.setEmail(email);
        u.setNom(verifierNom(request.nom));
        u.setTelephone(verifierTelephone(request.telephone));
        u.setAdresse(request.adresse == null ? "" : request.adresse.trim());
        u.setMotDePasse(passwordEncoder.encode(request.password));
        u.setPhotoProfil(verifierPhoto(request.photo));
        u.setActif(true);
        u = utilisateurRepository.saveAndFlush(u);

        Formation formation = trouverFormation(request.formationId, role == Role.moniteur);
        if (role == Role.eleve) {
            Eleve eleve = new Eleve();
            eleve.setUtilisateur(u);
            eleve.setFormation(formation);
            eleve.setDateInscription(LocalDate.now(clock));
            eleveRepository.save(eleve);
        } else {
            Moniteur moniteur = new Moniteur();
            moniteur.setUtilisateur(u);
            moniteur.setFormation(formation);
            moniteur.setVoiture(parseVoiture(request.voiture));
            moniteurRepository.save(moniteur);
        }
        return compte(u.getId());
    }

    @Transactional
    public Map<String, Object> modifierCompte(Integer id, CompteRequest request) {
        if (request == null) throw invalide("Données manquantes.");
        Utilisateur u = trouverUtilisateur(id);
        if (request.nom != null) u.setNom(verifierNom(request.nom));
        if (request.email != null) {
            String email = normaliserEmail(request.email);
            utilisateurRepository.findByEmail(email)
                    .filter(autre -> !autre.getId().equals(id))
                    .ifPresent(autre -> {
                        throw new BusinessException("Cette adresse email existe déjà.", HttpStatus.CONFLICT);
                    });
            u.setEmail(email);
        }
        if (request.telephone != null) u.setTelephone(verifierTelephone(request.telephone));
        if (request.adresse != null) u.setAdresse(request.adresse.trim());
        if (request.photo != null && !request.photo.isBlank()) u.setPhotoProfil(verifierPhoto(request.photo));

        // Les comptes créés sans profil (ancienne création générique) reçoivent leur profil ici.
        if (u.getRole() == Role.eleve && request.formationId != null) {
            final Utilisateur utilisateur = u;
            Eleve eleve = eleveRepository.findById(id).orElseGet(() -> {
                Eleve nouveau = new Eleve();
                nouveau.setUtilisateur(utilisateur);
                nouveau.setDateInscription(LocalDate.now(clock));
                return nouveau;
            });
            eleve.setFormation(trouverFormation(request.formationId, true));
            eleveRepository.save(eleve);
        }
        if (u.getRole() == Role.moniteur) {
            final Utilisateur utilisateur = u;
            Moniteur moniteur = moniteurRepository.findById(id).orElseGet(() -> {
                Moniteur nouveau = new Moniteur();
                nouveau.setUtilisateur(utilisateur);
                return nouveau;
            });
            if (request.formationId != null) moniteur.setFormation(trouverFormation(request.formationId, true));
            if (request.voiture != null && !request.voiture.isBlank()) moniteur.setVoiture(parseVoiture(request.voiture));
            moniteurRepository.save(moniteur);
        }
        utilisateurRepository.saveAndFlush(u);
        return compte(id);
    }

    /** Active ou désactive un compte. Un compte désactivé est déconnecté et ne peut plus se connecter. */
    @Transactional
    public Map<String, Object> changerStatut(Integer id, boolean actif, Utilisateur admin) {
        if (admin.getId().equals(id) && !actif) {
            throw invalide("Vous ne pouvez pas désactiver votre propre compte.");
        }
        Utilisateur u = trouverUtilisateur(id);
        u.setActif(actif);
        utilisateurRepository.saveAndFlush(u);
        if (!actif) authSessionService.invalidateUserSessions(id);
        return compte(id);
    }

    @Transactional
    public void reinitialiserMotDePasse(Integer id, String motDePasse) {
        verifierMotDePasse(motDePasse);
        Utilisateur u = trouverUtilisateur(id);
        u.setMotDePasse(passwordEncoder.encode(motDePasse));
        utilisateurRepository.saveAndFlush(u);
        authSessionService.invalidateUserSessions(id);
    }

    /**
     * Supprime un compte sans historique. Un compte lié à des réservations ou des paiements
     * est conservé pour la traçabilité financière : il faut le désactiver.
     */
    @Transactional
    public void supprimerCompte(Integer id, Utilisateur admin) {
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
        utilisateurRepository.flush();
        authSessionService.invalidateUserSessions(id);
    }

    private Map<String, Object> compte(Integer id) {
        Utilisateur u = trouverUtilisateur(id);
        List<Moniteur> moniteurs = moniteurRepository.findAll();
        long nbReservations = reservationRepository.findByEleveId(id).size()
                + reservationRepository.findByMoniteurIdOrderByDateReservation(id).size();
        return toCompte(u, eleveRepository.findById(id).orElse(null),
                moniteurRepository.findById(id).orElse(null), moniteurs, nbReservations);
    }

    private Map<String, Object> toCompte(Utilisateur u, Eleve eleve, Moniteur moniteur,
                                         java.util.Collection<Moniteur> tousMoniteurs, long nbReservations) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", u.getId());
        m.put("nom", u.getNom());
        m.put("email", u.getEmail());
        m.put("telephone", u.getTelephone());
        m.put("adresse", u.getAdresse());
        m.put("photo", u.getPhotoProfil());
        m.put("role", u.getRole().name());
        m.put("actif", u.isActif());
        m.put("date_creation", u.getDateCreation());
        m.put("nb_reservations", nbReservations);
        if (eleve != null) {
            m.put("heures_effectuees", eleve.getHeuresEffectuees());
            Formation f = eleve.getFormation();
            if (f != null) {
                m.put("id_formation", f.getId());
                m.put("formation_nom", f.getNom());
                m.put("heures_totales", f.getHeuresTotales());
                String encadrants = tousMoniteurs.stream()
                        .filter(mo -> mo.getFormation() != null && f.getId().equals(mo.getFormation().getId()))
                        .map(mo -> mo.getUtilisateur().getNom())
                        .collect(Collectors.joining(", "));
                m.put("encadre_par", encadrants.isBlank() ? null : encadrants);
            }
        }
        if (moniteur != null) {
            if (moniteur.getFormation() != null) {
                m.put("id_formation", moniteur.getFormation().getId());
                m.put("formation_nom", moniteur.getFormation().getNom());
            }
            if (moniteur.getVoiture() != null) m.put("voiture", moniteur.getVoiture().getLibelle());
        }
        return m;
    }

    // ------------------------------------------------------------------ Tableau de bord

    /**
     * Statistiques réservations / annulations sur une période (par défaut les 30 derniers jours).
     * Les réservations sont rattachées à leur date de création, les annulations à leur date d'annulation.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> tableauDeBord(LocalDate du, LocalDate au) {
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
                .filter(r -> dansPeriode(dateCreation(r), borneDebut, borneFin))
                .sorted(Comparator.comparing(this::dateCreation, Comparator.nullsLast(Comparator.reverseOrder())))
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
        BigDecimal encaisse = paiements.stream().map(Paiement::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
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
        reservations.forEach(r -> parJour.computeIfPresent(dateCreation(r).toLocalDate(), (k, v) -> { v[0]++; return v; }));
        annulations.forEach(a -> parJour.computeIfPresent(a.getDateAnnulation().toLocalDate(), (k, v) -> { v[1]++; return v; }));
        List<Map<String, Object>> serie = new ArrayList<>();
        parJour.forEach((jour, v) -> serie.add(Map.<String, Object>of("date", jour.toString(), "reservations", v[0], "annulations", v[1])));

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("reservations", reservations.size());
        kpis.put("a_venir", aVenir);
        kpis.put("terminees", reservations.stream().filter(r -> r.getStatut() == StatutReservation.terminee).count());
        kpis.put("annulations", nbAnnulations);
        kpis.put("absences", nbAbsences);
        kpis.put("annulations_candidat", parCandidat);
        kpis.put("annulations_moniteur", parMoniteur);
        kpis.put("taux_annulation", reservations.isEmpty() ? 0
                : BigDecimal.valueOf(nbAnnulations * 100L)
                        .divide(BigDecimal.valueOf(reservations.size()), 1, RoundingMode.HALF_UP));
        kpis.put("montant_encaisse", encaisse);
        kpis.put("montant_rembourse", rembourse);
        kpis.put("indemnites_moniteurs", indemnites);
        kpis.put("revenu_net", encaisse.subtract(rembourse));

        List<Utilisateur> utilisateurs = utilisateurRepository.findAll();
        Map<String, Object> comptes = new LinkedHashMap<>();
        comptes.put("candidats", utilisateurs.stream().filter(u -> u.getRole() == Role.eleve).count());
        comptes.put("moniteurs", utilisateurs.stream().filter(u -> u.getRole() == Role.moniteur).count());
        comptes.put("inactifs", utilisateurs.stream().filter(u -> !u.isActif()).count());

        Map<String, Object> reponse = new LinkedHashMap<>();
        reponse.put("du", debut.toString());
        reponse.put("au", fin.toString());
        reponse.put("kpis", kpis);
        reponse.put("comptes", comptes);
        reponse.put("par_statut", parStatut);
        reponse.put("serie", serie);
        reponse.put("reservations", reservations.stream().map(this::toReservationLigne).toList());
        reponse.put("annulations", annulations.stream().map(this::toAnnulationLigne).toList());
        return reponse;
    }

    private Map<String, Object> toReservationLigne(Reservation r) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", r.getId());
        m.put("date_creation", dateCreation(r));
        m.put("date_seance", r.getDateReservation());
        m.put("duree_minutes", r.getDureeMinutes());
        m.put("statut", r.getStatut() == null ? null : r.getStatut().name());
        m.put("prix", r.getPrixSeance());
        m.put("eleve", r.getEleve() == null ? null : r.getEleve().getUtilisateur().getNom());
        m.put("moniteur", r.getMoniteur() == null ? null : r.getMoniteur().getUtilisateur().getNom());
        return m;
    }

    private Map<String, Object> toAnnulationLigne(Annulation a) {
        Reservation r = a.getReservation();
        Map<String, Object> m = new HashMap<>();
        m.put("id", a.getId());
        m.put("reservation_id", r.getId());
        m.put("date_annulation", a.getDateAnnulation());
        m.put("date_seance", r.getDateReservation());
        m.put("type", a.getType().name());
        m.put("annule_par", a.getAnnulePar().name());
        m.put("motif", a.getMotif());
        m.put("delai_minutes", a.getDelaiMinutes());
        m.put("montant_seance", a.getMontantSeance());
        m.put("pourcentage_remboursement", a.getPourcentageRemboursement());
        m.put("montant_remboursement", a.getMontantRemboursement());
        m.put("indemnite_moniteur", a.getIndemniteMoniteur());
        m.put("eleve", r.getEleve().getUtilisateur().getNom());
        m.put("moniteur", r.getMoniteur().getUtilisateur().getNom());
        return m;
    }

    private LocalDateTime dateCreation(Reservation r) {
        // Anciennes lignes sans date de création : on se rabat sur la date de la séance.
        return r.getDateCreation() != null ? r.getDateCreation() : r.getDateReservation();
    }

    private static boolean dansPeriode(LocalDateTime date, LocalDateTime debut, LocalDateTime finExclue) {
        return date != null && !date.isBefore(debut) && date.isBefore(finExclue);
    }

    // ------------------------------------------------------------------ Validation

    private Utilisateur trouverUtilisateur(Integer id) {
        return utilisateurRepository.findById(id).orElseThrow(() -> new NotFoundException("Utilisateur introuvable."));
    }

    private Formation trouverFormation(Integer id, boolean obligatoire) {
        if (id == null) {
            if (obligatoire) throw invalide("Choisissez une formation.");
            return null;
        }
        return formationRepository.findById(id).orElseThrow(() -> invalide("Formation introuvable."));
    }

    private static Role parseRole(String role) {
        try {
            return Role.valueOf(role == null ? "" : role.trim());
        } catch (IllegalArgumentException e) {
            throw invalide("Rôle invalide.");
        }
    }

    private static Voiture parseVoiture(String voiture) {
        if (voiture == null || voiture.isBlank()) throw invalide("Choisissez la voiture du moniteur.");
        try {
            return Voiture.fromLibelle(voiture);
        } catch (IllegalArgumentException e) {
            throw invalide("Voiture inconnue.");
        }
    }

    private static String verifierNom(String nom) {
        String valeur = nom == null ? "" : nom.trim().replaceAll("\\s+", " ");
        if (valeur.isEmpty() || valeur.length() > 100) throw invalide("Nom invalide.");
        return valeur;
    }

    private static String normaliserEmail(String email) {
        String valeur = email == null ? "" : email.trim().toLowerCase();
        if (valeur.length() > 100 || !EMAIL.matcher(valeur).matches()) throw invalide("Adresse email invalide.");
        return valeur;
    }

    private static String verifierTelephone(String telephone) {
        String valeur = telephone == null ? "" : telephone.trim();
        if (!TELEPHONE.matcher(valeur).matches()) throw invalide("Le téléphone doit contenir exactement 8 chiffres.");
        return valeur;
    }

    private static void verifierMotDePasse(String motDePasse) {
        if (motDePasse == null || motDePasse.length() < 8) {
            throw invalide("Le mot de passe doit contenir au moins 8 caractères.");
        }
    }

    private static String verifierPhoto(String photo) {
        if (photo == null || photo.isBlank()) return null;
        if (photo.length() > 2_000_000) throw invalide("La photo est trop volumineuse.");
        return photo;
    }

    private static BusinessException invalide(String message) {
        return new BusinessException(message, HttpStatus.BAD_REQUEST);
    }
}
