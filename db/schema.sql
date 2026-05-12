-- NAS MySQL 초기 세팅 스크립트
-- (gmail_backend 컨테이너의 JPA ddl-auto=update 가 mail_log 테이블을 자동 생성하지만,
--  DB/사용자 자체는 미리 만들어 두어야 한다.)

CREATE DATABASE IF NOT EXISTS gmail_test
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

-- 172.17.0.0/16 (docker bridge) 에서 접근하는 경우를 위해 와일드카드 호스트로 권한 부여
CREATE USER IF NOT EXISTS 'gmail'@'%' IDENTIFIED BY 'changeme';
GRANT ALL PRIVILEGES ON gmail_test.* TO 'gmail'@'%';
FLUSH PRIVILEGES;

-- 참고용: Hibernate 가 자동 생성하는 테이블 구조
-- CREATE TABLE mail_log (
--     id            BIGINT       NOT NULL AUTO_INCREMENT,
--     to_address    VARCHAR(320) NOT NULL,
--     subject       VARCHAR(200) NOT NULL,
--     body          LONGTEXT     NOT NULL,
--     is_html       BIT          NOT NULL,
--     status        VARCHAR(20)  NOT NULL,
--     error_message VARCHAR(1000),
--     created_at    DATETIME(6)  NOT NULL,
--     PRIMARY KEY (id),
--     INDEX idx_mail_log_created_at (created_at),
--     INDEX idx_mail_log_to (to_address)
-- );
