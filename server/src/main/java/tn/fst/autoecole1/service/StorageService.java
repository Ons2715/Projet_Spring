package tn.fst.autoecole1.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    String store(MultipartFile file);

    String store(byte[] content, String originalName);

    byte[] load(String filename);

    void delete(String filename);
}