package com.likelion.backend.domain.sensor.mock;

import com.likelion.backend.domain.enclosure.entity.Enclosure;
import com.likelion.backend.domain.enclosure.repository.EnclosureRepository;
import com.likelion.backend.domain.management.entity.ManagementSetting;
import com.likelion.backend.domain.management.repository.ManagementSettingRepository;
import com.likelion.backend.domain.sensor.entity.Sensor;
import com.likelion.backend.domain.sensor.entity.SensorMeasurement;
import com.likelion.backend.domain.sensor.repository.SensorMeasurementRepository;
import com.likelion.backend.domain.sensor.repository.SensorRepository;
import com.likelion.backend.domain.species.entity.SpeciesEnvironmentStandard;
import com.likelion.backend.domain.species.repository.SpeciesEnvironmentStandardRepository;
import com.likelion.backend.global.exception.BusinessException;
import com.likelion.backend.global.exception.ErrorCode;
import com.likelion.backend.global.util.KstTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * [테스트 전용] 가상 센서.
 * 실제 센서 없이 프론트 화면(상태/그래프/코치)을 확인할 수 있도록 측정값을 생성한다.
 * mock-sensor.enabled=true 일 때만 빈으로 등록된다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "mock-sensor.enabled", havingValue = "true")
public class MockSensorService {

    public static final Duration INTERVAL = Duration.ofMinutes(10);
    private static final Duration MAX_BACKFILL = Duration.ofHours(24);

    private final EnclosureRepository enclosureRepository;
    private final SensorRepository sensorRepository;
    private final SensorMeasurementRepository sensorMeasurementRepository;
    private final SpeciesEnvironmentStandardRepository speciesEnvironmentStandardRepository;
    private final ManagementSettingRepository managementSettingRepository;

    /** 센서가 등록된 모든 사육장 ID (mock-sensor.all-registered=true 일 때 스케줄러 대상) */
    @Transactional(readOnly = true)
    public List<Long> findRegisteredEnclosureIds() {
        return sensorRepository.findAllEnclosureIds();
    }

    /**
     * 마지막 측정 이후 비어 있는 구간(최대 24시간)을 INTERVAL 간격으로 채운다.
     * 정상 동작 중이면 현재 시각 1건만 추가된다.
     */
    @Transactional
    public int fillUntilNow(Long enclosureId) {
        Sensor sensor = ensureSensor(enclosureId);
        LocalDateTime now = KstTime.now().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime from = now.minus(MAX_BACKFILL);

        LocalDateTime last = sensorMeasurementRepository
                .findTopBySensor_SensorIdOrderByMeasuredAtDesc(sensor.getSensorId())
                .map(SensorMeasurement::getMeasuredAt)
                .orElse(null);
        if (last != null && last.plus(INTERVAL).isAfter(from)) {
            from = last.plus(INTERVAL);
        }

        Profile profile = profileOf(enclosureId);
        List<SensorMeasurement> batch = new ArrayList<>();
        for (LocalDateTime t = from; !t.isAfter(now); t = t.plus(INTERVAL)) {
            batch.add(generate(sensor, t, profile));
        }
        // 마지막 측정이 INTERVAL 이내라 생성할 게 없으면 건너뜀
        sensorMeasurementRepository.saveAll(batch);
        return batch.size();
    }

    /** 최근 hours시간 데이터를 지우고 새로 생성 (수동 리셋용) */
    @Transactional
    public int regenerate(Long enclosureId, int hours) {
        Sensor sensor = ensureSensor(enclosureId);
        LocalDateTime now = KstTime.now().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime from = now.minusHours(hours);

        sensorMeasurementRepository.deleteBySensorAndMeasuredAtAfter(sensor, from.minusMinutes(1));

        Profile profile = profileOf(enclosureId);
        List<SensorMeasurement> batch = new ArrayList<>();
        for (LocalDateTime t = from; !t.isAfter(now); t = t.plus(INTERVAL)) {
            batch.add(generate(sensor, t, profile));
        }
        sensorMeasurementRepository.saveAll(batch);
        return batch.size();
    }

