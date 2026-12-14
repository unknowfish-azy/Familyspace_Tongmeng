package com.familyspace.file;

import com.familyspace.common.BizException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class FileStorageService {
    @Value("${app.upload.dir}")
    private String uploadDir;

    @Value("${app.upload.public-path}")
    private String publicPath;

    private final FileResourceRepository fileRepository;

    public FileStorageService(FileResourceRepository fileRepository) {
        this.fileRepository = fileRepository;
    }

    public FileResource save(Long uploaderId, MultipartFile file) {
        if (file.isEmpty()) throw new BizException("上传文件不能为空");
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String suffix = original.contains(".") ? original.substring(original.lastIndexOf('.')) : "";
        String storageName = UUID.randomUUID() + suffix;
        try {
            Path dir = Path.of(uploadDir).toAbsolutePath();
            Files.createDirectories(dir);
            Path target = dir.resolve(storageName);
            file.transferTo(target);
            FileResource resource = new FileResource();
            resource.setUploaderId(uploaderId);
            resource.setOriginalName(original);
            resource.setStorageName(storageName);
            resource.setUrl(publicPath + storageName);
            resource.setContentType(file.getContentType());
            resource.setSizeBytes(file.getSize());
            return fileRepository.save(resource);
        } catch (IOException e) {
            throw new BizException("文件保存失败：" + e.getMessage());
        }
    }
}
