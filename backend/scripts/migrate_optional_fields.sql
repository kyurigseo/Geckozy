-- ============================================================
-- 온보딩 선택 항목 NULL 허용 (서버 MySQL에서 1회 실행)
-- Hibernate ddl-auto=update는 기존 컬럼의 NOT NULL을 풀지 않으므로 직접 실행한다.
-- 기존 데이터는 그대로 유지되며, 백엔드 배포 전에 실행해도 안전하다.
--   enclosures          : width, height, depth, material, ventilation
--   management_settings : spraying_method, heating_usage_mode
-- ============================================================
ALTER TABLE enclosures
    MODIFY width       DECIMAL(6, 2) NULL,
    MODIFY height      DECIMAL(6, 2) NULL,
    MODIFY depth       DECIMAL(6, 2) NULL,
    MODIFY material    ENUM('GLASS', 'ACRYLIC', 'PVC', 'MESH', 'OTHER') NULL,
    MODIFY ventilation ENUM('TOP', 'SIDE', 'BOTH', 'UNKNOWN') NULL;

ALTER TABLE management_settings
    MODIFY spraying_method    ENUM('MANUAL', 'AUTOMATIC', 'BOTH') NULL,
    MODIFY heating_usage_mode ENUM('SCHEDULED', 'AUTO_BY_TEMPERATURE', 'WHEN_NEEDED', 'NOT_USED') NULL;

SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND ((TABLE_NAME = 'enclosures' AND COLUMN_NAME IN ('width', 'height', 'depth', 'material', 'ventilation'))
    OR (TABLE_NAME = 'management_settings' AND COLUMN_NAME IN ('spraying_method', 'heating_usage_mode')));
