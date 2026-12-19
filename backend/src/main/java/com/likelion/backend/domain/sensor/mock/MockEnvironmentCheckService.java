package com.likelion.backend.domain.sensor.mock;

import com.likelion.backend.domain.preadoptionguide.entity.PreAdoptionGuideProgress;
import com.likelion.backend.domain.preadoptionguide.repository.PreAdoptionGuideProgressRepository;
import com.likelion.backend.domain.preadoptionguide.repository.PreAdoptionGuideRepository;
import com.likelion.backend.global.exception.BusinessException;
import com.likelion.backend.global.exception.ErrorCode;
import com.likelion.backend.global.util.KstTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * [테스트 전용] 시연용 7일 환경 점검 빨리 감기.
 * 실제 점검 로직(PreAdoptionEnvironmentCheckService)은 건드리지 않고,
 * 시작 시각과 측정 데이터만 "7일이 지난 것처럼" 맞춘다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "mock-sensor.enabled", havingValue = "true")
public class MockEnvironmentCheckService {

    private static final int HOURS = PreAdoptionGuideProgress.ENVIRONMENT_CHECK_DAYS * 24;

    private final PreAdoptionGuideRepository preAdoptionGuideRepository;
    private final PreAdoptionGuideProgressRepository progressRepository;
    private final MockSensorService mockSensorService;

    @Transactional
    public Map<String, Object> fastForward(Long userId, Long preGuideId) {
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!preAdoptionGuideRepository.existsById(preGuideId)) {
            throw new BusinessException(ErrorCode.PRE_ADOPTION_GUIDE_NOT_FOUND);
        }

        PreAdoptionGuideProgress progress = progressRepository
                .findByUser_UserIdAndPreAdoptionGuide_PreGuideId(userId, preGuideId)
                .filter(PreAdoptionGuideProgress::canStartEnvironmentCheck)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRE_ADOPTION_STEP_NOT_COMPLETED));

        // 실제 점검이 보는 것과 같은 사육장 (가이드 종 도마뱀의 가장 최근 사육장)
        Long enclosureId = preAdoptionGuideRepository.findEnclosureIdsForGuideSpecies(userId, preGuideId)
                .stream().findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.ENCLOSURE_NOT_FOUND));

        LocalDateTime startedAt = KstTime.now().truncatedTo(ChronoUnit.MINUTES).minusHours(HOURS);
        progress.startEnvironmentCheck(startedAt);

        int generated = mockSensorService.regenerate(enclosureId, HOURS);
        log.info("[MOCK_SENSOR] 사용자 {} 가이드 {} 환경 점검 빨리 감기 (사육장 {}, 측정값 {}건)",
                userId, preGuideId, enclosureId, generated);

        return Map.of(
                "preGuideId", preGuideId,
                "enclosureId", enclosureId,
                "environmentCheckStartedAt", startedAt.toString(),
                "generated", generated
        );
    }
}
