-- 날의 편지 테이블 생성 SQL (MySQL 8.4)
-- 어느 DB에 만들지는 실행하는 쪽이 정함. 이 파일에는 테이블만 둠.
--   진짜 DB: CREATE DATABASE IF NOT EXISTS day_letter CHARACTER SET utf8mb4; USE day_letter; 후 이 파일 실행
--   테스트 DB: 테스트가 day_letter_test에 자동으로 실행
-- 여러 번 실행해도 기존 테이블과 데이터는 그대로 남아요.

-- 회원 (소셜 로그인만 사용)
CREATE TABLE IF NOT EXISTS users (
  id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
  email                 VARCHAR(255),                   -- 소셜이 주면 저장. 소셜 계정마다 따로 가입이라 중복 가능
  birth_date            DATE NOT NULL,
  birth_date_changed_at DATETIME,                       -- 생년월일 마지막 수정 시각 (1년에 1번)
  coin_balance          INT NOT NULL DEFAULT 0,
  ad_free          BOOLEAN NOT NULL DEFAULT FALSE, -- 광고 제거 구매 여부
  diary_alarm_time TIME,                           -- 일기 알림 시간
  created_at       DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  deleted_at       DATETIME,                       -- 탈퇴 신청 시각 (30일 유예)
  CHECK (coin_balance >= 0)
);

-- 구글·카카오·애플 연결
CREATE TABLE IF NOT EXISTS social_accounts (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT NOT NULL,
  provider     VARCHAR(10) NOT NULL,               -- GOOGLE, KAKAO, APPLE
  provider_uid VARCHAR(255) NOT NULL,
  UNIQUE (provider, provider_uid),
  CHECK (provider IN ('GOOGLE', 'KAKAO', 'APPLE')),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 로그인 유지 토큰 (계정당 1개 = 한 기기만 로그인)
CREATE TABLE IF NOT EXISTS refresh_tokens (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT NOT NULL UNIQUE,
  token_hash CHAR(64) NOT NULL UNIQUE,              -- SHA-256 해시 (원문은 저장 안 함)
  expires_at DATETIME NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 알림 보낼 폰 (계정당 1개)
CREATE TABLE IF NOT EXISTS device_tokens (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL UNIQUE,
  token   VARCHAR(512) NOT NULL UNIQUE,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 랜덤 질문
CREATE TABLE IF NOT EXISTS questions (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  content VARCHAR(255) NOT NULL,
  active  BOOLEAN NOT NULL DEFAULT TRUE
);

-- 그날 받은 질문
CREATE TABLE IF NOT EXISTS daily_questions (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id       BIGINT NOT NULL,
  question_date DATE NOT NULL,
  question_id   BIGINT NOT NULL,
  UNIQUE (user_id, question_date),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (question_id) REFERENCES questions(id)
);

-- 일기 (하루 한 개)
CREATE TABLE IF NOT EXISTS diaries (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id       BIGINT NOT NULL,
  diary_date    DATE NOT NULL,                     -- 새벽 4시 기준, 서버가 계산
  question_text VARCHAR(255) NOT NULL,             -- 질문 문장을 그대로 저장
  content       TEXT NOT NULL,
  mood          VARCHAR(10) NOT NULL,              -- SUNNY 해짱짱, FAIR 해, CLOUDY 구름많음, RAINY 비, STORM 번개
  created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE (user_id, diary_date),
  CHECK (mood IN ('SUNNY', 'FAIR', 'CLOUDY', 'RAINY', 'STORM')),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 편지 (일기를 지우면 같이 삭제)
CREATE TABLE IF NOT EXISTS letters (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT NOT NULL,
  diary_id    BIGINT NOT NULL,
  type        VARCHAR(10) NOT NULL,                -- DIRECT 직접, BIRTHDAY 생일
  arrive_date DATE NOT NULL,                       -- 7일 만료도 이 날짜로 계산
  read_at     DATETIME,
  rejected_at DATETIME,
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (diary_id, type, arrive_date),
  INDEX (user_id, arrive_date),
  CHECK (type IN ('DIRECT', 'BIRTHDAY')),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (diary_id) REFERENCES diaries(id) ON DELETE CASCADE
);

-- 다꾸 조각
CREATE TABLE IF NOT EXISTS deco_items (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT NOT NULL,
  deco_date  DATE NOT NULL,                        -- 일기가 없어도 꾸밀 수 있음
  type       VARCHAR(10) NOT NULL,                 -- EMOJI, PHOTO, TEXT
  content    VARCHAR(255) NOT NULL,                -- 임티 / 사진 파일 이름 / 글
  font       VARCHAR(30),                          -- 텍스트만
  color      VARCHAR(9),                           -- 텍스트만
  pos_x      FLOAT NOT NULL,
  pos_y      FLOAT NOT NULL,
  width      FLOAT NOT NULL,
  height     FLOAT NOT NULL,
  rotation   FLOAT NOT NULL DEFAULT 0,
  z_index    INT NOT NULL DEFAULT 0,               -- 겹치는 순서
  INDEX (user_id, deco_date),
  CHECK (type IN ('EMOJI', 'PHOTO', 'TEXT')),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 코인 적립·사용
CREATE TABLE IF NOT EXISTS coin_history (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT NOT NULL,
  amount     INT NOT NULL,                         -- 적립은 +, 사용은 -
  reason     VARCHAR(20) NOT NULL,                 -- ATTENDANCE, DIARY, PURCHASE, PHOTO, THEME
  ref_date   DATE,                                 -- 출석·일기만 입력, 나머지는 비움
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE (user_id, reason, ref_date),              -- 출석·일기 코인은 하루 한 번
  CHECK (reason NOT IN ('ATTENDANCE', 'DIARY') OR ref_date IS NOT NULL),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 결제 내역 (탈퇴해도 기록은 남김)
CREATE TABLE IF NOT EXISTS purchases (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id        BIGINT,
  product_id     VARCHAR(100) NOT NULL,
  purchase_token VARCHAR(512) NOT NULL UNIQUE,     -- 같은 결제는 한 번만 처리
  created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

-- 테마
CREATE TABLE IF NOT EXISTS themes (
  id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  name  VARCHAR(50) NOT NULL,
  price INT NOT NULL                               -- 코인 (가격은 나중에 결정)
);

-- 보유 테마
CREATE TABLE IF NOT EXISTS user_themes (
  user_id  BIGINT NOT NULL,
  theme_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, theme_id),
  FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  FOREIGN KEY (theme_id) REFERENCES themes(id)
);
