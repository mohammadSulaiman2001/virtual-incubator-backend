package com.vis.incubator.modules.common.dto;

public record CountryPrefixDto(
        String code,
        String dialCode,
        String nameEn,
        String nameAr,
        String flag
) {}
