package com.familyspace.group;

import com.familyspace.common.BizException;
import com.familyspace.user.UserAccount;
import com.familyspace.user.UserAccountRepository;
import com.familyspace.user.UserProfile;
import com.familyspace.user.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

@Service
public class GroupService {
    private final GroupInfoRepository groupRepository;
    private final GroupMemberRepository memberRepository;
    private final UserAccountRepository accountRepository;
    private final UserProfileRepository profileRepository;
    private final Random random = new Random();

    public GroupService(GroupInfoRepository groupRepository,
                        GroupMemberRepository memberRepository,
                        UserAccountRepository accountRepository,
                        UserProfileRepository profileRepository) {
        this.groupRepository = groupRepository;
        this.memberRepository = memberRepository;
        this.accountRepository = accountRepository;
        this.profileRepository = profileRepository;
    }

    @Transactional
    public GroupDtos.GroupView create(Long ownerId, GroupDtos.CreateGroupRequest req) {
        GroupInfo group = new GroupInfo();
        group.setGroupCode(generateGroupCode());
        group.setGroupName(req.groupName());
        group.setAvatarUrl(req.avatarUrl());
        group.setAnnouncement(req.announcement());
        group.setOwnerId(ownerId);
        group = groupRepository.save(group);
        addMember(group.getId(), ownerId, "OWNER");
        if (req.memberIds() != null) {
            for (Long uid : req.memberIds()) addMember(group.getId(), uid, "MEMBER");
        }
        return toView(group, ownerId);
    }

    public List<GroupDtos.GroupView> myGroups(Long userId) {
        List<GroupMember> members = memberRepository.findByUserId(userId);
        List<GroupDtos.GroupView> groups = new ArrayList<>();
        for (GroupMember m : members) {
            groupRepository.findById(m.getGroupId()).ifPresent(g -> groups.add(toView(g, userId)));
        }
        groups.sort(Comparator.comparing(GroupDtos.GroupView::createdAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed());
        return groups;
    }

    public GroupDtos.GroupDetail detail(Long operatorId, Long groupId) {
        GroupInfo group = groupRepository.findById(groupId).orElseThrow(() -> new BizException("群聊不存在"));
        ensureMember(groupId, operatorId);
        return new GroupDtos.GroupDetail(toView(group, operatorId), members(groupId));
    }

    public List<GroupDtos.MemberView> members(Long groupId) {
        GroupInfo group = groupRepository.findById(groupId).orElseThrow(() -> new BizException("群聊不存在"));
        List<GroupDtos.MemberView> list = new ArrayList<>();
        for (GroupMember m : memberRepository.findByGroupIdOrderByJoinedAtAsc(groupId)) {
            UserAccount account = accountRepository.findById(m.getUserId()).orElse(null);
            UserProfile profile = profileRepository.findByUserId(m.getUserId()).orElse(null);
            String publicId = account == null ? null : account.getPublicId();
            String nickname = profile == null || profile.getNickname() == null ? "用户" + m.getUserId() : profile.getNickname();
            String avatar = profile == null ? null : profile.getAvatarUrl();
            list.add(new GroupDtos.MemberView(m.getUserId(), publicId, nickname, avatar, m.getRole(), m.getJoinedAt(), group.getOwnerId().equals(m.getUserId())));
        }
        return list;
    }

    @Transactional
    public GroupDtos.GroupDetail update(Long operatorId, Long groupId, GroupDtos.UpdateGroupRequest req) {
        GroupInfo group = groupRepository.findById(groupId).orElseThrow(() -> new BizException("群聊不存在"));
        requireOwner(group, operatorId);
        if (req.groupName() != null && !req.groupName().isBlank()) group.setGroupName(req.groupName());
        if (req.avatarUrl() != null) group.setAvatarUrl(req.avatarUrl());
        if (req.announcement() != null) group.setAnnouncement(req.announcement());
        groupRepository.save(group);
        return detail(operatorId, groupId);
    }

    public void addMember(Long groupId, Long userId, String role) {
        if (memberRepository.existsByGroupIdAndUserId(groupId, userId)) return;
        GroupMember member = new GroupMember();
        member.setGroupId(groupId);
        member.setUserId(userId);
        member.setRole(role == null ? "MEMBER" : role);
        memberRepository.save(member);
    }

    @Transactional
    public GroupDtos.GroupDetail addMemberChecked(Long operatorId, Long groupId, Long userId) {
        GroupInfo group = groupRepository.findById(groupId).orElseThrow(() -> new BizException("群聊不存在"));
        requireOwner(group, operatorId);
        accountRepository.findById(userId).orElseThrow(() -> new BizException("用户不存在"));
        addMember(groupId, userId, "MEMBER");
        return detail(operatorId, groupId);
    }

    @Transactional
    public GroupDtos.GroupDetail addMemberByPublicId(Long operatorId, Long groupId, String publicId) {
        GroupInfo group = groupRepository.findById(groupId).orElseThrow(() -> new BizException("群聊不存在"));
        requireOwner(group, operatorId);
        UserAccount target = accountRepository.findByPublicId(publicId).orElseThrow(() -> new BizException("没有找到该玩家 ID"));
        addMember(groupId, target.getId(), "MEMBER");
        return detail(operatorId, groupId);
    }

    @Transactional
    public void removeMember(Long operatorId, Long groupId, Long userId) {
        GroupInfo group = groupRepository.findById(groupId).orElseThrow(() -> new BizException("群聊不存在"));
        requireOwner(group, operatorId);
        if (group.getOwnerId().equals(userId)) throw new BizException("不能移除群主");
        memberRepository.deleteByGroupIdAndUserId(groupId, userId);
    }

    @Transactional
    public void leave(Long operatorId, Long groupId) {
        GroupInfo group = groupRepository.findById(groupId).orElseThrow(() -> new BizException("群聊不存在"));
        if (group.getOwnerId().equals(operatorId)) throw new BizException("群主不能直接退出，请解散群聊");
        memberRepository.deleteByGroupIdAndUserId(groupId, operatorId);
    }

    @Transactional
    public void dismiss(Long operatorId, Long groupId) {
        GroupInfo group = groupRepository.findById(groupId).orElseThrow(() -> new BizException("群聊不存在"));
        requireOwner(group, operatorId);
        memberRepository.deleteByGroupId(groupId);
        groupRepository.delete(group);
    }

    private void ensureMember(Long groupId, Long userId) {
        if (!memberRepository.existsByGroupIdAndUserId(groupId, userId)) throw new BizException("你不是该群成员");
    }

    private void requireOwner(GroupInfo group, Long operatorId) {
        if (!group.getOwnerId().equals(operatorId)) throw new BizException("只有群主可以操作");
    }

    private GroupDtos.GroupView toView(GroupInfo group, Long viewerId) {
        if (group.getGroupCode() == null || group.getGroupCode().isBlank()) {
            group.setGroupCode(generateGroupCode());
            groupRepository.save(group);
        }
        return new GroupDtos.GroupView(
                group.getId(), group.getGroupCode(), group.getGroupName(), group.getAvatarUrl(), group.getAnnouncement(),
                group.getOwnerId(), group.getOwnerId().equals(viewerId), memberRepository.countByGroupId(group.getId()), group.getCreatedAt()
        );
    }

    private String generateGroupCode() {
        for (int i = 0; i < 100; i++) {
            String code = String.valueOf(100000 + random.nextInt(900000));
            if (!groupRepository.existsByGroupCode(code)) return code;
        }
        throw new BizException("生成群号失败，请重试");
    }
}
