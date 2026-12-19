package com.likelion.backend.domain.sensor.mock;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * [테스트 전용] mock-sensor.enclosure-ids 에 지정한 사육장에 10분 간격 가상 측정값을 넣는다.
 * mock-sensor.all-registered=true 면 센서가 등록된 모든 사육장도 대상에 포함한다.
 * (마지막 측정 이후 빈 구간만 채우므로, 실제 센서가 10분 안에 보내고 있으면 추가되지 않는다)
 * 서버 시작 직후 첫 실행에서 최근 24시간 공백을 채운다.
 */
@Slf4j
@Configuration
@EnableScheduling
@RequiredArgsConstructor
@ConditionalOnProperty(name = "mock-sensor.enabled", havingValue = "true")
public class MockSensorScheduler {

    private final MockSensorService mockSensorService;

    @Value("${mock-sensor.enclosure-ids:}")
    private String enclosureIds;

    @Value("${mock-sensor.all-registered:false}")
    private boolean allRegistered;

    // 시작 30초 후, 이후 1분마다 확인. 측정 간격은 10분 그대로라 기존 센서는 10분마다 1건만 추가되고,
    // 새로 등록한 센서는 1분 안에 최근 24시간이 채워진다.
    @Scheduled(initialDelay = 30_000, fixedRate = 60_000)
    public void tick() {
        for (Long id : targetIds()) {
            try {
                int count = mockSensorService.fillUntilNow(id);
                if (count > 1) log.info("[MOCK_SENSOR] 사육장 {} 측정값 {}건 생성", id, count);
            } catch (Exception e) {
                log.warn("[MOCK_SENSOR] 사육장 {} 생성 실패: {}", id, e.getMessage());
            }
        }
    }

    private Set<Long> targetIds() {
        Set<Long> ids = new LinkedHashSet<>(parseIds());
        if (allRegistered) {
            try {
                ids.addAll(mockSensorService.findRegisteredEnclosureIds());
            } catch (Exception e) {
                log.warn("[MOCK_SENSOR] 센서 등록 사육장 조회 실패: {}", e.getMessage());
            }
        }
        return ids;
    }

    private List<Long> parseIds() {
        if (enclosureIds == null || enclosureIds.isBlank()) return List.of();
        return Arrays.stream(enclosureIds.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(Long::valueOf)
                .toList();
    }
}
