package tn.fst.autoecole1.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Fait expirer les demandes d'examen restées sans réponse après leur date limite. */
@Component
public class ExpirationDemandesExamenTask {

    private static final Logger LOG = LoggerFactory.getLogger(ExpirationDemandesExamenTask.class);

    private final InscriptionExamenService inscriptionService;

    public ExpirationDemandesExamenTask(InscriptionExamenService inscriptionService) {
        this.inscriptionService = inscriptionService;
    }

    /** Le délai initial laisse SchemaMigrationRunner se terminer avant le premier passage. */
    @Scheduled(initialDelayString = "${autoecole.examen.expiration-intervalle-ms:60000}",
            fixedDelayString = "${autoecole.examen.expiration-intervalle-ms:60000}")
    public void expirerDemandes() {
        for (Integer id : inscriptionService.idsDemandesDepassees()) {
            try {
                // Une transaction par demande : un échec n'empêche pas de traiter les suivantes.
                inscriptionService.expirer(id);
            } catch (RuntimeException exception) {
                LOG.warn("Expiration de la demande d'examen {} impossible, nouvel essai au prochain passage.",
                        id, exception);
            }
        }
    }
}
