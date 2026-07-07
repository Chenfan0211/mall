-- item4 产地：prd_product 增加产地字段并回填（按 id 分布多个真实产地）
ALTER TABLE prd_product
  ADD COLUMN origin_place VARCHAR(64) DEFAULT NULL COMMENT '产地';
UPDATE prd_product
  SET origin_place = ELT(1 + (id MOD 6), '海南', '山东', '云南', '四川', '广西', '陕西')
  WHERE origin_place IS NULL;

-- item5 会员等级：usr_user 增加会员等级并回填测试用户
ALTER TABLE usr_user
  ADD COLUMN member_level BIGINT NOT NULL DEFAULT 0 COMMENT '会员等级 0普通 1鲜选会员 2鲜选VIP';
UPDATE usr_user SET member_level = 1 WHERE id = 740001;