    /** 사육장에 센서가 없으면 가상 센서를 연결 */
    private Sensor ensureSensor(Long enclosureId) {
        Sensor sensor = sensorRepository.findByEnclosure_Id(enclosureId).orElseGet(() -> {
            Enclosure enclosure = enclosureRepository.findById(enclosureId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.ENCLOSURE_NOT_FOUND));
            log.info("[MOCK_SENSOR] 사육장 {}에 가상 센서 연결", enclosureId);
            return sensorRepository.save(Sensor.builder()
                    .enclosure(enclosure)
                    .deviceIdentifier("mock-device-" + enclosureId)
                    .build());
        });
        sensor.markConnected();
        return sensor;
    }

    /**
     * 종별 기준(주간·야간 온도, 습도)과 조명 시간. 기준이 없으면 null → 기존 고정 패턴 사용
     */
    record Profile(double dayMin, double dayMax, double nightMin, double nightMax,
                   double humMin, double humMax, LocalTime dayStart, LocalTime dayEnd) {
        boolean isDay(LocalTime time) {
            if (dayStart.isBefore(dayEnd)) {
                return !time.isBefore(dayStart) && time.isBefore(dayEnd);
            }
            return !time.isBefore(dayStart) || time.isBefore(dayEnd); // 조명이 자정을 넘기는 경우
        }
    }

    private static final double SPIKE_RISE = 12.0;
    private static final LocalTime DEFAULT_DAY_START = LocalTime.of(8, 0);
    private static final LocalTime DEFAULT_DAY_END = LocalTime.of(20, 0);

    private Profile profileOf(Long enclosureId) {
        Enclosure enclosure = enclosureRepository.findById(enclosureId).orElse(null);
        if (enclosure == null || enclosure.getLizard() == null || enclosure.getLizard().getSpecies() == null) {
            return null;
        }
        SpeciesEnvironmentStandard std = speciesEnvironmentStandardRepository
                .findBySpecies_SpeciesId(enclosure.getLizard().getSpecies().getSpeciesId())
                .orElse(null);
        if (std == null || std.getDayTemperatureMin() == null || std.getDayTemperatureMax() == null
                || std.getNightTemperatureMin() == null || std.getNightTemperatureMax() == null
                || std.getHumidityMin() == null || std.getHumidityMax() == null) {
            return null;
        }
        ManagementSetting setting = managementSettingRepository.findByEnclosure_Id(enclosureId).orElse(null);
        LocalTime start = setting != null && setting.getLightingStartTime() != null ? setting.getLightingStartTime() : DEFAULT_DAY_START;
        LocalTime end = setting != null && setting.getLightingEndTime() != null ? setting.getLightingEndTime() : DEFAULT_DAY_END;
        if (start.equals(end)) {
            start = DEFAULT_DAY_START;
            end = DEFAULT_DAY_END;
        }
        return new Profile(
                std.getDayTemperatureMin().doubleValue(), std.getDayTemperatureMax().doubleValue(),
                std.getNightTemperatureMin().doubleValue(), std.getNightTemperatureMax().doubleValue(),
                std.getHumidityMin().doubleValue(), std.getHumidityMax().doubleValue(),
                start, end);
    }

    /**
     * 종별 기준 안에서 움직이는 하루 패턴
     * - 온도: 조명 시간에는 주간 범위 가운데~위쪽에서 완만하게 오르내리고, 그 외에는 야간 범위 가운데
     * - 습도: 평소 범위의 40% 지점, 08:00·20:00 분무 직후 크게(최소 12%p) 올랐다가 서서히 하강
     * 온도와 평소 습도는 기준 범위 안, 분무 직후 습도만 좁은 기준에서 잠깐 넘을 수 있다.
     */
    private SensorMeasurement generate(Sensor sensor, LocalDateTime t, Profile p) {
        if (p == null) {
            return generate(sensor, t);
        }
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double h = t.getHour() + t.getMinute() / 60.0;
        LocalTime time = t.toLocalTime();

        double temp;
        if (p.isDay(time)) {
            double mid = (p.dayMin() + p.dayMax()) / 2;
            double half = (p.dayMax() - p.dayMin()) / 2;
            double dayLength = minutesBetween(p.dayStart(), p.dayEnd());
            double progress = minutesBetween(p.dayStart(), time) / dayLength; // 0 ~ 1
            temp = mid + half * 0.4 * Math.sin(progress * Math.PI) + r.nextDouble(-0.2, 0.2);
        } else {
            temp = (p.nightMin() + p.nightMax()) / 2 + r.nextDouble(-0.3, 0.3);
        }

        // 분무 직후 상승폭은 최소 SPIKE_RISE(12%p): 요약 분석이 10분 내 10%p 이상 상승을 분무로 인식하기 때문.
        // 기준 폭이 좁은 종(레오파드·비어디드 30~40%)은 분무 직후 30분 정도 기준을 잠깐 넘었다가 내려온다.
        double span = p.humMax() - p.humMin();
        double base = p.humMin() + span * 0.4;
        double rise = Math.max(span * 0.55, SPIKE_RISE);
        double minutesSinceMist = Math.min((h - 8 + 24) % 24, (h - 20 + 24) % 24) * 60;
        double humidity = base + rise * Math.exp(-minutesSinceMist / 45) + r.nextDouble(-0.3, 0.3);
        humidity = Math.max(p.humMin() + 0.5, Math.min(95, humidity));

        return SensorMeasurement.builder()
                .sensor(sensor)
                .temperature(BigDecimal.valueOf(temp).setScale(2, RoundingMode.HALF_UP))
                .humidity(BigDecimal.valueOf(humidity).setScale(2, RoundingMode.HALF_UP))
                .measuredAt(t)
                .build();
    }

    // from → to 까지 분 (자정을 넘기면 다음날로 계산)
    private static double minutesBetween(LocalTime from, LocalTime to) {
        long minutes = Duration.between(from, to).toMinutes();
        return minutes <= 0 ? minutes + 24 * 60 : minutes;
    }

    /**
     * [종별 기준이 없을 때] 기존 고정 패턴
     * - 온도: 새벽 2시 최저(약 23℃) ~ 오후 2시 최고(약 29℃)
     * - 습도: 평소 55% 내외, 08:00·20:00 분무 직후 약 85%까지 상승 후 서서히 하강
     */
    private SensorMeasurement generate(Sensor sensor, LocalDateTime t) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double h = t.getHour() + t.getMinute() / 60.0;

        double temp = 26 + 3 * Math.sin((h - 8) / 24 * 2 * Math.PI) + r.nextDouble(-0.2, 0.2);

        double minutesSinceMist = Math.min((h - 8 + 24) % 24, (h - 20 + 24) % 24) * 60;
        double humidity = 55 + 2 * Math.sin(h / 24 * 2 * Math.PI)
                + 30 * Math.exp(-minutesSinceMist / 45)
                + r.nextDouble(-0.5, 0.5);
        humidity = Math.min(95, humidity);

        return SensorMeasurement.builder()
                .sensor(sensor)
                .temperature(BigDecimal.valueOf(temp).setScale(2, RoundingMode.HALF_UP))
                .humidity(BigDecimal.valueOf(humidity).setScale(2, RoundingMode.HALF_UP))
                .measuredAt(t)
                .build();
    }
}
