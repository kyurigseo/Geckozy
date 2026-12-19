package com.likelion.backend.domain.enclosure.dto.crud;

import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Getter
@NoArgsConstructor
public class EnclosureUpdateRequest {

    // 크기·재질·환기는 선택 항목 (빈 값이면 미입력으로 저장)

    private BigDecimal width;

    private BigDecimal height;

    private BigDecimal depth;

    private String material;

    private String materialOther;

    private String ventilation;

    private String wallDesign;
    private String vineDesign;
    private String floorDesign;
    private String decorationDesign;

    private List<ComponentDto> components;
    private List<Long> concernIds;
    private String concernDetail;

    @Getter
    @NoArgsConstructor
    public static class ComponentDto {
        private String componentCategory;
        private String componentName;
    }
}