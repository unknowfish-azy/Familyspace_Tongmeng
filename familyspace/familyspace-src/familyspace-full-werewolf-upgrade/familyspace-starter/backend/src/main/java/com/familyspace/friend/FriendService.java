package com.familyspace.friend;

import com.familyspace.common.BizException;
import com.familyspace.user.UserAccount;
import com.familyspace.user.UserAccountRepository;
import com.familyspace.user.UserProfile;
import com.familyspace.user.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FriendService {
    private final FriendRequestRepository requestRepository;
    private final FriendRelationRepository relationRepository;
    private final UserAccountRepository userAccountRepository;
    private final UserProfileRepository profileRepository;

    public FriendService(FriendRequestRepository requestRepository,
                         FriendRelationRepository relationRepository,
                         UserAccountRepository userAccountRepository,
                         UserProfileRepository profileRepository) {
        this.requestRepository = requestRepository;
        this.relationRepository = relationRepository;
        this.userAccountRepository = userAccountRepository;
        this.profileRepository = profileRepository;
    }

    public FriendRequest request(Long fromUserId, FriendDtos.RequestFriendRequest req) {
        if (fromUserId.equals(req.toUserId())) throw new BizException("可以搜索到自己，但不能添加自己为好友");
        if (!userAccountRepository.existsById(req.toUserId())) throw new BizException("目标用户不存在");
        if (relationRepository.existsByUserIdAndFriendUserId(fromUserId, req.toUserId())) throw new BizException("已经是好友");
        if (requestRepository.findFirstByFromUserIdAndToUserIdAndStatus(fromUserId, req.toUserId(), "PENDING").isPresent()) {
            throw new BizException("好友申请已发送，请等待对方处理");
        }
        FriendRequest fr = new FriendRequest();
        fr.setFromUserId(fromUserId);
        fr.setToUserId(req.toUserId());
        fr.setMessage(req.message());
        return requestRepository.save(fr);
    }

    public List<FriendDtos.FriendRequestView> pending(Long userId) {
        return requestRepository.findByToUserIdAndStatusOrderByCreatedAtDesc(userId, "PENDING")
                .stream().map(this::toRequestView).toList();
    }

    public List<FriendDtos.FriendView> friends(Long userId) {
        return relationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toFriendView).toList();
    }

    @Transactional
    public String accept(Long userId, Long requestId) {
        FriendRequest req = requestRepository.findById(requestId).orElseThrow(() -> new BizException("好友申请不存在"));
        if (!req.getToUserId().equals(userId)) throw new BizException("无权处理该申请");
        req.setStatus("ACCEPTED");
        requestRepository.save(req);
        createRelation(req.getFromUserId(), req.getToUserId());
        createRelation(req.getToUserId(), req.getFromUserId());
        return "已同意好友申请";
    }

    @Transactional
    public String reject(Long userId, Long requestId) {
        FriendRequest req = requestRepository.findById(requestId).orElseThrow(() -> new BizException("好友申请不存在"));
        if (!req.getToUserId().equals(userId)) throw new BizException("无权处理该申请");
        req.setStatus("REJECTED");
        requestRepository.save(req);
        return "已拒绝好友申请";
    }

    @Transactional
    public String deleteFriend(Long userId, Long friendUserId) {
        relationRepository.deleteByUserIdAndFriendUserId(userId, friendUserId);
        relationRepository.deleteByUserIdAndFriendUserId(friendUserId, userId);
        return "好友已删除";
    }

    @Transactional
    public FriendDtos.FriendView blockFriend(Long userId, Long friendUserId, boolean blocked) {
        FriendRelation relation = relationRepository.findByUserIdAndFriendUserId(userId, friendUserId)
                .orElseThrow(() -> new BizException("好友关系不存在"));
        relation.setBlocked(blocked);
        relationRepository.save(relation);
        return toFriendView(relation);
    }

    private void createRelation(Long userId, Long friendUserId) {
        if (!relationRepository.existsByUserIdAndFriendUserId(userId, friendUserId)) {
            FriendRelation relation = new FriendRelation();
            relation.setUserId(userId);
            relation.setFriendUserId(friendUserId);
            relationRepository.save(relation);
        }
    }

    private FriendDtos.FriendView toFriendView(FriendRelation relation) {
        UserAccount account = userAccountRepository.findById(relation.getFriendUserId()).orElse(null);
        UserProfile profile = profileRepository.findByUserId(relation.getFriendUserId()).orElse(null);
        return new FriendDtos.FriendView(
                relation.getId(),
                relation.getFriendUserId(),
                account == null ? null : account.getPublicId(),
                profile == null ? "Family 用户" : profile.getNickname(),
                profile == null ? null : profile.getAvatarUrl(),
                relation.getRemark(),
                Boolean.TRUE.equals(relation.getBlocked())
        );
    }

    private FriendDtos.FriendRequestView toRequestView(FriendRequest req) {
        UserAccount account = userAccountRepository.findById(req.getFromUserId()).orElse(null);
        UserProfile profile = profileRepository.findByUserId(req.getFromUserId()).orElse(null);
        return new FriendDtos.FriendRequestView(
                req.getId(), req.getFromUserId(),
                account == null ? null : account.getPublicId(),
                profile == null ? "Family 用户" : profile.getNickname(),
                profile == null ? null : profile.getAvatarUrl(),
                req.getMessage(), req.getStatus()
        );
    }
}
