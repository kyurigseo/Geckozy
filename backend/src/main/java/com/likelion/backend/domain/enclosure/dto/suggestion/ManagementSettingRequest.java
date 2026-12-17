package com.likelion.backend.domain.enclosure.dto.suggestion;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.likelion.backend.domain.enclosure.entity.Enclosure;
import com.likelion.backend.domain.management.entity.ManagementSetting;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;
import java.util.List;

@Getter
@NoArgsConstructor
public class ManagementSettingRequest {

    @NotNull(message = "분무 방식은 필수입니다.")
    private ManagementSetting.SprayingMethod sprayingMethod;
    // 미입력(null)은 '정해진 주기 없음'(IRREGULAR)으로 처리 (온보딩에서 해당 선택지를 null로 보냄)
    private ManagementSetting.SprayingFrequency sprayingFrequency;

    public ManagementSetting.SprayingFrequency getSprayingFrequency() {
        return sprayingFrequency != null ? sprayingFrequency : ManagementSetting.SprayingFrequency.IRREGULAR;
    }
    private List<ManagementSetting.SprayingTime> sprayingTimes;

    private Boolean lightingEnabled;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime lightingStartTime;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime lightingEndTime;

    @NotNull(message = "열원 사용 방식은 필수입니다.")
    private ManagementSetting.HeatingUsageMode heatingUsageMode;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime heatingStartTime;

    @JsonFormat(pattern = "HH:mm")
    private LocalTime heatingEndTime;

    public ManagementSetting toEntity(Enclosure enclosure) {
        return ManagementSetting.builder()
                .enclosure(enclosure)
                .sprayingMethod(sprayingMethod)
                .sprayingFrequency(getSprayingFrequency())
                .lightingEnabled(lightingEnabled)
                .lightingStartTime(lightingStartTime)
                .lightingEndTime(lightingEndTime)
                .heatingUsageMode(heatingUsageMode)
                .heatingStartTime(heatingStartTime)
                .heatingEndTime(heatingEndTime)
                .build();
    }
}