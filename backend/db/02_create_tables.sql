-- 팀플랜 테이블 생성 (docs/erd.md 3~4장). 삭제(DROP) 문은 넣지 않는다.
-- 이미 테이블이 있으면 오류로 멈춘다.
SET NAMES utf8mb4;
USE teamplan_dev;

CREATE TABLE users (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    name                VARCHAR(20)  NOT NULL,
    email               VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    password_hash       VARCHAR(100) NOT NULL,
    password_changed_at DATETIME(6)  NULL,
    terms_accepted_at   DATETIME(6)  NOT NULL,
    privacy_accepted_at DATETIME(6)  NOT NULL,
    created_at          DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_email (email)
) ENGINE=InnoDB;

CREATE TABLE password_reset_tokens (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    token_hash CHAR(64)    NOT NULL,
    expires_at DATETIME(6) NOT NULL,
    used_at    DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_prt_token_hash (token_hash),
    KEY idx_prt_user (user_id),
    CONSTRAINT fk_prt_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE teams (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    name           VARCHAR(30) NOT NULL,
    leader_user_id BIGINT      NOT NULL,
    invite_token   VARCHAR(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    invite_code    CHAR(8)     NOT NULL,
    created_at     DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_teams_invite_token (invite_token),
    UNIQUE KEY uk_teams_invite_code (invite_code),
    KEY idx_teams_leader (leader_user_id),
    CONSTRAINT fk_teams_leader FOREIGN KEY (leader_user_id) REFERENCES users (id) ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE memberships (
    id        BIGINT      NOT NULL AUTO_INCREMENT,
    team_id   BIGINT      NOT NULL,
    user_id   BIGINT      NOT NULL,
    joined_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_memberships_team_user (team_id, user_id),
    KEY idx_memberships_user_joined (user_id, joined_at),
    CONSTRAINT fk_memberships_team FOREIGN KEY (team_id) REFERENCES teams (id) ON DELETE CASCADE,
    CONSTRAINT fk_memberships_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE tasks (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    team_id     BIGINT        NOT NULL,
    title       VARCHAR(100)  NOT NULL,
    description VARCHAR(2000) NOT NULL DEFAULT '',
    due_date    DATE          NULL,
    status      VARCHAR(20)   NOT NULL DEFAULT 'TODO',
    created_by  BIGINT        NULL,
    created_at  DATETIME(6)   NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_tasks_id_team (id, team_id),
    KEY idx_tasks_team_status_due (team_id, status, due_date),
    KEY idx_tasks_created_by (created_by),
    CONSTRAINT fk_tasks_team FOREIGN KEY (team_id) REFERENCES teams (id) ON DELETE CASCADE,
    CONSTRAINT fk_tasks_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_tasks_status CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE'))
) ENGINE=InnoDB;

CREATE TABLE task_assignees (
    task_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    team_id BIGINT NOT NULL,
    PRIMARY KEY (task_id, user_id),
    CONSTRAINT fk_assignees_task FOREIGN KEY (task_id, team_id)
        REFERENCES tasks (id, team_id) ON DELETE CASCADE,
    CONSTRAINT fk_assignees_member FOREIGN KEY (team_id, user_id)
        REFERENCES memberships (team_id, user_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE attempt_logs (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    attempt_type VARCHAR(30)  NOT NULL,
    attempt_key  VARCHAR(255) NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_attempt_lookup (attempt_type, attempt_key, created_at)
) ENGINE=InnoDB;

CREATE TABLE login_lockouts (
    email          VARCHAR(255) NOT NULL,
    fail_count     INT          NOT NULL DEFAULT 0,
    last_failed_at DATETIME(6)  NOT NULL,
    locked_until   DATETIME(6)  NULL,
    PRIMARY KEY (email)
) ENGINE=InnoDB;

-- Spring Session JDBC 표준 스키마. 의존성을 추가할 때 jar의 schema-mysql.sql과 대조한다(erd 4.9).
CREATE TABLE SPRING_SESSION (
    PRIMARY_ID            CHAR(36)     NOT NULL,
    SESSION_ID            CHAR(36)     NOT NULL,
    CREATION_TIME         BIGINT       NOT NULL,
    LAST_ACCESS_TIME      BIGINT       NOT NULL,
    MAX_INACTIVE_INTERVAL INT          NOT NULL,
    EXPIRY_TIME           BIGINT       NOT NULL,
    PRINCIPAL_NAME        VARCHAR(100),
    CONSTRAINT SPRING_SESSION_PK PRIMARY KEY (PRIMARY_ID)
) ENGINE=InnoDB ROW_FORMAT=DYNAMIC;

CREATE UNIQUE INDEX SPRING_SESSION_IX1 ON SPRING_SESSION (SESSION_ID);
CREATE INDEX SPRING_SESSION_IX2 ON SPRING_SESSION (EXPIRY_TIME);
CREATE INDEX SPRING_SESSION_IX3 ON SPRING_SESSION (PRINCIPAL_NAME);

CREATE TABLE SPRING_SESSION_ATTRIBUTES (
    SESSION_PRIMARY_ID CHAR(36)     NOT NULL,
    ATTRIBUTE_NAME     VARCHAR(200) NOT NULL,
    ATTRIBUTE_BYTES    BLOB         NOT NULL,
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_PK PRIMARY KEY (SESSION_PRIMARY_ID, ATTRIBUTE_NAME),
    CONSTRAINT SPRING_SESSION_ATTRIBUTES_FK FOREIGN KEY (SESSION_PRIMARY_ID)
        REFERENCES SPRING_SESSION (PRIMARY_ID) ON DELETE CASCADE
) ENGINE=InnoDB ROW_FORMAT=DYNAMIC;
