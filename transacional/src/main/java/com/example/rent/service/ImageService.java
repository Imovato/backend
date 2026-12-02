package com.example.rent.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ImageService {

    private static final String PASTA = "imovato/accommodations";
    private static final String ENVIE_UMA_IMAGEM = "Envie ao menos uma imagem.";
    private static final String ERRO_NO_UPLOAD = "Erro ao fazer upload para Cloudinary";

    private final Cloudinary cloudinary;

    public ImageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public List<String> uploadImages(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException(ENVIE_UMA_IMAGEM);
        }
        List<String> urls = new ArrayList<>();
        for (MultipartFile arquivo : files) {
            urls.add(enviar(arquivo));
        }
        return urls;
    }

    private String enviar(MultipartFile arquivo) {
        try {
            Map<?, ?> resultado = cloudinary.uploader().upload(arquivo.getBytes(), ObjectUtils.asMap("folder", PASTA));
            return resultado.get("secure_url").toString();
        } catch (Exception excecao) {
            throw new RuntimeException(ERRO_NO_UPLOAD, excecao);
        }
    }
}
