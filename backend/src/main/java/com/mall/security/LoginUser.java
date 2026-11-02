package com.mall.security;

import java.io.Serializable;

/**
 * 从 JWT 解析出的当前登录用户信息，作为 SecurityContext 的 principal。
 */
public record LoginUser(Long id, String username, String role) implements Serializable {
}
