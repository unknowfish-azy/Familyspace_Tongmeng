package com.familyspace.admin;

import com.familyspace.common.BizException;
import com.familyspace.user.UserAccount;
import com.familyspace.user.UserAccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

@Service
public class AdminService {
    private final UserAccountRepository accountRepository;
    private final AdminAppealRepository appealRepository;
    private final PasswordEncoder passwordEncoder;
    private final Random random = new Random();

    public AdminService(UserAccountRepository accountRepository, AdminAppealRepository appealRepository, PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.appealRepository = appealRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<AdminDtos.UserAdminView> users(Long operatorId) {
        requireAdmin(operatorId);
        return accountRepository.findTop100ByOrderByCreatedAtDesc().stream().map(this::view).toList();
    }

    @Transactional
    public AdminDtos.UserAdminView assignAdmin(Long operatorId, AdminDtos.AssignAdminRequest req) {
        requireSuperAdmin(operatorId);
        String email = normalizeEmail(req.email());
        UserAccount account = accountRepository.findByEmail(email).orElseGet(UserAccount::new);
        if (account.getId() == null) {
            account.setEmail(email);
            account.setEmailVerified(true);
            account.setPublicId(req.publicId() == null || req.publicId().isBlank() ? generatePublicId() : req.publicId().trim());
        }
        account.setRole("ADMIN");
        account.setStatus(1);
        if (req.password() != null && req.password().length() >= 6) account.setPasswordHash(passwordEncoder.encode(req.password()));
        return view(accountRepository.save(account));
    }

    @Transactional
    public AdminDtos.UserAdminView revokeAdmin(Long operatorId, String publicId) {
        requireSuperAdmin(operatorId);
        UserAccount target = byPublicId(publicId);
        if ("SUPER_ADMIN".equals(target.getRole())) throw new BizException("不能撤回终极管理员");
        target.setRole("USER");
        target.setPasswordHash(passwordEncoder.encode("ResetBySuperAdmin" + System.currentTimeMillis()));
        return view(accountRepository.save(target));
    }

    @Transactional
    public AdminDtos.UserAdminView ban(Long operatorId, AdminDtos.BanRequest req) {
        requireAdmin(operatorId);
        UserAccount target = byPublicId(req.publicId());
        if ("SUPER_ADMIN".equals(target.getRole())) throw new BizException("不能封禁终极管理员");
        target.setStatus(0); target.setBannedAt(LocalDateTime.now());
        target.setBanReason(req.reason() == null || req.reason().isBlank() ? "违规封禁" : req.reason());
        return view(accountRepository.save(target));
    }

    @Transactional
    public AdminDtos.UserAdminView unban(Long operatorId, String publicId) {
        requireAdmin(operatorId);
        UserAccount target = byPublicId(publicId);
        target.setStatus(1); target.setBanReason(null); target.setBannedAt(null);
        return view(accountRepository.save(target));
    }

    @Transactional
    public AdminDtos.UserAdminView mute(Long operatorId, AdminDtos.MuteRequest req) {
        requireAdmin(operatorId);
        UserAccount target = byPublicId(req.publicId());
        int minutes = req.minutes() == null ? 60 : Math.max(1, Math.min(43200, req.minutes()));
        target.setMutedUntil(LocalDateTime.now().plusMinutes(minutes));
        return view(accountRepository.save(target));
    }

    @Transactional
    public AdminAppeal submitAppeal(Long userId, AdminDtos.AppealRequest req) {
        UserAccount user = accountRepository.findById(userId).orElseThrow(() -> new BizException("用户不存在"));
        AdminAppeal appeal = new AdminAppeal();
        appeal.setUserId(userId); appeal.setPublicId(user.getPublicId()); appeal.setEmail(user.getEmail());
        appeal.setReason(req.reason()); appeal.setStatus("PENDING");
        return appealRepository.save(appeal);
    }

    public List<AdminAppeal> appeals(Long operatorId) { requireAdmin(operatorId); return appealRepository.findTop100ByOrderByCreatedAtDesc(); }

    @Transactional
    public AdminAppeal handleAppeal(Long operatorId, Long appealId, AdminDtos.AppealHandleRequest req) {
        requireAdmin(operatorId);
        AdminAppeal appeal = appealRepository.findById(appealId).orElseThrow(() -> new BizException("申诉不存在"));
        String status = req.status() == null ? "REPLIED" : req.status().trim().toUpperCase();
        appeal.setStatus(status); appeal.setReply(req.reply()); appeal.setHandledBy(operatorId); appeal.setHandledAt(LocalDateTime.now());
        if ("APPROVED".equals(status) && appeal.getPublicId() != null) {
            UserAccount target = byPublicId(appeal.getPublicId());
            target.setStatus(1); target.setBanReason(null); target.setBannedAt(null);
            accountRepository.save(target);
        }
        return appealRepository.save(appeal);
    }

    @Transactional
    public void changePassword(Long userId, AdminDtos.ChangePasswordRequest req) {
        UserAccount user = accountRepository.findById(userId).orElseThrow(() -> new BizException("用户不存在"));
        if (!passwordEncoder.matches(req.oldPassword(), user.getPasswordHash())) throw new BizException("旧密码错误");
        if (req.newPassword() == null || req.newPassword().length() < 6) throw new BizException("新密码至少 6 位");
        if (!req.newPassword().equals(req.confirmPassword())) throw new BizException("两次新密码不一致");
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        accountRepository.save(user);
    }

    public AdminDtos.AiChatResponse aiReply(Long userId, AdminDtos.AiChatRequest req) {
        String scene = req.scene() == null ? "general" : req.scene();
        String msg = req.message() == null ? "" : req.message();
        String reply = switch (scene) {
            case "werewolf" -> "AI助手：先听票型和发言闭环，狼人夜晚可用快捷术语：冲票、倒钩、悍跳、抗推。当前建议围绕：" + msg;
            case "mahjong" -> "AI助手：麻将建议先看安全张、听牌效率和剩余牌山。快捷交流：碰/杠/胡/过/等等。";
            case "gomoku" -> "AI助手：优先检查对方最后一手周围八格，防冲四、堵活三，再找自己成五点。";
            default -> "AI助手：我可以陪聊、解释规则、给游戏策略，也可以在群聊中提供轻量情绪价值。";
        };
        return new AdminDtos.AiChatResponse("LOCAL_RULE_AI，已预留 DeepSeek/豆包接入配置", reply);
    }

    private UserAccount requireAdmin(Long id) {
        UserAccount u = accountRepository.findById(id).orElseThrow(() -> new BizException("未登录"));
        if (!"ADMIN".equals(u.getRole()) && !"SUPER_ADMIN".equals(u.getRole())) throw new BizException("需要管理员权限");
        return u;
    }
    private UserAccount requireSuperAdmin(Long id) {
        UserAccount u = requireAdmin(id);
        if (!"SUPER_ADMIN".equals(u.getRole())) throw new BizException("需要终极管理员权限");
        return u;
    }
    private UserAccount byPublicId(String publicId) { return accountRepository.findByPublicId(publicId).orElseThrow(() -> new BizException("用户 ID 不存在")); }
    private AdminDtos.UserAdminView view(UserAccount u) { return new AdminDtos.UserAdminView(u.getId(), u.getPublicId(), u.getEmail(), u.getRole(), u.getStatus(), u.getBanReason(), u.getMutedUntil(), u.getCreatedAt()); }
    private String normalizeEmail(String e){ return e == null ? "" : e.trim().toLowerCase(); }
    private String generatePublicId() {
        for (int i=0;i<100;i++){ String id=String.valueOf(100000+random.nextInt(900000)); if(!accountRepository.existsByPublicId(id)) return id; }
        throw new BizException("生成 ID 失败");
    }

}
