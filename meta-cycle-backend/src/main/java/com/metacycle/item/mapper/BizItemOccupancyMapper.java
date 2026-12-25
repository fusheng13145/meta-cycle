package com.metacycle.item.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.metacycle.item.entity.BizItemOccupancy;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface BizItemOccupancyMapper extends BaseMapper<BizItemOccupancy> {

    @Delete("DELETE FROM biz_item_occupancy WHERE item_id = #{itemId} AND order_id = #{orderId}")
    int deleteOccupancy(@Param("itemId") Long itemId, @Param("orderId") Long orderId);
}
