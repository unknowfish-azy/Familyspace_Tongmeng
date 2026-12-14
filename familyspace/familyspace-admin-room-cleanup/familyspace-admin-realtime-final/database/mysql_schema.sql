CREATE DATABASE IF NOT EXISTS familyspace DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE familyspace;

CREATE TABLE IF NOT EXISTS user_account (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    email VARCHAR(100) UNIQUE,
    password_hash VARCHAR(255),
    phone VARCHAR(30),
    status TINYINT DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS user_profile (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL UNIQUE,
    nickname VARCHAR(80),
    avatar_url VARCHAR(500),
    gender VARCHAR(20),
    birthday DATE,
    bio VARCHAR(500),
    family_role VARCHAR(30),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_profile_user FOREIGN KEY (user_id) REFERENCES user_account(id)
);

CREATE TABLE IF NOT EXISTS oauth_account (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    provider VARCHAR(20) NOT NULL,
    openid VARCHAR(100) NOT NULL,
    unionid VARCHAR(100),
    nickname VARCHAR(100),
    avatar_url VARCHAR(500),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_provider_openid(provider, openid),
    CONSTRAINT fk_oauth_user FOREIGN KEY (user_id) REFERENCES user_account(id)
);

CREATE TABLE IF NOT EXISTS friend_request (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    from_user_id BIGINT NOT NULL,
    to_user_id BIGINT NOT NULL,
    message VARCHAR(200),
    status VARCHAR(20) DEFAULT 'PENDING',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS friend_relation (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    friend_user_id BIGINT NOT NULL,
    remark VARCHAR(80),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_friend_pair(user_id, friend_user_id)
);

CREATE TABLE IF NOT EXISTS group_info (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    group_name VARCHAR(100) NOT NULL,
    avatar_url VARCHAR(500),
    announcement VARCHAR(1000),
    owner_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS group_member (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(20) DEFAULT 'MEMBER',
    joined_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_group_user(group_id, user_id)
);

CREATE TABLE IF NOT EXISTS chat_message (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    group_id BIGINT,
    from_user_id BIGINT NOT NULL,
    message_type VARCHAR(20) DEFAULT 'TEXT',
    content TEXT,
    media_url VARCHAR(500),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS post (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    content TEXT,
    visibility VARCHAR(20) DEFAULT 'FRIENDS',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS post_media (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    media_type VARCHAR(20) NOT NULL,
    url VARCHAR(500) NOT NULL,
    sort_order INT DEFAULT 0
);

CREATE TABLE IF NOT EXISTS post_comment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    parent_id BIGINT,
    content VARCHAR(1000) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS post_like (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_post_like(post_id, user_id)
);

CREATE TABLE IF NOT EXISTS game_type (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    game_code VARCHAR(50) NOT NULL UNIQUE,
    game_name VARCHAR(80) NOT NULL,
    min_players INT NOT NULL,
    max_players INT NOT NULL,
    enabled TINYINT DEFAULT 1
);

CREATE TABLE IF NOT EXISTS game_room (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    game_code VARCHAR(50) NOT NULL,
    room_name VARCHAR(100),
    max_players INT,
    current_players INT DEFAULT 0,
    status VARCHAR(20),
    bot_level VARCHAR(20),
    created_by BIGINT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS game_player (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    room_id BIGINT NOT NULL,
    user_id BIGINT,
    nickname VARCHAR(80),
    bot TINYINT DEFAULT 0,
    seat_no INT,
    score INT DEFAULT 0,
    joined_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS game_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    room_id BIGINT NOT NULL,
    user_id BIGINT,
    game_code VARCHAR(50),
    result VARCHAR(20),
    score_change INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS game_action_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    room_id BIGINT NOT NULL,
    user_id BIGINT,
    action_type VARCHAR(50),
    action_payload JSON,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS bot_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    game_code VARCHAR(50) NOT NULL,
    bot_level VARCHAR(20) NOT NULL,
    strategy_desc VARCHAR(500),
    enabled TINYINT DEFAULT 1
);

CREATE TABLE IF NOT EXISTS file_resource (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    uploader_id BIGINT NOT NULL,
    original_name VARCHAR(255),
    storage_name VARCHAR(255),
    url VARCHAR(500),
    content_type VARCHAR(100),
    size_bytes BIGINT,
    audit_status VARCHAR(20) DEFAULT 'PASS',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO game_type(game_code, game_name, min_players, max_players) VALUES
('GOMOKU', '五子棋', 2, 2),
('CHINESE_CHESS', '中国象棋', 2, 2),
('INTERNATIONAL_CHESS', '国际象棋', 2, 2),
('MAHJONG', '大众麻将', 4, 4),
('DOUDIZHU', '斗地主', 3, 3),
('ZHANDJINHUA', '炸金花', 2, 6),
('WEREWOLF', '狼人杀', 6, 12)
ON DUPLICATE KEY UPDATE game_name = VALUES(game_name);
