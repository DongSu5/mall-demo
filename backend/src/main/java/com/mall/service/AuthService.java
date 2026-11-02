package com.mall.service;

import com.mall.dto.auth.LoginRequest;
import com.mall.dto.auth.RegisterRequest;
import com.mall.vo.LoginVO;
import com.mall.vo.UserVO;

public interface AuthService {

    LoginVO register(RegisterRequest request);

    LoginVO login(LoginRequest request);

    UserVO currentUser(Long userId);
}
