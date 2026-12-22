package tn.fst.autoecole1.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Ajustements de schéma que "ddl-auto=update" ne sait pas faire (modification de colonnes existantes).
 * Chaque étape est idempotente : elle vérifie information_schema avant d'agir.
 *  - reservations.statut : ENUM MySQL -> VARCHAR(30) (nouveaux statuts d'annulation / absence)
 *  - paiements.tranche_id : NOT NULL -> NULL (paiement d'une séance sans tranche de formation)
 *  - inscriptions_examens.statut : ENUM MySQL -> VARCHAR(30) (demandes en_attente / refusee / expiree)
 *  - inscriptions_examens : colonnes des demandes d'examen, si ddl-auto ne les a pas créées
 *  - examens.frais_inscription : colonne obsolète (NOT NULL sans défaut) supprimée
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class SchemaMigrationRunner implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(SchemaMigrationRunner.class);

    private final JdbcTemplate jdbcTemplate;

    public SchemaMigrationRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!isMySql()) {
            return;
        }
        Map<String, Object> statut = column("reservations", "statut");
        if (statut != null && "enum".equalsIgnoreCase(String.valueOf(statut.get("DATA_TYPE")))) {
            jdbcTemplate.execute(
                    "ALTER TABLE reservations MODIFY COLUMN statut VARCHAR(30) NOT NULL DEFAULT 'reservee'");
            LOG.info("Migration : reservations.statut converti en VARCHAR(30).");
        }

        Map<String, Object> tranche = column("paiements", "tranche_id");
        if (tranche != null && "NO".equalsIgnoreCase(String.valueOf(tranche.get("IS_NULLABLE")))) {
            jdbcTemplate.execute("ALTER TABLE paiements MODIFY COLUMN tranche_id INT NULL");
            LOG.info("Migration : paiements.tranche_id rendu nullable.");
        }

        migrerInscriptionsExamens();

        // Ancienne colonne NOT NULL sans défaut, plus mappée par l'entité Examen : bloquait tout INSERT.
        if (column("examens", "frais_inscription") != null) {
            jdbcTemplate.execute("ALTER TABLE examens DROP COLUMN frais_inscription");
            LOG.info("Migration : colonne obsolète examens.frais_inscription supprimée.");
        }

        // Ancienne colonne NOT NULL sans défaut, plus mappée par l'entité Reclamation : bloquait tout INSERT.
        Map<String, Object> objet = column("reclamations", "objet");
        if (objet != null && "NO".equalsIgnoreCase(String.valueOf(objet.get("IS_NULLABLE")))) {
            jdbcTemplate.execute("ALTER TABLE reclamations MODIFY COLUMN objet VARCHAR(180) NULL");
            LOG.info("Migration : reclamations.objet rendu nullable.");
        }
    }

    private void migrerInscriptionsExamens() {
        Map<String, Object> statut = column("inscriptions_examens", "statut");
        if (statut == null) {
            return; // table absente
        }
        if ("enum".equalsIgnoreCase(String.valueOf(statut.get("DATA_TYPE")))) {
            jdbcTemplate.execute("ALTER TABLE inscriptions_examens "
                    + "MODIFY COLUMN statut VARCHAR(30) NOT NULL DEFAULT 'inscrite'");
            LOG.info("Migration : inscriptions_examens.statut converti en VARCHAR(30).");
        }
        ajouterColonneSiAbsente("inscriptions_examens", "date_demande", "DATETIME(6) NULL");
        ajouterColonneSiAbsente("inscriptions_examens", "date_limite_reponse", "DATETIME(6) NULL");
        ajouterColonneSiAbsente("inscriptions_examens", "date_reponse", "DATETIME(6) NULL");
        ajouterColonneSiAbsente("inscriptions_examens", "motif_refus", "TEXT NULL");
        ajouterColonneSiAbsente("inscriptions_examens", "repondu_par_id", "INT NULL");
    }

    private void ajouterColonneSiAbsente(String table, String colonne, String definition) {
        if (column(table, colonne) == null) {
            jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + colonne + " " + definition);
            LOG.info("Migration : colonne {}.{} ajoutée.", table, colonne);
        }
    }

    private boolean isMySql() {
        try {
            String product = jdbcTemplate.execute(
                    (org.springframework.jdbc.core.ConnectionCallback<String>) connection ->
                            connection.getMetaData().getDatabaseProductName());
            return product != null && product.toLowerCase().contains("mysql");
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private Map<String, Object> column(String table, String column) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT DATA_TYPE, IS_NULLABLE FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
                table, column);
        return rows.isEmpty() ? null : rows.get(0);
    }
}
