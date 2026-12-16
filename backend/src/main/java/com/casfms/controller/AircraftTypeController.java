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

import com.casfms.dto.AircraftTypeRequest;
import com.casfms.dto.AircraftTypeResponse;
import com.casfms.service.AircraftTypeService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/aircraft-types")
@Tag(name = "Envanter")
@RequiredArgsConstructor
public class AircraftTypeController {

    private final AircraftTypeService aircraftTypeService;

    @GetMapping
    public List<AircraftTypeResponse> list() {
        return aircraftTypeService.list();
    }

    @GetMapping("/{id}")
    public AircraftTypeResponse get(@PathVariable Long id) {
        return aircraftTypeService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AircraftTypeResponse create(@Valid @RequestBody AircraftTypeRequest request) {
        return aircraftTypeService.create(request);
    }

    @PutMapping("/{id}")
    public AircraftTypeResponse update(@PathVariable Long id, @Valid @RequestBody AircraftTypeRequest request) {
        return aircraftTypeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        aircraftTypeService.delete(id);
    }
}
