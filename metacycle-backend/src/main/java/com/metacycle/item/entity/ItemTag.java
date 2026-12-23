package com.metacycle.item.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@TableName("item_tag")
public class ItemTag {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
}
