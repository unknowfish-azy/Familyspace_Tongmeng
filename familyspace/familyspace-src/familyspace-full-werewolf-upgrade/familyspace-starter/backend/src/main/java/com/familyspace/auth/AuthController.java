package com.familyspace.auth;

import com.familyspace.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;
    private final EmailVerificationService emailVerificationService;

    public AuthController(AuthService authService, EmailVerificationService emailVerificationService) {
        this.authService = authService;
        this.emailVerificationService = emailVerificationService;
    }

    @PostMapping({"/email/code", "/verification-code/request"})
    public ApiResponse<AuthDtos.VerificationCodeResponse> requestEmailCode(@Valid @RequestBody AuthDtos.VerificationCodeRequest req, HttpServletRequest servletRequest) {
        return ApiResponse.ok("验证码已发送", emailVerificationService.requestCode(req, servletRequest));
    }

    @PostMapping({"/email/register", "/account/register"})
    public ApiResponse<AuthDtos.AuthResponse> register(@Valid @RequestBody AuthDtos.RegisterRequest req) {
        return ApiResponse.ok("注册成功，系统已生成唯一玩家 ID", authService.register(req));
    }

    @PostMapping({"/email/login", "/account/login", "/admin/login"})
    public ApiResponse<AuthDtos.AuthResponse> login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        return ApiResponse.ok("登录成功", authService.login(req));
    }

    @PostMapping({"/qq/mock-login", "/wechat/mock-login"})
    public ApiResponse<Void> disabledOauth() {
        return ApiResponse.fail("已删除 QQ/微信注册入口。请使用真实邮箱验证码注册，防止恶意刷小号。管理员可用邮箱/ID+密码登录。 ");
    }
}
