package com.mall.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`user`")
public class User extends BaseEntity {

    private String username;
    private String password;
    private String nickname;
    private String phone;
    private String avatar;
    /** BUYER / MERCHANT / ADMIN */
    private String role;
    /** 1 正常, 0 禁用 */
    private Integer status;
}
