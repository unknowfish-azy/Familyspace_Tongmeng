package com.familyspace.auth;

import com.familyspace.common.BizException;
import com.familyspace.security.TokenService;
import com.familyspace.user.UserAccount;
import com.familyspace.user.UserAccountRepository;
import com.familyspace.user.UserProfile;
import com.familyspace.user.UserProfileRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Random;

@Service
public class AuthService {
    private final UserAccountRepository accountRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final EmailVerificationService emailVerificationService;
    private final Random random = new Random();

    public AuthService(UserAccountRepository accountRepository,
                       UserProfileRepository profileRepository,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService,
                       EmailVerificationService emailVerificationService) {
        this.accountRepository = accountRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.emailVerificationService = emailVerificationService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest req) {
        String email = emailVerificationService.normalizeEmail(req.email());
        emailVerificationService.validateRealEmailShape(email);
        if (accountRepository.existsByEmail(email)) throw new BizException("该邮箱已绑定账号，一个邮箱只能绑定一个 ID");
        if (accountRepository.existsByEmailAndStatus(email, 0)) throw new BizException("该邮箱曾绑定违规封禁账号，不能再次注册");
        emailVerificationService.verifyAndConsume(email, "REGISTER", req.verificationCode());

        UserAccount account = new UserAccount();
        account.setPublicId(generatePublicId());
        account.setEmail(email);
        account.setEmailVerified(true);
        account.setQqAccount(null);
        account.setWechatAccount(null);
        account.setRole("USER");
        account.setStatus(1);
        account.setPasswordHash(passwordEncoder.encode(req.password()));
        account = accountRepository.save(account);

        UserProfile profile = new UserProfile();
        profile.setUserId(account.getId());
        profile.setNickname(isBlank(req.nickname()) ? "Family 用户" : req.nickname());
        profile.setFamilyRole("朋友");
        profileRepository.save(profile);

        return response(account);
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest req) {
        String accountText = normalize(req.account());
        String type = req.loginType() == null ? "AUTO" : req.loginType().trim().toUpperCase(Locale.ROOT);

        UserAccount account = switch (type) {
            case "EMAIL" -> accountRepository.findByEmail(accountText.toLowerCase(Locale.ROOT)).orElseThrow(() -> new BizException("邮箱或密码错误"));
            case "ID", "PUBLIC_ID" -> accountRepository.findByPublicId(accountText).orElseThrow(() -> new BizException("ID 或密码错误"));
            case "ADMIN" -> accountRepository.findByEmail(accountText.toLowerCase(Locale.ROOT))
                    .or(() -> accountRepository.findByPublicId(accountText))
                    .filter(a -> "ADMIN".equals(a.getRole()) || "SUPER_ADMIN".equals(a.getRole()))
                    .orElseThrow(() -> new BizException("管理员账号或密码错误"));
            default -> accountRepository.findByEmail(accountText.toLowerCase(Locale.ROOT))
                    .or(() -> accountRepository.findByPublicId(accountText))
                    .orElseThrow(() -> new BizException("账号或密码错误"));
        };

        if (!passwordEncoder.matches(req.password(), account.getPasswordHash())) throw new BizException("账号或密码错误");
        if (account.getStatus() == null || account.getStatus() != 1) {
            throw new BizException("账号已被封禁或禁用。原因：" + (account.getBanReason() == null ? "存在违规记录" : account.getBanReason()));
        }
        if (account.getPublicId() == null || account.getPublicId().isBlank()) {
            account.setPublicId(generatePublicId());
            account = accountRepository.save(account);
        }
        return response(account);
    }

    private AuthDtos.AuthResponse response(UserAccount account) {
        String token = tokenService.createToken(account.getId(), account.getEmail() == null ? account.getPublicId() : account.getEmail());
        return new AuthDtos.AuthResponse(account.getId(), account.getPublicId(), account.getEmail(), account.getRole(), account.getStatus(), token);
    }

    private String generatePublicId() {
        for (int i = 0; i < 100; i++) {
            String id = String.valueOf(100000 + random.nextInt(900000));
            if (!accountRepository.existsByPublicId(id)) return id;
        }
        throw new BizException("生成用户 ID 失败，请重试");
    }
    private String normalize(String s) { return s == null ? "" : s.trim(); }
    private boolean isBlank(String s) { return s == null || s.trim().isEmpty(); }
}
