package com.mall.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.entity.CartItem;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CartItemMapper extends BaseMapper<CartItem> {

    /**
     * 购物车是临时数据，直接物理删除，避免逻辑删除与 uk_user_sku 唯一索引冲突。
     */
    @Delete("DELETE FROM cart_item WHERE id = #{id}")
    int physicalDeleteById(@Param("id") Long id);

    @Delete("<script>DELETE FROM cart_item WHERE id IN "
            + "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int physicalDeleteBatch(@Param("ids") List<Long> ids);

    @Delete("<script>DELETE FROM cart_item WHERE sku_id IN "
            + "<foreach collection='skuIds' item='skuId' open='(' separator=',' close=')'>#{skuId}</foreach></script>")
    int physicalDeleteBySkuIds(@Param("skuIds") List<Long> skuIds);

    /**
     * 清理历史遗留的逻辑删除记录（老版本删除购物车时写入的 deleted=1 行）。
     */
    @Delete("DELETE FROM cart_item WHERE user_id = #{userId} AND sku_id = #{skuId} AND deleted = 1")
    int purgeDeleted(@Param("userId") Long userId, @Param("skuId") Long skuId);
}
