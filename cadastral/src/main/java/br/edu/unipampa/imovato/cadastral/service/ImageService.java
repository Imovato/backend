package br.edu.unipampa.imovato.cadastral.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ImageService {

    private final Path uploadsDirectory;

    public ImageService(@Value("${app.uploads-dir}") String uploadsDirectory) {
		this.uploadsDirectory = Paths.get(uploadsDirectory).toAbsolutePath().normalize();
    }

    public List<String> uploadImages(String accommodationId, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("Envie ao menos uma imagem.");
        }

        List<String> urls = new ArrayList<>();
		Path accommodationDirectory = uploadsDirectory.resolve(accommodationId).normalize();
		if (!accommodationDirectory.startsWith(uploadsDirectory)) {
			throw new IllegalArgumentException("ID de acomodação inválido.");
		}

        for (MultipartFile file : files) {
            try {
				Files.createDirectories(accommodationDirectory);
				String originalName = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
				String safeName = Paths.get(originalName).getFileName().toString();
				String filename = UUID.randomUUID() + "-" + safeName;
				Path destination = accommodationDirectory.resolve(filename).normalize();
				if (!destination.startsWith(accommodationDirectory)) {
					throw new IllegalArgumentException("Nome de arquivo inválido.");
				}
				Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
				urls.add("/accommodations/images/" + accommodationId + "/" + filename);
            } catch (Exception e) {
				throw new RuntimeException("Erro ao salvar imagem localmente", e);
            }
        }

        return urls;
    }

    public List<String> uploadImages(List<MultipartFile> files) {
		return uploadImages("standalone", files);
    }
}
