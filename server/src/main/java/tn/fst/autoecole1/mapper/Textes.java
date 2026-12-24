package tn.fst.autoecole1.mapper;

import org.mapstruct.Named;

/** Conversions de textes partagées par les mappers MapStruct. */
public final class Textes {

    private Textes() { }

    @Named("sansEspaces")
    public static String sansEspaces(String texte) {
        return texte == null ? null : texte.trim();
    }
}
