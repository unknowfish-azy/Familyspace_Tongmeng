package com.familyspace.ai;

import com.familyspace.common.BizException;
import com.familyspace.user.UserAccount;
import com.familyspace.user.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class AiPolicyService {
    private final UserAccountRepository userAccountRepository;
    private final AiRequestLogRepository logRepository;

    @Value("${app.ai.limits.user-daily:50}")
    private long userDailyLimit;
    @Value("${app.ai.limits.admin-daily:200}")
    private long adminDailyLimit;
    @Value("${app.ai.limits.super-admin-daily:10000}")
    private long superAdminDailyLimit;

    public AiPolicyService(UserAccountRepository userAccountRepository, AiRequestLogRepository logRepository) {
        this.userAccountRepository = userAccountRepository;
        this.logRepository = logRepository;
    }

    public UserAccount requireEnabledUser(Long userId) {
        UserAccount user = userAccountRepository.findById(userId).orElseThrow(() -> new BizException("用户不存在"));
        if (user.getStatus() == null || user.getStatus() != 1) throw new BizException("账号已被封禁，不能使用小梦 AI 助手");
        return user;
    }

    public long dailyLimit(UserAccount user) {
        String role = user.getRole() == null ? "USER" : user.getRole();
        if ("SUPER_ADMIN".equals(role)) return superAdminDailyLimit;
        if ("ADMIN".equals(role)) return adminDailyLimit;
        return userDailyLimit;
    }

    public long usedToday(Long userId) {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        return logRepository.countByUserIdAndCreatedAtAfter(userId, start);
    }

    public int remainingToday(UserAccount user) {
        long remain = Math.max(0, dailyLimit(user) - usedToday(user.getId()));
        return remain > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) remain;
    }

    public void checkLimit(UserAccount user) {
        long limit = dailyLimit(user);
        if (usedToday(user.getId()) >= limit) {
            throw new BizException("今日小梦 AI 次数已用完，请明天再试或联系管理员调整额度");
        }
    }

    public void record(UserAccount user, String scene, String provider, String prompt) {
        AiRequestLog log = new AiRequestLog();
        log.setUserId(user.getId());
        log.setRole(user.getRole());
        log.setScene(scene == null ? "chat" : scene);
        log.setProvider(provider == null ? "LOCAL_RULE_AI" : provider);
        log.setPromptPreview(prompt == null ? "" : prompt.substring(0, Math.min(480, prompt.length())));
        logRepository.save(log);
    }
}
