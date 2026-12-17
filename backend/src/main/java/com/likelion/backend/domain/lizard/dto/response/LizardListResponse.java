package com.likelion.backend.domain.lizard.dto.response;

import com.likelion.backend.domain.lizard.entity.Lizard;

public record LizardListResponse(
        Long lizardId,
        String name,
        String species,
        Lizard.Gender gender // UNKNOWN이면 입양 전 가이드의 예비 개체
) {
}
