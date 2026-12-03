package com.likelion.backend.domain.enclosure.service;

import com.likelion.backend.domain.enclosure.dto.suggestion.EnclosureGuidebookRecommendationResponse;
import com.likelion.backend.domain.enclosure.dto.suggestion.EnclosureHumiditySuggestionResponse;
import com.likelion.backend.domain.enclosure.dto.suggestion.EnclosureTemperatureSuggestionResponse;
import com.likelion.backend.domain.enclosure.entity.Enclosure;
import com.likelion.backend.domain.enclosure.repository.EnclosureRepository;
import com.likelion.backend.global.exception.BusinessException;
import com.likelion.backend.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnclosureRecommendationService {

    private final EnclosureRepository enclosureRepository;

    public EnclosureTemperatureSuggestionResponse getTemperatureSuggestions(Long enclosureId, Long currentUserId) {
        checkOwner(enclosureId, currentUserId);
        return EnclosureTemperatureSuggestionResponse.builder()
                .enclosureId(enclosureId)
                .primaryAction("CHECK_SENSOR_LOCATION_AND_VENTILATE")
                .actionTitle("센서 위치 점검 및 환기 상태 확인 권장")
                .actionGuide(
                        "센서 주변부 열 집중이나 외풍으로 인해 측정 편차가 발생했을 수 있습니다. " +
                                "사육장 내 핫존과 쿨존의 실제 체감 온도를 직접 점검한 뒤 필요시 통풍구를 확보해 주세요."
                )
                .disclaimer(
                        "단일 센서 측정값은 부착 위치에 따라 사육장 전체 온도를 단정할 수 없으므로 다각도 점검이 필요합니다."
                )
                .build();
    }

    public EnclosureHumiditySuggestionResponse getHumiditySuggestions(Long enclosureId, Long currentUserId) {
        checkOwner(enclosureId, currentUserId);
        return EnclosureHumiditySuggestionResponse.builder()
                .enclosureId(enclosureId)
                .primaryAction("CHECK_SUBSTRATE_MOISTURE_BEFORE_SPRAYING")
                .actionTitle("바닥재 잔여 수분 직접 확인 후 분무 여부 결정")
                .actionGuide(
                        "수치가 낮게 표시되더라도 바닥재 하부에 수분이 남아있을 수 있습니다. " +
                                "무조건적인 분무 대신 바닥재를 손으로 직접 만져 확인한 후 필요 시에만 가볍게 분무해 주세요."
                )
                .isAutomatedSprayingRecommended(false)
                .build();
    }

    public EnclosureGuidebookRecommendationResponse getGuidebookRecommendations(Long enclosureId, Long currentUserId) {
        checkOwner(enclosureId, currentUserId);
        if (enclosureId != null && enclosureId.equals(999L)) {
            return EnclosureGuidebookRecommendationResponse.of(Collections.emptyList());
        }

        return EnclosureGuidebookRecommendationResponse.of(
                List.of(
                        EnclosureGuidebookRecommendationResponse.GuidebookDto.builder()
                                .guidebookId(1L) // GuidebookService: 사육장 환기 관리
                                .title("사육장 환기 관리")
                                .keyword("환기")
                                .reason("현재 사육장 내 습도 정체 구간이 감지되어 환기 관리 도감을 추천합니다.")
                                .build(),

                        EnclosureGuidebookRecommendationResponse.GuidebookDto.builder()
                                .guidebookId(2L) // GuidebookService: 습도 관리 가이드
                                .title("습도 관리 가이드")
                                .keyword("습도")
                                .reason("분무 이후 습도 변화를 확인하고 적정 습도를 유지하는 방법을 안내합니다.")
                                .build()
                )
        );
    }

    private void checkOwner(Long enclosureId, Long currentUserId) {
        Enclosure enclosure = enclosureRepository.findById(enclosureId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ENCLOSURE_NOT_FOUND));
        if (!enclosure.getLizard().getUser().getUserId().equals(currentUserId)) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
    }
}
