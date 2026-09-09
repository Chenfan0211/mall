package com.mall.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.finance.entity.FinAccount;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface FinAccountMapper extends BaseMapper<FinAccount> {

    @Update("UPDATE fin_account SET available_amount = available_amount - #{amount}, update_time = #{updateTime} "
            + "WHERE id = #{accountId} AND available_amount >= #{amount}")
    int decreaseAvailableAmount(@Param("accountId") Long accountId, @Param("amount") BigDecimal amount,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE fin_account SET available_amount = available_amount + #{amount}, update_time = #{updateTime} "
            + "WHERE id = #{accountId} AND status = 1")
    int increaseAvailableAmount(@Param("accountId") Long accountId, @Param("amount") BigDecimal amount,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE fin_account SET available_amount = available_amount - #{amount}, "
            + "frozen_amount = frozen_amount + #{amount}, update_time = #{updateTime} "
            + "WHERE subject_type = #{subjectType} AND subject_id = #{subjectId} AND status = 1 "
            + "AND available_amount >= #{amount} AND is_deleted = 0")
    int freezeAvailableAmount(@Param("subjectType") Long subjectType, @Param("subjectId") Long subjectId,
            @Param("amount") BigDecimal amount, @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE fin_account SET available_amount = available_amount + #{amount}, "
            + "frozen_amount = frozen_amount - #{amount}, update_time = #{updateTime} "
            + "WHERE id = #{accountId} AND frozen_amount >= #{amount} AND is_deleted = 0")
    int unfreezeAvailableAmount(@Param("accountId") Long accountId, @Param("amount") BigDecimal amount,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE fin_account SET frozen_amount = frozen_amount - #{amount}, update_time = #{updateTime} "
            + "WHERE id = #{accountId} AND frozen_amount >= #{amount} AND is_deleted = 0")
    int consumeFrozenAmount(@Param("accountId") Long accountId, @Param("amount") BigDecimal amount,
            @Param("updateTime") LocalDateTime updateTime);
}
