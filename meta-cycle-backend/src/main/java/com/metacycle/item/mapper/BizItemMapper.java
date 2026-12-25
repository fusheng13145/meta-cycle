package com.metacycle.item.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.metacycle.item.entity.BizItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BizItemMapper extends BaseMapper<BizItem> {

    @Update("UPDATE biz_item SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(Long id);

    @Select("SELECT * FROM biz_item WHERE id = #{id} FOR UPDATE")
    BizItem selectByIdForUpdate(Long id);
}
