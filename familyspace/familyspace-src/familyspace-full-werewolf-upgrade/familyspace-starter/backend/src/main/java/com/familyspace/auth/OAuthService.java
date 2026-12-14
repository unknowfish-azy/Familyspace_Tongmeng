package com.familyspace.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class OAuthService {
    @Value("${app.oauth.wechat.client-id}")
    private String wechatClientId;
    @Value("${app.oauth.wechat.redirect-uri}")
    private String wechatRedirectUri;
    @Value("${app.oauth.qq.client-id}")
    private String qqClientId;
    @Value("${app.oauth.qq.redirect-uri}")
    private String qqRedirectUri;

    public String buildWechatLoginUrl() {
        return UriComponentsBuilder.fromUriString("https://open.weixin.qq.com/connect/qrconnect")
                .queryParam("appid", wechatClientId)
                .queryParam("redirect_uri", wechatRedirectUri)
                .queryParam("response_type", "code")
                .queryParam("scope", "snsapi_login")
                .queryParam("state", "familyspace")
                .fragment("wechat_redirect")
                .toUriString();
    }

    public String buildQqLoginUrl() {
        return UriComponentsBuilder.fromUriString("https://graph.qq.com/oauth2.0/authorize")
                .queryParam("response_type", "code")
                .queryParam("client_id", qqClientId)
                .queryParam("redirect_uri", qqRedirectUri)
                .queryParam("state", "familyspace")
                .toUriString();
    }

    // TODO：真实接入时在这里使用 code 换 access_token，再拉取 openid/用户资料，绑定 oauth_account。
}
