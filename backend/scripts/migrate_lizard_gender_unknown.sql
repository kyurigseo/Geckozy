-- ============================================================
-- 도마뱀 성별에 UNKNOWN(입양 전 예비 개체) 추가
-- Hibernate의 ddl-auto=update는 기존 컬럼(enum 값 목록)을 바꾸지 않으므로 직접 실행한다.
-- 기존 데이터(MALE/FEMALE)는 그대로 유지된다. 백엔드 배포 전에 실행해도 안전함.
-- ============================================================
SHOW COLUMNS FROM lizards LIKE 'gender';

ALTER TABLE lizards
    MODIFY gender ENUM('MALE', 'FEMALE', 'UNKNOWN') NOT NULL;

SHOW COLUMNS FROM lizards LIKE 'gender';
