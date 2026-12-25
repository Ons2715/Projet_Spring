package tn.fst.autoecole1.service;

import org.springframework.lang.NonNull;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentDto;
import tn.fst.autoecole1.dto.document.DocumentDtos.DocumentRequest;

import java.util.List;

public interface DocumentService {

    List<DocumentDto> lister();

    DocumentDto detail(@NonNull Integer id);

    DocumentDto creer(@NonNull DocumentRequest request);

    DocumentDto modifier(@NonNull Integer id, @NonNull DocumentRequest request);

    void supprimer(@NonNull Integer id);
}
