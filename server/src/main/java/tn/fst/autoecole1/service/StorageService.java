package tn.fst.autoecole1.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    /** Enregistre un fichier envoyé par formulaire et renvoie son nouveau nom. */
    String store(MultipartFile file);

    /** Enregistre un contenu binaire et renvoie son nouveau nom ; originalName ne sert qu'à l'extension. */
    String store(byte[] content, String originalName);

    /** Lit le contenu d'un fichier enregistré. */
    byte[] load(String filename);

    /** Supprime un fichier enregistré. */
    void delete(String filename);
}