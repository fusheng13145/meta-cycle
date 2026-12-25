package com.metacycle.item.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("biz_item_occupancy")
public class BizItemOccupancy {

    @TableId
    private Long itemId;
    private Long orderId;
    private String orderType;
}
