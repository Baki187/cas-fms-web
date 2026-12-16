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

import com.casfms.dto.CompatibilityRequest;
import com.casfms.dto.HardpointRequest;
import com.casfms.dto.HardpointResponse;
import com.casfms.dto.MunitionResponse;
import com.casfms.service.HardpointService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Envanter")
@RequiredArgsConstructor
public class HardpointController {

    private final HardpointService hardpointService;

    @GetMapping("/aircraft-types/{typeId}/hardpoints")
    public List<HardpointResponse> list(@PathVariable Long typeId) {
        return hardpointService.list(typeId);
    }

    @PostMapping("/aircraft-types/{typeId}/hardpoints")
    @ResponseStatus(HttpStatus.CREATED)
    public HardpointResponse create(@PathVariable Long typeId, @Valid @RequestBody HardpointRequest request) {
        return hardpointService.create(typeId, request);
    }

    @PutMapping("/hardpoints/{id}")
    public HardpointResponse update(@PathVariable Long id, @Valid @RequestBody HardpointRequest request) {
        return hardpointService.update(id, request);
    }

    @DeleteMapping("/hardpoints/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        hardpointService.delete(id);
    }

    @GetMapping("/hardpoints/{id}/compatibility")
    public List<MunitionResponse> compatibility(@PathVariable Long id) {
        return hardpointService.compatibility(id);
    }

    @PutMapping("/hardpoints/{id}/compatibility")
    public List<MunitionResponse> replaceCompatibility(@PathVariable Long id,
                                                       @Valid @RequestBody CompatibilityRequest request) {
        return hardpointService.replaceCompatibility(id, request.munitionIds());
    }
}
