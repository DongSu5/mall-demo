package com.mall.service;

import com.mall.common.PageResult;
import com.mall.vo.UserVO;

public interface UserService {

    PageResult<UserVO> adminList(String keyword, String role, long current, long size);

    void updateStatus(Long userId, Integer status, Long operatorId);
}
