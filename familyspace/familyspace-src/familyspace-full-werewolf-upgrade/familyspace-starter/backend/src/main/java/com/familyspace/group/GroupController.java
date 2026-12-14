package com.familyspace.group;

import com.familyspace.common.ApiResponse;
import com.familyspace.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/groups")
public class GroupController {
    private final GroupService groupService;

    public GroupController(GroupService groupService) {
        this.groupService = groupService;
    }

    @PostMapping
    public ApiResponse<GroupDtos.GroupView> create(Authentication authentication, @Valid @RequestBody GroupDtos.CreateGroupRequest req) {
        return ApiResponse.ok("创建成功", groupService.create(SecurityUtils.currentUserId(authentication), req));
    }

    @GetMapping
    public ApiResponse<List<GroupDtos.GroupView>> myGroups(Authentication authentication) {
        return ApiResponse.ok(groupService.myGroups(SecurityUtils.currentUserId(authentication)));
    }

    @GetMapping("/{id}")
    public ApiResponse<GroupDtos.GroupDetail> detail(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.ok(groupService.detail(SecurityUtils.currentUserId(authentication), id));
    }

    @PutMapping("/{id}")
    public ApiResponse<GroupDtos.GroupDetail> update(Authentication authentication, @PathVariable Long id, @RequestBody GroupDtos.UpdateGroupRequest req) {
        return ApiResponse.ok("修改成功", groupService.update(SecurityUtils.currentUserId(authentication), id, req));
    }

    @GetMapping("/{id}/members")
    public ApiResponse<List<GroupDtos.MemberView>> members(Authentication authentication, @PathVariable Long id) {
        groupService.detail(SecurityUtils.currentUserId(authentication), id);
        return ApiResponse.ok(groupService.members(id));
    }

    @PostMapping("/{id}/members")
    public ApiResponse<GroupDtos.GroupDetail> addMember(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GroupDtos.AddMemberRequest req) {
        return ApiResponse.ok("添加成功", groupService.addMemberChecked(SecurityUtils.currentUserId(authentication), id, req.userId()));
    }

    @PostMapping("/{id}/members/by-public-id")
    public ApiResponse<GroupDtos.GroupDetail> addMemberByPublicId(Authentication authentication, @PathVariable Long id, @Valid @RequestBody GroupDtos.AddMemberByPublicIdRequest req) {
        return ApiResponse.ok("添加成功", groupService.addMemberByPublicId(SecurityUtils.currentUserId(authentication), id, req.publicId()));
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ApiResponse<String> removeMember(Authentication authentication, @PathVariable Long id, @PathVariable Long userId) {
        groupService.removeMember(SecurityUtils.currentUserId(authentication), id, userId);
        return ApiResponse.ok("已移除", "OK");
    }

    @PostMapping("/{id}/leave")
    public ApiResponse<String> leave(Authentication authentication, @PathVariable Long id) {
        groupService.leave(SecurityUtils.currentUserId(authentication), id);
        return ApiResponse.ok("已退出", "OK");
    }

    @DeleteMapping("/{id}")
    public ApiResponse<String> dismiss(Authentication authentication, @PathVariable Long id) {
        groupService.dismiss(SecurityUtils.currentUserId(authentication), id);
        return ApiResponse.ok("群聊已解散", "OK");
    }
}
