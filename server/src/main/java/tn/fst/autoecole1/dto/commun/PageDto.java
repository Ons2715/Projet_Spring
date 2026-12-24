package tn.fst.autoecole1.dto.commun;

import java.util.List;

/** Page de résultats. */
public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages) { }
