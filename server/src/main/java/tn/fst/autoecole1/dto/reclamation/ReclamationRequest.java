package tn.fst.autoecole1.dto.reclamation;

/** {@code reservationRef} : "booking#12" ; sinon {@code personneConcerneeId}. {@code pieceData} : data URL. */
public record ReclamationRequest(
        String reservationRef,
        Integer personneConcerneeId,
        String raison,
        String pieceNom,
        String pieceType,
        String pieceData) { }
