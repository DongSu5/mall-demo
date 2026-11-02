package com.mall.service;

import com.mall.common.BusinessException;
import com.mall.common.ResultCode;
import com.mall.dto.auth.LoginRequest;
import com.mall.dto.auth.RegisterRequest;
import com.mall.entity.User;
import com.mall.mapper.UserMapper;
import com.mall.security.JwtUtil;
import com.mall.service.impl.AuthServiceImpl;
import com.mall.vo.LoginVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtUtil jwtUtil;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(userMapper, passwordEncoder, jwtUtil);
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(userMapper.selectCount(any())).thenReturn(1L);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.register(new RegisterRequest("alice", "123456", "Alice")));

        assertEquals(ResultCode.USERNAME_EXISTS.getCode(), ex.getCode());
        verify(userMapper, never()).insert((User) any());
    }

    @Test
    void registerCreatesBuyerWithEncodedPasswordAndReturnsToken() {
        when(userMapper.selectCount(any())).thenReturn(0L);
        when(passwordEncoder.encode("123456")).thenReturn("HASHED");
        doAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(7L);
            return 1;
        }).when(userMapper).insert((User) any());
        when(jwtUtil.generateToken(7L, "alice", "BUYER")).thenReturn("jwt-token");

        LoginVO result = authService.register(new RegisterRequest("alice", "123456", "小艾"));

        assertEquals("jwt-token", result.token());
        assertEquals("alice", result.user().username());
        assertEquals("BUYER", result.user().role());
        verify(userMapper).insert((User) argThat((User user) ->
                "HASHED".equals(user.getPassword())
                        && "BUYER".equals(user.getRole())
                        && "小艾".equals(user.getNickname())));
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = existingUser(1);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("wrong", "HASHED")).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login(new LoginRequest("alice", "wrong")));

        assertEquals(ResultCode.LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void loginRejectsUnknownUsername() {
        when(userMapper.selectOne(any())).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login(new LoginRequest("ghost", "123456")));

        assertEquals(ResultCode.LOGIN_FAILED.getCode(), ex.getCode());
    }

    @Test
    void loginRejectsDisabledAccount() {
        User user = existingUser(0);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("123456", "HASHED")).thenReturn(true);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.login(new LoginRequest("alice", "123456")));

        assertEquals(ResultCode.ACCOUNT_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void loginReturnsTokenForValidCredentials() {
        User user = existingUser(1);
        when(userMapper.selectOne(any())).thenReturn(user);
        when(passwordEncoder.matches("123456", "HASHED")).thenReturn(true);
        when(jwtUtil.generateToken(1L, "alice", "BUYER")).thenReturn("jwt-token");

        LoginVO result = authService.login(new LoginRequest("alice", "123456"));

        assertEquals("jwt-token", result.token());
        assertEquals(1L, result.user().id());
        assertEquals("BUYER", result.user().role());
    }

    private User existingUser(int status) {
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setPassword("HASHED");
        user.setNickname("小艾");
        user.setRole("BUYER");
        user.setStatus(status);
        return user;
    }
}
