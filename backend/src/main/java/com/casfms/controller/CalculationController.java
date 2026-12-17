package com.casfms.controller;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.CalculationResponse;
import com.casfms.dto.CalculationSummaryResponse;
import com.casfms.service.CalculationService;

import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

/** Görev hesabı ve hesap geçmişi (REQ-CALC-11, REQ-CALC-12). Sahiplik serviste kontrol edilir. */
@RestController
@RequestMapping("/api/planner/missions/{id}")
@Tag(name = "Hesaplama")
@RequiredArgsConstructor
public class CalculationController {

    private final CalculationService calculationService;

    @PostMapping("/calculate")
    public CalculationResponse calculate(@PathVariable Long id, Authentication authentication) {
        return calculationService.calculate(id, authentication.getName());
    }

    @GetMapping("/calculations")
    public List<CalculationSummaryResponse> history(@PathVariable Long id, Authentication authentication) {
        return calculationService.history(id, authentication.getName());
    }

    @GetMapping("/calculations/latest")
    public CalculationResponse latest(@PathVariable Long id, Authentication authentication) {
        return calculationService.latest(id, authentication.getName());
    }
}
