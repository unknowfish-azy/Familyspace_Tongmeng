package com.familyspace.file;

import com.familyspace.common.ApiResponse;
import com.familyspace.security.SecurityUtils;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/files")
public class FileController {
    private final FileStorageService storageService;

    public FileController(FileStorageService storageService) {
        this.storageService = storageService;
    }

    @PostMapping("/upload")
    public ApiResponse<FileResource> upload(Authentication authentication, @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(storageService.save(SecurityUtils.currentUserId(authentication), file));
    }
}
