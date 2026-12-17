-- ============================================================
-- enum 값 추가 마이그레이션 (서버 MySQL에서 1회 실행)
-- Hibernate ddl-auto=update는 기존 enum 컬럼의 값 목록을 바꾸지 않으므로 직접 실행한다.
-- 기존 데이터는 그대로 유지되며, 백엔드 배포 전에 실행해도 안전하다.
--   1) lizards.gender                       + UNKNOWN   (입양 전 가이드의 예비 개체)
--   2) management_settings.spraying_frequency + IRREGULAR (분무 주기 '정해진 주기 없음')
-- ============================================================
ALTER TABLE lizards
    MODIFY gender ENUM('MALE', 'FEMALE', 'UNKNOWN') NOT NULL;

ALTER TABLE management_settings
    MODIFY spraying_frequency ENUM('ONCE_A_DAY', 'TWICE_A_DAY', 'THREE_OR_MORE_A_DAY', 'IRREGULAR') NOT NULL;

SHOW COLUMNS FROM lizards LIKE 'gender';
SHOW COLUMNS FROM management_settings LIKE 'spraying_frequency';
