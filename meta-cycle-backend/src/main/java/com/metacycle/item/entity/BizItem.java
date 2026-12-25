package com.metacycle.item.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@TableName("biz_item")
public class BizItem {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ownerId;
    private Long categoryId;
    private String title;
    private String description;
    private ConditionLevel conditionLevel;
    private String campus;
    private String pickupLocation;
    private Boolean saleEnabled;
    private BigDecimal salePrice;
    private Boolean rentEnabled;
    private BigDecimal dailyRent;
    private BigDecimal depositAmount;
    private ItemStatus status;
    @Version
    private Integer version;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
