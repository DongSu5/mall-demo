package com.mall.constants;

public final class StoreStatus {

    /** 待审核 */
    public static final String PENDING = "PENDING";
    /** 正常营业 */
    public static final String ACTIVE = "ACTIVE";
    /** 审核驳回 */
    public static final String REJECTED = "REJECTED";
    /** 已封禁 */
    public static final String BANNED = "BANNED";

    private StoreStatus() {
    }
}
