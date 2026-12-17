package com.casfms.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.LoadoutPreviewRequest;
import com.casfms.dto.LoadoutPreviewResponse;
import com.casfms.service.LoadoutPreviewService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Yükleme önizlemesi; kaydetmez (REQ-MSN-04). */
@RestController
@RequestMapping("/api/planner/loadout")
@Tag(name = "Görev Planlama")
@RequiredArgsConstructor
public class LoadoutPreviewController {

    private final LoadoutPreviewService previewService;

    @PostMapping("/preview")
    public LoadoutPreviewResponse preview(@Valid @RequestBody LoadoutPreviewRequest request) {
        return previewService.preview(request);
    }
}
