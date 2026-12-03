package com.zmy.classbuddy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zmy.classbuddy.common.ApiException;
import com.zmy.classbuddy.service.WxLoginService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestTemplate;

import java.net.URI;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class WxLoginServiceTest {

    private final RestTemplate restTemplate = mock(RestTemplate.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String URL = "https://api.weixin.qq.com/sns/jscode2session";

    @Test
    void returns503WhenAppidOrSecretMissing() {
        WxLoginService service = new WxLoginService("", "", URL, restTemplate, objectMapper);
        ApiException exception = assertThrows(ApiException.class, () -> service.exchangeOpenid("fake-code"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
        assertTrue(exception.getMessage().contains("微信登录未配置"));
        verifyNoInteractions(restTemplate);
    }

    @Test
    void returns503WhenOnlyAppidConfigured() {
        WxLoginService service = new WxLoginService("appid", "", URL, restTemplate, objectMapper);
        ApiException exception = assertThrows(ApiException.class, () -> service.exchangeOpenid("fake-code"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
        verifyNoInteractions(restTemplate);
    }

    @Test
    void exchangesOpenidFromRealCode2SessionResponse() {
        when(restTemplate.getForObject(any(URI.class), eq(String.class)))
                .thenReturn("{\"openid\":\"OPENID_REAL\",\"session_key\":\"SESSION_KEY\"}");
        WxLoginService service = new WxLoginService("appid", "secret", URL, restTemplate, objectMapper);
        assertEquals("OPENID_REAL", service.exchangeOpenid("code-from-wx"));
    }

    @Test
    void propagatesWechatErrorResponse() {
        when(restTemplate.getForObject(any(URI.class), eq(String.class)))
                .thenReturn("{\"errcode\":40029,\"errmsg\":\"invalid code\"}");
        WxLoginService service = new WxLoginService("appid", "secret", URL, restTemplate, objectMapper);
        ApiException exception = assertThrows(ApiException.class, () -> service.exchangeOpenid("bad-code"));
        assertEquals(HttpStatus.BAD_GATEWAY, exception.getStatus());
        assertTrue(exception.getMessage().contains("40029"));
    }
}
