package com.casfms.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.CalculationHistoryResponse;
import com.casfms.dto.PageResponse;
import com.casfms.service.CalculationService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/** Planlamacının tüm görevlerindeki hesaplar (REQ-CALC-14). Tek görevin hesapları CalculationController'dadır. */
@RestController
@RequestMapping("/api/planner/calculations")
@Tag(name = "Hesaplama")
@RequiredArgsConstructor
public class CalculationHistoryController {

    private final CalculationService calculationService;

    /** from ve to dahildir. */
    @GetMapping
    public PageResponse<CalculationHistoryResponse> list(
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) Boolean feasible,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication) {
        return calculationService.plannerHistory(authentication.getName(), feasible, from, to, page, size);
    }
}
