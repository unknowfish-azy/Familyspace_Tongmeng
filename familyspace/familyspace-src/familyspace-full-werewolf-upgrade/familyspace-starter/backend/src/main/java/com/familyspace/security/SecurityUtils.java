package com.familyspace.security;

import com.familyspace.common.BizException;
import org.springframework.security.core.Authentication;

public class SecurityUtils {
    private SecurityUtils() {}

    public static Long currentUserId(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new BizException("未登录或登录已过期");
        }
        return Long.valueOf(authentication.getName());
    }
}
