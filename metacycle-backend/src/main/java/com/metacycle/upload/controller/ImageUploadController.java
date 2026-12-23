package com.metacycle.upload.controller;

import com.metacycle.common.api.ApiResponse;
import com.metacycle.upload.dto.UploadedImageResponse;
import com.metacycle.upload.service.ImageUploadService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/uploads")
public class ImageUploadController {

    private final ImageUploadService uploadService;

    public ImageUploadController(ImageUploadService uploadService) {
        this.uploadService = uploadService;
    }

    @PostMapping("/images")
    public ApiResponse<UploadedImageResponse> uploadImage(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(uploadService.storeImage(file));
    }
}
