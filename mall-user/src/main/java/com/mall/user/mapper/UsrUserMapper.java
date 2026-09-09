package com.mall.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.user.entity.UsrUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UsrUserMapper extends BaseMapper<UsrUser> {

    @Select("SELECT id FROM usr_user WHERE id = #{userId} AND is_deleted = 0 FOR UPDATE")
    Long lockById(@Param("userId") Long userId);
}
