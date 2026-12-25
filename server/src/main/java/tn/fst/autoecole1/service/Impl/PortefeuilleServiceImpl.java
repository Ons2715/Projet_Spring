package tn.fst.autoecole1.service.Impl;

import tn.fst.autoecole1.service.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tn.fst.autoecole1.Entity.*;
import tn.fst.autoecole1.Entity.Enum.TypeAnnulation;
import tn.fst.autoecole1.Entity.Enum.TypeTransaction;
import tn.fst.autoecole1.dto.finance.FinanceDtos.*;
import tn.fst.autoecole1.exception.BusinessException;
import tn.fst.autoecole1.mapper.FinanceMapper;
import tn.fst.autoecole1.repository.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Portefeuilles virtuels des moniteurs : soldes internes des indemnités dues.
 * Toutes les modifications de solde passent par ce service, sous verrou pessimiste.
 */
@Service
public class PortefeuilleServiceImpl implements PortefeuilleService {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final PortefeuilleMoniteurRepository portefeuilleRepository;
    private final TransactionPortefeuilleRepository transactionRepository;
    private final VersementMoniteurRepository versementRepository;
    private final MoniteurRepository moniteurRepository;
    private final AnnulationRepository annulationRepository;
    private final RemboursementRepository remboursementRepository;
    private final NotificationService notificationService;
    private final Clock clock;
    private final FinanceMapper mapper;

    public PortefeuilleServiceImpl(PortefeuilleMoniteurRepository portefeuilleRepository,
                               TransactionPortefeuilleRepository transactionRepository,
                               VersementMoniteurRepository versementRepository,
                               MoniteurRepository moniteurRepository,
                               AnnulationRepository annulationRepository,
                               RemboursementRepository remboursementRepository,
                               NotificationService notificationService,
                               Clock clock,
                               FinanceMapper mapper) {
        this.portefeuilleRepository = portefeuilleRepository;
        this.transactionRepository = transactionRepository;
        this.versementRepository = versementRepository;
        this.moniteurRepository = moniteurRepository;
        this.annulationRepository = annulationRepository;
        this.remboursementRepository = remboursementRepository;
        this.notificationService = notificationService;
        this.clock = clock;
        this.mapper = mapper;
    }

    /**
     * Crédite l'indemnité d'une annulation au moniteur de la réservation annulée.
     * Le moniteur est toujours lu depuis la réservation (jamais depuis la requête),
     * et un seul crédit est possible par annulation (contrôle + contrainte d'unicité).
     */
    @Transactional(propagation = Propagation.MANDATORY)
    @Override
    public void crediterIndemnite(Annulation annulation) {
        BigDecimal montant = annulation.getIndemniteMoniteur();
        if (montant == null || montant.signum() <= 0) {
            return;
        }
        if (annulation.getId() != null && transactionRepository.existsByAnnulationId(annulation.getId())) {
            throw new BusinessException("Indemnité déjà créditée pour cette annulation.", HttpStatus.CONFLICT);
        }
        Reservation reservation = annulation.getReservation();
        Moniteur moniteur = reservation.getMoniteur();
        PortefeuilleMoniteur portefeuille = verrouiller(moniteur);

        portefeuille.setSoldeDisponible(portefeuille.getSoldeDisponible().add(montant));
        portefeuille.setMontantTotalCredite(portefeuille.getMontantTotalCredite().add(montant));

        TransactionPortefeuille transaction = new TransactionPortefeuille();
        transaction.setPortefeuille(portefeuille);
        transaction.setType(TypeTransaction.CREDIT);
        transaction.setMontant(montant);
        transaction.setAnnulation(annulation);
        transaction.setDateTransaction(LocalDateTime.now(clock));
        transaction.setSoldeApres(portefeuille.getSoldeDisponible());
        transaction.setDescription((annulation.getType() == TypeAnnulation.ABSENCE
                ? "Indemnité absence candidat"
                : "Indemnité annulation tardive (" + annulation.getPourcentageRemboursement() + " % remboursé)")
                + " - séance #" + reservation.getId() + " du "
                + reservation.getDateReservation().format(FORMAT_DATE));
        transactionRepository.save(transaction);
    }

