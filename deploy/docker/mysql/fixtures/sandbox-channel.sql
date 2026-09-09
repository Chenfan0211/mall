-- Sandbox 白名单 buyer-a 只绑定预置 C 端账号对应用户；生产初始化和升级均不得加载本文件。
INSERT INTO usr_wechat_identity
(id, app_id, open_id, user_id, union_id, create_time, update_time, is_deleted)
SELECT 740020, 'sandbox-mini-app', 'sandbox:ACC_TEST_USER_H5', 740001, NULL, NOW(), NOW(), 0
WHERE EXISTS (
  SELECT 1 FROM sys_account
  WHERE account_no='ACC_TEST_USER_H5' AND subject_type=6 AND subject_id=740001
    AND login_portal_code='user-h5' AND status=1 AND is_deleted=0
)
ON DUPLICATE KEY UPDATE user_id=VALUES(user_id), update_time=NOW(), is_deleted=0;
