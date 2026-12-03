package com.zmy.classbuddy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// 认证完全由 JWT 过滤器承担，禁用 Boot 默认生成的随机密码用户
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class ClassBuddyApplication {

    public static void main(String[] args) {
        SpringApplication.run(ClassBuddyApplication.class, args);
    }
}
