package com.metacycle.item.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName("biz_item_image")
public class BizItemImage {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long itemId;
    private String imageUrl;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
