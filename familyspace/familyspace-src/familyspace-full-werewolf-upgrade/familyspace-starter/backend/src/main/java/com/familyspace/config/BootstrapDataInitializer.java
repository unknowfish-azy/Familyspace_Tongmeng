package com.familyspace.config;

import com.familyspace.user.UserAccount;
import com.familyspace.user.UserAccountRepository;
import com.familyspace.user.UserProfile;
import com.familyspace.user.UserProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class BootstrapDataInitializer implements CommandLineRunner {
    private final UserAccountRepository accountRepository;
    private final UserProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.upload.dir:D:/familyspace-data/uploads}")
    private String uploadDir;

    @Value("${app.data.db-dir:D:/familyspace-data/db}")
    private String dbDir;

    @Value("${app.data.backup-dir:D:/familyspace-data/backup}")
    private String backupDir;

    @Value("${app.admin.enabled:true}")
    private boolean adminEnabled;

    @Value("${app.admin.email:admin@familyspace.local}")
    private String adminEmail;

    @Value("${app.admin.password:Admin123456}")
    private String adminPassword;

    @Value("${app.admin.public-id:000001}")
    private String adminPublicId;

    @Value("${app.admin.nickname:FamilySpace管理员}")
    private String adminNickname;

    public BootstrapDataInitializer(UserAccountRepository accountRepository,
                                    UserProfileRepository profileRepository,
                                    PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        Files.createDirectories(Path.of(dbDir));
        Files.createDirectories(Path.of(uploadDir));
        Files.createDirectories(Path.of(backupDir));
        if (adminEnabled) ensureAdminAccount();
    }

    private void ensureAdminAccount() {
        UserAccount account = accountRepository.findByEmail(adminEmail).orElse(null);
        if (account == null) {
            account = new UserAccount();
            account.setEmail(adminEmail);
            account.setPublicId(nextAvailablePublicId(adminPublicId));
            account.setPasswordHash(passwordEncoder.encode(adminPassword));
            account.setStatus(1);
            account.setRole("SUPER_ADMIN");
            account.setEmailVerified(true);
            account = accountRepository.save(account);
        } else {
            if (account.getPublicId() == null || account.getPublicId().isBlank()) {
                account.setPublicId(nextAvailablePublicId(adminPublicId));
            }
            account.setRole("SUPER_ADMIN");
            account.setStatus(1);
            account.setEmailVerified(true);
            account = accountRepository.save(account);
        }

        if (profileRepository.findByUserId(account.getId()).isEmpty()) {
            UserProfile profile = new UserProfile();
            profile.setUserId(account.getId());
            profile.setNickname(adminNickname);
            profile.setFamilyRole("管理员");
            profileRepository.save(profile);
        }
    }

    private String nextAvailablePublicId(String preferred) {
        String id = preferred == null || preferred.isBlank() ? "000001" : preferred.trim();
        if (!accountRepository.existsByPublicId(id)) return id;
        for (int i = 1; i <= 999999; i++) {
            String candidate = String.format("%06d", i);
            if (!accountRepository.existsByPublicId(candidate)) return candidate;
        }
        return null;
    }
}
