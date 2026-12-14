package tn.fst.autoecole1.service.paiement;

import org.springframework.stereotype.Component;
import tn.fst.autoecole1.Entity.Enum.MethodePaiement;
import tn.fst.autoecole1.config.PaiementProperties;

import java.util.UUID;

/**
 * Passerelle de TEST : aucune transaction bancaire réelle n'est effectuée.
 * Les références générées commencent par "SIM-" et les opérations sont marquées simulées.
 */
@Component
public class PasserelleSimulee implements PasserellePaiement {

    public static final String CODE = "simulation";

    private final PaiementProperties properties;

    public PasserelleSimulee(PaiementProperties properties) {
        this.properties = properties;
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public boolean estSimulee() {
        return true;
    }

    @Override
    public boolean supporteRemboursement(MethodePaiement methode) {
        return methode == MethodePaiement.carte || methode == MethodePaiement.virement;
    }

    @Override
    public ResultatPasserelle encaisser(DemandeEncaissement demande) {
        return ResultatPasserelle.confirme(
                "SIM-PAY-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(),
                "Paiement simulé (environnement de test).");
    }

    @Override
    public ResultatPasserelle rembourser(DemandeRemboursement demande) {
        if (properties.isSimulationEchecRemboursement()) {
            return ResultatPasserelle.echec("Échec simulé du remboursement (configuration de test).");
        }
        return ResultatPasserelle.confirme(
                "SIM-RMB-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase(),
                "Remboursement simulé (environnement de test) : aucun mouvement bancaire réel.");
    }
}
