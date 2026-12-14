package com.familyspace.auth;

import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

@Service
public class EmailSenderService {
    private static final Logger log = LoggerFactory.getLogger(EmailSenderService.class);

    @Value("${app.mail.enabled:false}")
    private boolean enabled;

    @Value("${app.mail.sender-name:FamilySpace 童梦家庭空间}")
    private String senderName;

    @Value("${app.mail.providers.qq.enabled:false}")
    private boolean qqEnabled;

    @Value("${app.mail.providers.qq.host:smtp.qq.com}")
    private String qqHost;

    @Value("${app.mail.providers.qq.port:465}")
    private int qqPort;

    @Value("${app.mail.providers.qq.username:}")
    private String qqUsername;

    @Value("${app.mail.providers.qq.password:}")
    private String qqPassword;

    @Value("${app.mail.providers.qq.from:}")
    private String qqFrom;

    @Value("${app.mail.providers.netease.enabled:false}")
    private boolean neteaseEnabled;

    @Value("${app.mail.providers.netease.host:smtp.163.com}")
    private String neteaseHost;

    @Value("${app.mail.providers.netease.port:465}")
    private int neteasePort;

    @Value("${app.mail.providers.netease.username:}")
    private String neteaseUsername;

    @Value("${app.mail.providers.netease.password:}")
    private String neteasePassword;

    @Value("${app.mail.providers.netease.from:}")
    private String neteaseFrom;

    public boolean sendVerificationCode(String to, String purpose, String code, int expireMinutes) {
        if (!enabled) {
            log.warn("邮件发送未启用，验证码仅写入数据库。to={} purpose={} code={}", to, purpose, code);
            return false;
        }

        List<MailProvider> providers = new ArrayList<>();

        if (qqEnabled) {
            providers.add(new MailProvider("QQ邮箱", qqHost, qqPort, qqUsername, qqPassword, qqFrom));
        }

        if (neteaseEnabled) {
            providers.add(new MailProvider("网易邮箱", neteaseHost, neteasePort, neteaseUsername, neteasePassword, neteaseFrom));
        }

        if (providers.isEmpty()) {
            log.error("没有启用任何发件邮箱。请检查 app.mail.providers.qq / app.mail.providers.netease 配置。to={}", to);
            return false;
        }

        for (MailProvider provider : providers) {
            if (provider.invalid()) {
                log.error("{} 发件配置不完整，跳过。host={} username={}", provider.name, provider.host, provider.username);
                continue;
            }

            try {
                sendByProvider(provider, to, purpose, code, expireMinutes);
                log.info("邮箱验证码已发送成功：provider={} from={} to={} purpose={}", provider.name, provider.username, to, purpose);
                return true;
            } catch (Exception e) {
                log.error("{} 发送验证码失败，将尝试下一个发件邮箱。from={} to={} purpose={}", provider.name, provider.username, to, purpose, e);
            }
        }

        log.error("所有发件邮箱都发送失败。to={} purpose={}", to, purpose);
        return false;
    }

    private void sendByProvider(MailProvider provider, String to, String purpose, String code, int expireMinutes) throws Exception {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(provider.host);
        sender.setPort(provider.port);
        sender.setUsername(provider.username);
        sender.setPassword(provider.password);
        sender.setProtocol("smtps");
        sender.setDefaultEncoding(StandardCharsets.UTF_8.name());

        Properties props = sender.getJavaMailProperties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "true");
        props.put("mail.smtp.socketFactory.port", String.valueOf(provider.port));
        props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        props.put("mail.smtp.connectiontimeout", "15000");
        props.put("mail.smtp.timeout", "15000");
        props.put("mail.smtp.writetimeout", "15000");

        MimeMessage message = sender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());

        String realFrom = blank(provider.from) ? provider.username : provider.from;

        helper.setFrom(new InternetAddress(realFrom, senderName, StandardCharsets.UTF_8.name()));
        helper.setTo(to);
        helper.setSubject("FamilySpace 童梦家庭空间验证码");

        String body = ""
                + "您好，欢迎使用 FamilySpace 童梦家庭空间。\n\n"
                + "您的邮箱验证码是：\n\n"
                + code + "\n\n"
                + "用途：" + purpose + "\n"
                + "有效期：" + expireMinutes + " 分钟\n\n"
                + "请勿将验证码泄露给他人。\n"
                + "如果不是您本人操作，请忽略本邮件。";

        helper.setText(body, false);
        sender.send(message);
    }

    private boolean blank(String value) {
        return value == null || value.trim().isEmpty() || value.contains("你的") || value.contains("授权码");
    }

    private static class MailProvider {
        final String name;
        final String host;
        final int port;
        final String username;
        final String password;
        final String from;

        MailProvider(String name, String host, int port, String username, String password, String from) {
            this.name = name;
            this.host = host;
            this.port = port;
            this.username = username;
            this.password = password;
            this.from = from;
        }

        boolean invalid() {
            return host == null || host.isBlank()
                    || username == null || username.isBlank()
                    || password == null || password.isBlank()
                    || username.contains("你的")
                    || password.contains("授权码");
        }
    }
}
