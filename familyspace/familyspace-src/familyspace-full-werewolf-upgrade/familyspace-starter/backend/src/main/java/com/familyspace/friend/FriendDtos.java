package com.familyspace.friend;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class FriendDtos {
    public record RequestFriendRequest(@NotNull Long toUserId, @Size(max = 200) String message) {}
    public record AcceptFriendRequest(@NotNull Long requestId) {}
    public record FriendView(Long relationId, Long userId, String publicId, String nickname, String avatarUrl, String remark, Boolean blocked) {}
    public record FriendRequestView(Long requestId, Long fromUserId, String publicId, String nickname, String avatarUrl, String message, String status) {}
}
