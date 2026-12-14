package com.familyspace.user;

import com.familyspace.common.BizException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {
    private final UserAccountRepository accountRepository;
    private final UserProfileRepository profileRepository;

    public UserService(UserAccountRepository accountRepository, UserProfileRepository profileRepository) {
        this.accountRepository = accountRepository;
        this.profileRepository = profileRepository;
    }

    public UserDtos.UserMe me(Long userId) {
        UserAccount account = accountRepository.findById(userId).orElseThrow(() -> new BizException("用户不存在"));
        UserProfile profile = profileRepository.findByUserId(userId).orElse(null);
        return new UserDtos.UserMe(account.getId(), account.getPublicId(), account.getEmail(), account.getRole(), account.getStatus(), account.getBanReason(), account.getMutedUntil(), profile);
    }

    public UserDtos.UserSearchResult searchByPublicId(Long currentUserId, String publicId) {
        UserAccount account = accountRepository.findByPublicId(publicId).orElseThrow(() -> new BizException("没有找到该玩家 ID"));
        UserProfile profile = profileRepository.findByUserId(account.getId()).orElse(null);
        return new UserDtos.UserSearchResult(
                account.getId(),
                account.getPublicId(),
                profile == null ? "Family 用户" : profile.getNickname(),
                profile == null ? null : profile.getAvatarUrl(),
                account.getId().equals(currentUserId)
        );
    }

    @Transactional
    public UserProfile updateProfile(Long userId, UserDtos.UpdateProfileRequest req) {
        UserProfile profile = profileRepository.findByUserId(userId).orElseGet(() -> {
            UserProfile p = new UserProfile();
            p.setUserId(userId);
            return p;
        });
        profile.setNickname(req.nickname());
        profile.setAvatarUrl(req.avatarUrl());
        profile.setGender(req.gender());
        profile.setBirthday(req.birthday());
        profile.setBio(req.bio());
        profile.setFamilyRole(req.familyRole());
        if (req.themeColor() != null) profile.setThemeColor(req.themeColor());
        if (req.frameStyle() != null) profile.setFrameStyle(req.frameStyle());
        if (req.badge() != null) profile.setBadge(req.badge());
        return profileRepository.save(profile);
    }
}
