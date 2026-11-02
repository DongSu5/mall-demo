package com.mall.security;

import com.mall.entity.User;
import com.mall.mapper.UserMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private final JwtUtil jwtUtil = mock(JwtUtil.class);
    private final UserMapper userMapper = mock(UserMapper.class);
    private final FilterChain chain = mock(FilterChain.class);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil, userMapper);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void usesCurrentRoleFromDatabaseInsteadOfTokenRole() throws Exception {
        when(jwtUtil.parseToken("token")).thenReturn(new LoginUser(1L, "seller2", "BUYER"));
        when(userMapper.selectById(1L)).thenReturn(user(1L, "seller2", "MERCHANT", 1));

        filter.doFilterInternal(request(), new MockHttpServletResponse(), chain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        LoginUser loginUser = (LoginUser) authentication.getPrincipal();
        assertThat(loginUser.role()).isEqualTo("MERCHANT");
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactly("ROLE_MERCHANT");
        verify(chain).doFilter(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsTokenWhenUserHasBeenDisabled() throws Exception {
        when(jwtUtil.parseToken("token")).thenReturn(new LoginUser(1L, "buyer1", "BUYER"));
        when(userMapper.selectById(1L)).thenReturn(user(1L, "buyer1", "BUYER", 0));

        filter.doFilterInternal(request(), new MockHttpServletResponse(), chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain).doFilter(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token");
        return request;
    }

    private User user(Long id, String username, String role, int status) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setRole(role);
        user.setStatus(status);
        return user;
    }
}
