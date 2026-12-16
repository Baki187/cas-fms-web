package com.casfms.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.casfms.dto.ThreatTypeRequest;
import com.casfms.dto.ThreatTypeResponse;
import com.casfms.service.ThreatTypeService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/threat-types")
@Tag(name = "Envanter")
@RequiredArgsConstructor
public class ThreatTypeController {

    private final ThreatTypeService threatTypeService;

    @GetMapping
    public List<ThreatTypeResponse> list() {
        return threatTypeService.list();
    }

    @GetMapping("/{id}")
    public ThreatTypeResponse get(@PathVariable Long id) {
        return threatTypeService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ThreatTypeResponse create(@Valid @RequestBody ThreatTypeRequest request) {
        return threatTypeService.create(request);
    }

    @PutMapping("/{id}")
    public ThreatTypeResponse update(@PathVariable Long id, @Valid @RequestBody ThreatTypeRequest request) {
        return threatTypeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        threatTypeService.delete(id);
    }
}