    /** Enregistre un versement réel à un moniteur (administrateur uniquement, contrôlé par le contrôleur). */
    @Transactional
    @Override
    public VersementDto enregistrerVersement(Utilisateur admin, Integer moniteurId, VersementRequest request) {
        if (request == null || request.montant() == null) {
            throw new BusinessException("Le montant du versement est obligatoire.", HttpStatus.BAD_REQUEST);
        }
        BigDecimal montant = request.montant();
        if (montant.signum() <= 0) {
            throw new BusinessException("Le montant du versement doit être positif.", HttpStatus.BAD_REQUEST);
        }
        if (montant.stripTrailingZeros().scale() > 2) {
            throw new BusinessException("Le montant ne peut pas avoir plus de 2 décimales.", HttpStatus.BAD_REQUEST);
        }
        montant = montant.setScale(2, RoundingMode.UNNECESSARY);

        Moniteur moniteur = moniteurRepository.findById(moniteurId)
                .orElseThrow(() -> new BusinessException("Moniteur introuvable.", HttpStatus.NOT_FOUND));
        PortefeuilleMoniteur portefeuille = verrouiller(moniteur);
        if (montant.compareTo(portefeuille.getSoldeDisponible()) > 0) {
            throw new BusinessException("Le versement (" + montant + " DT) dépasse le solde dû au moniteur ("
                    + portefeuille.getSoldeDisponible() + " DT).", HttpStatus.BAD_REQUEST);
        }

        String reference = request.reference() == null || request.reference().isBlank()
                ? "VRS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase()
                : request.reference().trim();
        if (reference.length() > 100) {
            throw new BusinessException("Référence trop longue (100 caractères maximum).", HttpStatus.BAD_REQUEST);
        }
        if (versementRepository.existsByReference(reference)) {
            throw new BusinessException("Un versement avec cette référence existe déjà.", HttpStatus.CONFLICT);
        }

        LocalDateTime maintenant = LocalDateTime.now(clock);
        VersementMoniteur versement = mapper.nouveauVersement(request, moniteur, montant, reference, maintenant, admin);
        try {
            versement = versementRepository.saveAndFlush(versement);
        } catch (DataIntegrityViolationException exception) {
            throw new BusinessException("Un versement avec cette référence existe déjà.", HttpStatus.CONFLICT);
        }

        portefeuille.setSoldeDisponible(portefeuille.getSoldeDisponible().subtract(montant));
        portefeuille.setMontantTotalVerse(portefeuille.getMontantTotalVerse().add(montant));

        TransactionPortefeuille transaction = new TransactionPortefeuille();
        transaction.setPortefeuille(portefeuille);
        transaction.setType(TypeTransaction.DEBIT);
        transaction.setMontant(montant);
        transaction.setVersement(versement);
        transaction.setDateTransaction(maintenant);
        transaction.setSoldeApres(portefeuille.getSoldeDisponible());
        transaction.setDescription("Versement " + reference
                + (versement.getDescription() == null || versement.getDescription().isBlank()
                ? "" : " - " + versement.getDescription()));
        transactionRepository.save(transaction);

        notificationService.notifier(moniteur.getUtilisateur(), "Versement reçu",
                "Un versement de " + montant + " DT (réf. " + reference + ") a été enregistré par l'auto-école.", null);
        return mapper.toDto(versement);
    }

    /**
     * Rassemble le solde, les transactions, les indemnités et les versements d'un moniteur ; le solde est à 0
     * s'il n'a pas encore de portefeuille.
     */
    @Transactional(readOnly = true)
    @Override
    public PortefeuilleDetail detail(Integer moniteurId) {
        Moniteur moniteur = moniteurRepository.findById(moniteurId)
                .orElseThrow(() -> new BusinessException("Moniteur introuvable.", HttpStatus.NOT_FOUND));
        Optional<PortefeuilleMoniteur> portefeuille = portefeuilleRepository.findByMoniteurId(moniteurId);

        PortefeuilleDto dto = portefeuille.map(mapper::toDto).orElseGet(() -> vide(moniteur));
        List<TransactionDto> transactions = portefeuille
                .map(p -> transactionRepository.findByPortefeuilleIdOrderByDateTransactionDescIdDesc(p.getId())
                        .stream().map(mapper::toDto).toList())
                .orElse(List.of());
        List<AnnulationDto> indemnites = annulationRepository.findByMoniteurId(moniteurId).stream()
                .filter(a -> a.getIndemniteMoniteur() != null && a.getIndemniteMoniteur().signum() > 0)
                .map(a -> mapper.toDto(a, remboursementRepository.findByAnnulationId(a.getId()).orElse(null)))
                .toList();
        List<VersementDto> versements = versementRepository.findByMoniteurIdOrderByDateVersementDesc(moniteurId)
                .stream().map(mapper::toDto).toList();
        return new PortefeuilleDetail(dto, transactions, indemnites, versements);
    }

    /** Tous les moniteurs, y compris ceux qui n'ont encore aucun mouvement (solde 0). */
    @Transactional(readOnly = true)
    @Override
    public List<PortefeuilleDto> tous() {
        Map<Integer, PortefeuilleDto> parMoniteur = new LinkedHashMap<>();
        for (PortefeuilleMoniteur p : portefeuilleRepository.findAllAvecMoniteur()) {
            parMoniteur.put(p.getMoniteur().getId(), mapper.toDto(p));
        }
        for (Moniteur m : moniteurRepository.findAll()) {
            parMoniteur.computeIfAbsent(m.getId(), id -> vide(m));
        }
        return parMoniteur.values().stream()
                .sorted(Comparator.comparing(PortefeuilleDto::soldeDisponible).reversed()
                        .thenComparing(p -> Objects.toString(p.moniteurNom(), "")))
                .toList();
    }

    /** Tous les versements convertis en DTO. */
    @Transactional(readOnly = true)
    @Override
    public List<VersementDto> tousLesVersements() {
        return versementRepository.findAllDetailles().stream().map(mapper::toDto).toList();
    }

    /** Charge le portefeuille du moniteur en le verrouillant ; le crée d'abord s'il n'existe pas. */
    private PortefeuilleMoniteur verrouiller(Moniteur moniteur) {
        return portefeuilleRepository.findByMoniteurIdForUpdate(moniteur.getId())
                .orElseGet(() -> {
                    PortefeuilleMoniteur nouveau = new PortefeuilleMoniteur();
                    nouveau.setMoniteur(moniteur);
                    nouveau.setDateCreation(LocalDateTime.now(clock));
                    portefeuilleRepository.saveAndFlush(nouveau);
                    return portefeuilleRepository.findByMoniteurIdForUpdate(moniteur.getId()).orElseThrow();
                });
    }

    /** Portefeuille à 0 pour un moniteur sans mouvement (affichage seulement, rien n'est enregistré). */
    private PortefeuilleDto vide(Moniteur m) {
        Utilisateur u = m.getUtilisateur();
        BigDecimal zero = BigDecimal.ZERO.setScale(2);
        return new PortefeuilleDto(m.getId(), u == null ? null : u.getNom(), u == null ? null : u.getEmail(),
                zero, zero, zero);
    }
}
