package com.familyspace.chat;

import com.familyspace.common.ApiResponse;
import com.familyspace.common.BizException;
import com.familyspace.group.GroupMemberRepository;
import com.familyspace.security.SecurityUtils;
import com.familyspace.user.UserAccount;
import com.familyspace.user.UserAccountRepository;
import com.familyspace.user.UserProfile;
import com.familyspace.user.UserProfileRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/groups/{groupId}/messages")
public class ChatRestController {
    private final ChatMessageRepository messageRepository;
    private final GroupMemberRepository memberRepository;
    private final UserAccountRepository accountRepository;
    private final UserProfileRepository profileRepository;

    public ChatRestController(ChatMessageRepository messageRepository,
                              GroupMemberRepository memberRepository,
                              UserAccountRepository accountRepository,
                              UserProfileRepository profileRepository) {
        this.messageRepository = messageRepository;
        this.memberRepository = memberRepository;
        this.accountRepository = accountRepository;
        this.profileRepository = profileRepository;
    }

    @GetMapping
    public ApiResponse<List<ChatDtos.ChatMessageView>> messages(Authentication authentication, @PathVariable Long groupId) {
        Long userId = SecurityUtils.currentUserId(authentication);
        ensureMember(groupId, userId);
        List<ChatMessage> list = messageRepository.findTop100ByGroupIdOrderByCreatedAtDesc(groupId);
        Collections.reverse(list);
        return ApiResponse.ok(list.stream().map(m -> toView(m, userId)).collect(Collectors.toList()));
    }

    @PostMapping
    public ApiResponse<ChatDtos.ChatMessageView> send(Authentication authentication, @PathVariable Long groupId, @RequestBody ChatDtos.SendMessageRequest req) {
        Long userId = SecurityUtils.currentUserId(authentication);
        ensureMember(groupId, userId);
        ChatMessage msg = new ChatMessage();
        msg.setGroupId(groupId);
        msg.setFromUserId(userId);
        msg.setMessageType(req.messageType() == null || req.messageType().isBlank() ? "TEXT" : req.messageType());
        msg.setContent(req.content());
        msg.setMediaUrl(req.mediaUrl());
        return ApiResponse.ok("发送成功", toView(messageRepository.save(msg), userId));
    }

    private void ensureMember(Long groupId, Long userId) {
        if (!memberRepository.existsByGroupIdAndUserId(groupId, userId)) throw new BizException("你不是该群成员");
    }

    private ChatDtos.ChatMessageView toView(ChatMessage m, Long viewerId) {
        UserAccount account = m.getFromUserId() == null ? null : accountRepository.findById(m.getFromUserId()).orElse(null);
        UserProfile profile = m.getFromUserId() == null ? null : profileRepository.findByUserId(m.getFromUserId()).orElse(null);
        String nickname = profile == null || profile.getNickname() == null ? "用户" + m.getFromUserId() : profile.getNickname();
        String avatar = profile == null ? null : profile.getAvatarUrl();
        String publicId = account == null ? null : account.getPublicId();
        return new ChatDtos.ChatMessageView(m.getId(), m.getGroupId(), m.getFromUserId(), publicId, nickname, avatar, m.getMessageType(), m.getContent(), m.getMediaUrl(), m.getCreatedAt(), m.getFromUserId() != null && m.getFromUserId().equals(viewerId));
    }
}
