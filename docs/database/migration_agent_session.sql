-- Agent 会话存储表（按 userId 隔离，agent-service 使用）
-- 执行：mysql -u root -p mall < docs/database/migration_agent_session.sql
CREATE TABLE IF NOT EXISTS agent_session (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL COMMENT '用户ID（对应 JWT sub）',
    session_id VARCHAR(64) NOT NULL COMMENT '会话ID（uuid）',
    role VARCHAR(16) NOT NULL COMMENT '消息角色：user / assistant',
    content MEDIUMTEXT NOT NULL COMMENT '消息内容',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_user_session (user_id, session_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
