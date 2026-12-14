package com.familyspace.group;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

public class GroupDtos {
    public record CreateGroupRequest(@NotBlank String groupName, String avatarUrl, String announcement, List<Long> memberIds) {}
    public record AddMemberRequest(@NotNull Long userId) {}
    public record AddMemberByPublicIdRequest(@NotBlank String publicId) {}
    public record UpdateGroupRequest(String groupName, String avatarUrl, String announcement) {}
    public record MemberView(Long userId, String publicId, String nickname, String avatarUrl, String role, LocalDateTime joinedAt, boolean owner) {}
    public record GroupView(Long id, String groupCode, String groupName, String avatarUrl, String announcement, Long ownerId, boolean owner, long memberCount, LocalDateTime createdAt) {}
    public record GroupDetail(GroupView group, List<MemberView> members) {}
}
