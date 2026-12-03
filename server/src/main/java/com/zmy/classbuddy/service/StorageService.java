package com.zmy.classbuddy.service;

import com.zmy.classbuddy.common.ApiException;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class StorageService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "audio/mpeg", "audio/mp4",
            "audio/wav", "audio/x-wav", "audio/webm", "audio/ogg");
    private static final long MAX_SIZE = 20L * 1024 * 1024;
    private static final String FILE_NAME_PATTERN = "[A-Za-z0-9_-]{1,128}\\.(jpg|jpeg|png|webp|mp3|mp4|wav|webm|ogg)";

    private final Path root;

    public StorageService(@Value("${app.storage.local-path:${STORAGE_LOCAL_PATH:./data/uploads}}") String localPath) {
        this.root = Path.of(localPath).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("无法创建本地文件存储目录", e);
        }
    }

    public StoredFile store(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "不支持的文件类型");
        }
        if (file.isEmpty() || file.getSize() == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "文件不能为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "文件大小不能超过 20MB");
        }
        String storedName = UUID.randomUUID() + "." + extension(contentType);
        Path target = root.resolve(storedName).normalize();
        try {
            file.transferTo(target);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "文件保存失败");
        }
        return new StoredFile("/api/files/" + storedName, storedName, contentType, file.getSize());
    }

    public Resource load(String fileName) {
        if (fileName == null || !fileName.matches(FILE_NAME_PATTERN)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "文件名不合法");
        }
        Path file = root.resolve(fileName).normalize();
        if (!file.getParent().equals(root) || !Files.isRegularFile(file)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "文件不存在");
        }
        try {
            Resource resource = new UrlResource(file.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ApiException(HttpStatus.NOT_FOUND, "文件不存在");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "文件读取失败");
        }
    }

    private String extension(String contentType) {
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            case "audio/mpeg" -> "mp3";
            case "audio/mp4" -> "mp4";
            case "audio/wav", "audio/x-wav" -> "wav";
            case "audio/webm" -> "webm";
            case "audio/ogg" -> "ogg";
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "不支持的文件类型");
        };
    }

    public record StoredFile(String url, String fileName, String contentType, long size) {
    }
}
