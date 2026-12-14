package com.familyspace.user;

import com.familyspace.common.ApiResponse;
import com.familyspace.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    public UserController(UserService userService) { this.userService = userService; }

    @GetMapping("/me")
    public ApiResponse<UserDtos.UserMe> me(Authentication authentication) {
        return ApiResponse.ok(userService.me(SecurityUtils.currentUserId(authentication)));
    }

    @GetMapping("/search")
    public ApiResponse<UserDtos.UserSearchResult> search(Authentication authentication, @RequestParam String publicId) {
        return ApiResponse.ok(userService.searchByPublicId(SecurityUtils.currentUserId(authentication), publicId));
    }

    @PutMapping("/me/profile")
    public ApiResponse<UserProfile> updateProfile(Authentication authentication, @Valid @RequestBody UserDtos.UpdateProfileRequest req) {
        return ApiResponse.ok(userService.updateProfile(SecurityUtils.currentUserId(authentication), req));
    }
}
