-- 테스트 DB(day_letter_test)를 매번 최신 스키마로 다시 만들기 위해 테이블을 모두 지움.
-- db/schema.sql에 테이블을 추가하면 여기에도 한 줄 추가.
SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS social_accounts;
DROP TABLE IF EXISTS refresh_tokens;
DROP TABLE IF EXISTS device_tokens;
DROP TABLE IF EXISTS questions;
DROP TABLE IF EXISTS daily_questions;
DROP TABLE IF EXISTS diaries;
DROP TABLE IF EXISTS letters;
DROP TABLE IF EXISTS deco_items;
DROP TABLE IF EXISTS coin_history;
DROP TABLE IF EXISTS purchases;
DROP TABLE IF EXISTS themes;
DROP TABLE IF EXISTS user_themes;
SET FOREIGN_KEY_CHECKS = 1;
