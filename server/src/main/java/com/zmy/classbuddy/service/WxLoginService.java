package com.zmy.classbuddy.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zmy.classbuddy.common.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

/** 微信 code2session：未配置 appid/secret 时明确返回 503，绝不伪造登录成功。 */
@Service
public class WxLoginService {

    private static final Logger log = LoggerFactory.getLogger(WxLoginService.class);

    private final String appid;
    private final String secret;
    private final String code2SessionUrl;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public WxLoginService(@Value("${wx.appid:}") String appid,
                          @Value("${wx.secret:}") String secret,
                          @Value("${wx.code2session-url:https://api.weixin.qq.com/sns/jscode2session}") String code2SessionUrl,
                          RestTemplate wxRestTemplate,
                          ObjectMapper objectMapper) {
        this.appid = appid;
        this.secret = secret;
        this.code2SessionUrl = code2SessionUrl;
        this.restTemplate = wxRestTemplate;
        this.objectMapper = objectMapper;
    }

    public String exchangeOpenid(String code) {
        if (!StringUtils.hasText(appid) || !StringUtils.hasText(secret)) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "微信登录未配置：wx.appid / wx.secret 为空，请通过 WX_APPID / WX_SECRET 环境变量或配置文件注入；"
                            + "dev 环境可使用 /api/auth/dev-login。未配置时不会伪造登录结果。");
        }
        URI uri = UriComponentsBuilder.fromUriString(code2SessionUrl)
                .queryParam("appid", appid)
                .queryParam("secret", secret)
                .queryParam("js_code", code)
                .queryParam("grant_type", "authorization_code")
                .build()
                .encode()
                .toUri();

        String body;
        try {
            body = restTemplate.getForObject(uri, String.class);
        } catch (RestClientException e) {
            log.warn("微信 code2session 调用失败", e);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "微信 code2session 调用失败：" + e.getMessage());
        }
        if (!StringUtils.hasText(body)) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "微信 code2session 返回为空");
        }

        JsonNode node;
        try {
            node = objectMapper.readTree(body);
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "微信 code2session 响应解析失败");
        }
        if (node == null || !node.isObject()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "微信 code2session 响应格式非法");
        }
        if (node.hasNonNull("errcode") && node.get("errcode").asInt() != 0) {
            String errmsg = node.path("errmsg").asText("");
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "微信 code2session 返回错误：" + node.get("errcode").asInt() + " " + errmsg);
        }
        String openid = node.path("openid").asText(null);
        if (!StringUtils.hasText(openid)) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "微信 code2session 未返回 openid，无法完成登录");
        }
        return openid;
    }
}
