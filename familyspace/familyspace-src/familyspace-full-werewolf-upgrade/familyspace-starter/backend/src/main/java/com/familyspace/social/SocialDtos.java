package com.familyspace.social;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public class SocialDtos {
    public record CreatePostRequest(@NotBlank @Size(max = 3000) String content, String visibility) {}
    public record CommentRequest(@NotBlank @Size(max = 1000) String content, Long parentId) {}
    public record PostDto(Long id, Long userId, String publicId, String nickname, String avatarUrl, String content, String visibility, LocalDateTime createdAt) {}
}
