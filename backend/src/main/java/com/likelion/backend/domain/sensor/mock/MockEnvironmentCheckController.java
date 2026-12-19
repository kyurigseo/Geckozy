package com.likelion.backend.domain.sensor.mock;

import com.likelion.backend.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * [테스트 전용] 시연용으로 7일 환경 점검을 바로 완료 상태로 만드는 API.
 * mock-sensor.enabled=true 일 때만 등록되며, 꺼져 있으면 404.
 */
@Tag(name = "[TEST] 가상 센서", description = "실제 센서 없이 화면 테스트용 측정값 생성 (운영 시 비활성화)")
@RestController
@RequestMapping("/test/pre-adoption-guides/{preGuideId}/environment-check")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "mock-sensor.enabled", havingValue = "true")
public class MockEnvironmentCheckController {

    private final MockEnvironmentCheckService mockEnvironmentCheckService;

    @Operation(summary = "7일 환경 점검 완료 상태 만들기",
            description = "로그인한 사용자의 점검 시작 시각을 7일 전으로 옮기고, 점검 대상 사육장에 7일 치 가상 측정값을 새로 채운다. "
                    + "3단계(센서 설치)까지 완료한 상태여야 하며, 점검을 시작하지 않았으면 시작한 것으로 처리한다.")
    @PostMapping("/fast-forward")
    public ResponseEntity<ApiResponse<Map<String, Object>>> fastForward(
            @AuthenticationPrincipal Long currentUserId,
            @PathVariable Long preGuideId
    ) {
        return ResponseEntity.ok(ApiResponse.success(
                mockEnvironmentCheckService.fastForward(currentUserId, preGuideId)));
    }
}
