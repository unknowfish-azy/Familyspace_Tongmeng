package com.familyspace.friend;

import com.familyspace.common.ApiResponse;
import com.familyspace.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/friends")
public class FriendController {
    private final FriendService friendService;
    public FriendController(FriendService friendService) { this.friendService = friendService; }

    @PostMapping("/request")
    public ApiResponse<FriendRequest> request(Authentication authentication, @Valid @RequestBody FriendDtos.RequestFriendRequest req) {
        return ApiResponse.ok(friendService.request(SecurityUtils.currentUserId(authentication), req));
    }

    @GetMapping("/requests")
    public ApiResponse<List<FriendDtos.FriendRequestView>> pending(Authentication authentication) {
        return ApiResponse.ok(friendService.pending(SecurityUtils.currentUserId(authentication)));
    }

    @PostMapping("/accept")
    public ApiResponse<String> accept(Authentication authentication, @Valid @RequestBody FriendDtos.AcceptFriendRequest req) {
        return ApiResponse.ok(friendService.accept(SecurityUtils.currentUserId(authentication), req.requestId()));
    }

    @PostMapping("/reject")
    public ApiResponse<String> reject(Authentication authentication, @Valid @RequestBody FriendDtos.AcceptFriendRequest req) {
        return ApiResponse.ok(friendService.reject(SecurityUtils.currentUserId(authentication), req.requestId()));
    }

    @GetMapping
    public ApiResponse<List<FriendDtos.FriendView>> friends(Authentication authentication) {
        return ApiResponse.ok(friendService.friends(SecurityUtils.currentUserId(authentication)));
    }

    @DeleteMapping("/{friendUserId}")
    public ApiResponse<String> deleteFriend(Authentication authentication, @PathVariable Long friendUserId) {
        return ApiResponse.ok(friendService.deleteFriend(SecurityUtils.currentUserId(authentication), friendUserId));
    }

    @PostMapping("/{friendUserId}/block")
    public ApiResponse<FriendDtos.FriendView> block(Authentication authentication, @PathVariable Long friendUserId) {
        return ApiResponse.ok(friendService.blockFriend(SecurityUtils.currentUserId(authentication), friendUserId, true));
    }

    @PostMapping("/{friendUserId}/unblock")
    public ApiResponse<FriendDtos.FriendView> unblock(Authentication authentication, @PathVariable Long friendUserId) {
        return ApiResponse.ok(friendService.blockFriend(SecurityUtils.currentUserId(authentication), friendUserId, false));
    }
}
