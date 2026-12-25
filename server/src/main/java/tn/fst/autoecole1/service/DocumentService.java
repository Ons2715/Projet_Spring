package tn.fst.autoecole1.service;

import org.springframework.lang.NonNull;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentDto;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentRequest;

import java.util.List;

public interface DocumentService {

    /** Tous les documents. */
    List<DocumentDto> lister();

    /** Le document qui a cet id. */
    DocumentDto detail(@NonNull Integer id);

    /** Crée un document et le rattache à un utilisateur. */
    DocumentDto creer(@NonNull DocumentRequest request);

    /** Modifie un document existant. */
    DocumentDto modifier(@NonNull Integer id, @NonNull DocumentRequest request);

    /** Supprime un document. */
    void supprimer(@NonNull Integer id);
}
