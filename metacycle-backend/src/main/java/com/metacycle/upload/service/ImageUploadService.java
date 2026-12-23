package com.metacycle.upload.service;

import com.metacycle.common.exception.BizException;
import com.metacycle.common.exception.ErrorCode;
import com.metacycle.upload.dto.UploadedImageResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class ImageUploadService {

    private static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024;
    private static final DateTimeFormatter DIRECTORY_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM");

    private final Path uploadRoot;

    public ImageUploadService(@Value("${app.upload.dir:./data/uploads}") String uploadDir) {
        this.uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public UploadedImageResponse storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "上传图片不能为空");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BizException(ErrorCode.PAYLOAD_TOO_LARGE);
        }
        try {
            byte[] content = file.getBytes();
            String extension = detectExtension(content);
            String relativeDir = LocalDate.now().format(DIRECTORY_FORMAT);
            String filename = UUID.randomUUID().toString().replace("-", "") + "." + extension;
            Path directory = uploadRoot.resolve(relativeDir).normalize();
            if (!directory.startsWith(uploadRoot)) {
                throw new BizException(ErrorCode.BAD_REQUEST, "非法文件路径");
            }
            Files.createDirectories(directory);
            Files.write(directory.resolve(filename), content);
            return new UploadedImageResponse("/uploads/" + relativeDir + "/" + filename);
        } catch (IOException ex) {
            throw new BizException(ErrorCode.INTERNAL_ERROR, "图片保存失败，请稍后重试");
        }
    }

    private String detectExtension(byte[] bytes) {
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && (bytes[1] & 0xFF) == 0x50
                && (bytes[2] & 0xFF) == 0x4E && (bytes[3] & 0xFF) == 0x47) {
            return "png";
        }
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 12
                && new String(bytes, 0, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("RIFF")
                && new String(bytes, 8, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("WEBP")) {
            return "webp";
        }
        throw new BizException(ErrorCode.BAD_REQUEST, "仅支持 JPG、PNG 或 WebP 格式图片");
    }
}
