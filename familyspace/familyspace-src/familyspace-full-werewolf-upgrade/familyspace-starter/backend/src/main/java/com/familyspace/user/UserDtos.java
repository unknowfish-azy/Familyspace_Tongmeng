package com.familyspace.user;

import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public class UserDtos {
    public record UserMe(Long id, String publicId, String email, String role, Integer status, String banReason, java.time.LocalDateTime mutedUntil, UserProfile profile) {}

    public record UserSearchResult(Long id, String publicId, String nickname, String avatarUrl, Boolean self) {}

    public record UpdateProfileRequest(
            @Size(max = 80) String nickname,
            String avatarUrl,
            String gender,
            LocalDate birthday,
            @Size(max = 500) String bio,
            String familyRole,
            String themeColor,
            String frameStyle,
            String badge
    ) {}
}
