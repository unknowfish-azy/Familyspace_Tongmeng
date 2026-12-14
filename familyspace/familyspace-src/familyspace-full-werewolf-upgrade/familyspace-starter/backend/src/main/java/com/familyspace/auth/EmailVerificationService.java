package com.familyspace.auth;

import com.familyspace.common.BizException;
import com.familyspace.user.UserAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class EmailVerificationService {
    private static final Logger log = LoggerFactory.getLogger(EmailVerificationService.class);
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Set<String> BLOCKED_DOMAINS = Set.of("mailinator.com", "10minutemail.com", "tempmail.com", "guerrillamail.com", "yopmail.com");
    private final EmailVerificationCodeRepository repository;
    private final UserAccountRepository accountRepository;
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private EmailSenderService emailSenderService;
    private final Random random = new Random();

    @Value("${app.mail.dev-return-code:false}")
    private boolean devReturnCode;
    @Value("${app.mail.code-expire-minutes:10}")
    private int expireMinutes;

    public EmailVerificationService(EmailVerificationCodeRepository repository, UserAccountRepository accountRepository) {
        this.repository = repository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public AuthDtos.VerificationCodeResponse requestCode(AuthDtos.VerificationCodeRequest req, HttpServletRequest servletRequest) {
        String email = normalizeEmail(req.email());
        validateRealEmailShape(email);
        String purpose = normalizePurpose(req.purpose());
        if ("REGISTER".equals(purpose)) {
            if (accountRepository.existsByEmail(email)) throw new BizException("该邮箱已绑定账号，一个邮箱只能绑定一个 ID");
            if (accountRepository.existsByEmailAndStatus(email, 0)) throw new BizException("该邮箱曾绑定违规封禁账号，不能再次注册");
        }
        long recent = repository.countByEmailAndCreatedAtAfter(email, LocalDateTime.now().minusMinutes(1));
        if (recent >= 1) throw new BizException("验证码发送过于频繁，请 1 分钟后再试");
        String code = String.valueOf(100000 + random.nextInt(900000));
        EmailVerificationCode evc = new EmailVerificationCode();
        evc.setEmail(email); evc.setCode(code); evc.setPurpose(purpose);
        evc.setExpiresAt(LocalDateTime.now().plusMinutes(expireMinutes));
        evc.setRequestIp(clientIp(servletRequest));
        evc.setDeviceHint(servletRequest == null ? "" : servletRequest.getHeader("User-Agent"));
        repository.save(evc);

        boolean mailSent = emailSenderService != null && emailSenderService.sendVerificationCode(email, purpose, code, expireMinutes);
        if (!mailSent) {
            log.warn("FamilySpace 邮箱验证码未实际发送，仅已写入数据库：email={} purpose={} code={} expires={}。请检查 SMTP 配置。", email, purpose, code, evc.getExpiresAt());
        }

        return new AuthDtos.VerificationCodeResponse(
                email,
                mailSent ? "验证码已发送，请查收邮箱。" : "验证码已生成，但邮件发送失败。请联系管理员检查 SMTP 配置。",
                expireMinutes,
                devReturnCode ? code : null
        );
    }

    @Transactional
    public void verifyAndConsume(String emailRaw, String purposeRaw, String codeRaw) {
        String email = normalizeEmail(emailRaw);
        String purpose = normalizePurpose(purposeRaw);
        String code = codeRaw == null ? "" : codeRaw.trim();
        EmailVerificationCode evc = repository.findFirstByEmailAndPurposeAndUsedAtIsNullOrderByIdDesc(email, purpose)
                .orElseThrow(() -> new BizException("请先获取邮箱验证码"));
        if (evc.getExpiresAt().isBefore(LocalDateTime.now())) throw new BizException("验证码已过期，请重新获取");
        if (!evc.getCode().equals(code)) throw new BizException("验证码错误");
        evc.setUsedAt(LocalDateTime.now());
        repository.save(evc);
    }

    public String normalizeEmail(String emailRaw) { return emailRaw == null ? "" : emailRaw.trim().toLowerCase(Locale.ROOT); }
    public void validateRealEmailShape(String email) {
        if (!EMAIL_PATTERN.matcher(email).matches()) throw new BizException("请填写真实邮箱地址，例如 QQ、网易、谷歌等邮箱");
        String domain = email.substring(email.indexOf('@') + 1);
        if (BLOCKED_DOMAINS.contains(domain)) throw new BizException("不支持临时邮箱注册，请使用长期可验证邮箱");
    }
    private String normalizePurpose(String p) { return p == null || p.isBlank() ? "REGISTER" : p.trim().toUpperCase(Locale.ROOT); }
    private String clientIp(HttpServletRequest req) {
        if (req == null) return "";
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        return req.getRemoteAddr();
    }
}
