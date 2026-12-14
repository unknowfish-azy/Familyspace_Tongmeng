package com.familyspace.admin;

import com.familyspace.common.ApiResponse;
import com.familyspace.security.SecurityUtils;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService service;
    private final AdminRoomService roomService;
    public AdminController(AdminService service, AdminRoomService roomService) {
        this.service = service;
        this.roomService = roomService;
    }
    @GetMapping("/users") public ApiResponse<List<AdminDtos.UserAdminView>> users(Authentication a){ return ApiResponse.ok(service.users(SecurityUtils.currentUserId(a))); }
    @PostMapping("/admins") public ApiResponse<AdminDtos.UserAdminView> assign(Authentication a, @RequestBody AdminDtos.AssignAdminRequest req){ return ApiResponse.ok(service.assignAdmin(SecurityUtils.currentUserId(a), req)); }
    @DeleteMapping("/admins/{publicId}") public ApiResponse<AdminDtos.UserAdminView> revoke(Authentication a, @PathVariable String publicId){ return ApiResponse.ok(service.revokeAdmin(SecurityUtils.currentUserId(a), publicId)); }
    @PostMapping("/users/ban") public ApiResponse<AdminDtos.UserAdminView> ban(Authentication a, @RequestBody AdminDtos.BanRequest req){ return ApiResponse.ok(service.ban(SecurityUtils.currentUserId(a), req)); }
    @PostMapping("/users/{publicId}/unban") public ApiResponse<AdminDtos.UserAdminView> unban(Authentication a, @PathVariable String publicId){ return ApiResponse.ok(service.unban(SecurityUtils.currentUserId(a), publicId)); }
    @PostMapping("/users/mute") public ApiResponse<AdminDtos.UserAdminView> mute(Authentication a, @RequestBody AdminDtos.MuteRequest req){ return ApiResponse.ok(service.mute(SecurityUtils.currentUserId(a), req)); }
    @PostMapping("/password") public ApiResponse<Void> changePassword(Authentication a, @RequestBody AdminDtos.ChangePasswordRequest req){ service.changePassword(SecurityUtils.currentUserId(a), req); return ApiResponse.ok("密码已修改", null); }
    @PostMapping("/appeals") public ApiResponse<AdminAppeal> submitAppeal(Authentication a, @RequestBody AdminDtos.AppealRequest req){ return ApiResponse.ok(service.submitAppeal(SecurityUtils.currentUserId(a), req)); }
    @GetMapping("/appeals") public ApiResponse<List<AdminAppeal>> appeals(Authentication a){ return ApiResponse.ok(service.appeals(SecurityUtils.currentUserId(a))); }
    @PostMapping("/appeals/{id}/handle") public ApiResponse<AdminAppeal> handle(Authentication a, @PathVariable Long id, @RequestBody AdminDtos.AppealHandleRequest req){ return ApiResponse.ok(service.handleAppeal(SecurityUtils.currentUserId(a), id, req)); }
    @PostMapping("/ai/chat") public ApiResponse<AdminDtos.AiChatResponse> ai(Authentication a, @RequestBody AdminDtos.AiChatRequest req){ return ApiResponse.ok(service.aiReply(SecurityUtils.currentUserId(a), req)); }

    // ═══════════════════════════════════════════════════════
    //  房间清理（管理员专用）
    // ═══════════════════════════════════════════════════════
    @GetMapping("/rooms") public ApiResponse<Map<String, Object>> roomStats(Authentication a) {
        return ApiResponse.ok(roomService.getRoomStats(SecurityUtils.currentUserId(a)));
    }
    @DeleteMapping("/rooms/cleanup") public ApiResponse<Map<String, Object>> cleanupRooms(Authentication a, @RequestBody Map<String, Object> params) {
        return ApiResponse.ok(roomService.cleanupRooms(SecurityUtils.currentUserId(a), params));
    }
    @DeleteMapping("/rooms/{roomId}") public ApiResponse<Map<String, Object>> deleteRoomById(Authentication a, @PathVariable Long roomId) {
        return ApiResponse.ok(roomService.adminDeleteRoom(SecurityUtils.currentUserId(a), roomId));
    }
}
