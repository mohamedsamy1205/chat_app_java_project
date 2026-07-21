package com.websocket.websocket.service;

import java.io.IOException;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Service
public class CloudinaryService {
    private final Cloudinary cloudinary;

    public CloudinaryService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    public String uploadFile(MultipartFile base64Image) throws IOException {

        byte[] imageBytes = base64Image.getBytes();

        Map<?, ?> uploadResult = cloudinary.uploader()
                .upload(imageBytes, ObjectUtils.emptyMap());

        return uploadResult.get("secure_url").toString();
    }
}
