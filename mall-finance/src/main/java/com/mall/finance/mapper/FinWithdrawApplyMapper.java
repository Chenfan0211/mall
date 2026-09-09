package com.mall.finance.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.mall.finance.entity.FinWithdrawApply;
import java.time.LocalDateTime;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface FinWithdrawApplyMapper extends BaseMapper<FinWithdrawApply> {

    @Select("SELECT * FROM fin_withdraw_apply WHERE id = #{id} AND is_deleted = 0 FOR UPDATE")
    FinWithdrawApply selectByIdForUpdate(@Param("id") Long id);

    @Select("SELECT * FROM fin_withdraw_apply WHERE subject_type = #{subjectType} AND subject_id = #{subjectId} "
            + "AND idempotent_key = #{idempotentKey} AND is_deleted = 0 LIMIT 1")
    FinWithdrawApply selectBySubjectAndIdempotentKey(@Param("subjectType") Long subjectType,
            @Param("subjectId") Long subjectId, @Param("idempotentKey") String idempotentKey);

    @Update("UPDATE fin_withdraw_apply SET audit_status = 40, audit_time = #{auditTime}, "
            + "audit_remark = #{auditRemark}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND audit_status = 10 AND is_deleted = 0")
    int cancelPending(@Param("id") Long id, @Param("auditTime") LocalDateTime auditTime,
            @Param("auditRemark") String auditRemark, @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE fin_withdraw_apply SET audit_status = #{targetStatus}, audit_account_id = #{auditAccountId}, "
            + "audit_time = #{auditTime}, audit_remark = #{auditRemark}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND audit_status = #{expectedStatus} AND is_deleted = 0")
    int compareAndSetAuditStatus(@Param("id") Long id, @Param("expectedStatus") Long expectedStatus,
            @Param("targetStatus") Long targetStatus, @Param("auditAccountId") Long auditAccountId,
            @Param("auditTime") LocalDateTime auditTime, @Param("auditRemark") String auditRemark,
            @Param("updateTime") LocalDateTime updateTime);

    @Update("UPDATE fin_withdraw_apply SET pay_status = #{targetStatus}, channel_pay_no = #{channelPayNo}, "
            + "pay_fail_reason = #{payFailReason}, update_time = #{updateTime} "
            + "WHERE id = #{id} AND audit_status = 20 AND pay_status = #{expectedStatus} AND is_deleted = 0")
    int compareAndSetPayStatus(@Param("id") Long id, @Param("expectedStatus") Long expectedStatus,
            @Param("targetStatus") Long targetStatus, @Param("channelPayNo") String channelPayNo,
            @Param("payFailReason") String payFailReason, @Param("updateTime") LocalDateTime updateTime);
}
