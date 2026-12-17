package com.likelion.backend.domain.lizard.dto.request;

import com.likelion.backend.domain.lizard.entity.Lizard;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LizardCreateRequest(

        @NotNull
        Long speciesId,

        // 입양 전 가이드의 예비 개체는 이름 없이 생성 가능 → 서버에서 종 이름으로 채움
        @Size(max = 50)
        String name,

        LocalDate birthDate,

        @NotNull
        Boolean birthDateUnknown,

        // 미입력 시 UNKNOWN (예비 개체)
        Lizard.Gender gender,

        // 미입력 시 기본 색상(beige)
        @Size(max = 20)
        String characterColor,

        BigDecimal sizeCm,

        BigDecimal weightG,

        @NotNull
        Boolean sizeWeightUnknown
) {
}
