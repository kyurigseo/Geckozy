package com.likelion.backend.domain.sensor.service;

import com.likelion.backend.domain.sensor.entity.Sensor;
import com.likelion.backend.domain.sensor.entity.SensorMeasurement;
import com.likelion.backend.domain.sensor.repository.SensorMeasurementRepository;
import com.likelion.backend.domain.sensor.repository.SensorRepository;
import com.likelion.backend.global.util.KstTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 5분마다 CONNECTED 센서 중 마지막 수신 후 30분이 지난 센서를 DISCONNECTED로 바꾼다.
 * (홈 화면·알림 등 Sensor.status를 그대로 읽는 API가 실제 연결 상태를 반영하도록)
 * 다시 데이터가 들어오면 readings API에서 CONNECTED로 복구된다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SensorStatusScheduler {

    private final SensorRepository sensorRepository;
    private final SensorMeasurementRepository sensorMeasurementRepository;

    @Scheduled(initialDelay = 60_000, fixedDelay = 300_000)
    @Transactional
    public void markStaleSensorsDisconnected() {
        LocalDateTime now = KstTime.now();
        int count = 0;

        for (Sensor sensor : sensorRepository.findByStatus(Sensor.Status.CONNECTED)) {
            LocalDateTime lastSeen = sensorMeasurementRepository
                    .findTopBySensor_SensorIdOrderByMeasuredAtDesc(sensor.getSensorId())
                    .map(SensorMeasurement::getMeasuredAt)
                    .orElse(sensor.getConnectedAt());

            if (Duration.between(lastSeen, now).compareTo(SensorService.DISCONNECT_THRESHOLD) >= 0) {
                sensor.markDisconnected();
                count++;
            }
        }

        if (count > 0) {
            log.info("[SENSOR_STATUS] 수신이 끊긴 센서 {}개를 DISCONNECTED로 변경", count);
        }
    }
}
