package com.example.rent.resources;

import com.example.rent.service.ImageService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/images")
@RequiredArgsConstructor
public class ImageResource {

    private final ImageService imageService;

    @PostMapping
    @Operation(summary = "Envia imagens e devolve as URLs")
    public ResponseEntity<List<String>> upload(@RequestParam("files") List<MultipartFile> files) {
        return ResponseEntity.ok(imageService.uploadImages(files));
    }
}
