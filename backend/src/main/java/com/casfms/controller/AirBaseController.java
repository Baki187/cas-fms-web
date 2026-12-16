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

import com.casfms.dto.AirBaseRequest;
import com.casfms.dto.AirBaseResponse;
import com.casfms.service.AirBaseService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/air-bases")
@Tag(name = "Envanter")
@RequiredArgsConstructor
public class AirBaseController {

    private final AirBaseService airBaseService;

    @GetMapping
    public List<AirBaseResponse> list() {
        return airBaseService.list();
    }

    @GetMapping("/{id}")
    public AirBaseResponse get(@PathVariable Long id) {
        return airBaseService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AirBaseResponse create(@Valid @RequestBody AirBaseRequest request) {
        return airBaseService.create(request);
    }

    @PutMapping("/{id}")
    public AirBaseResponse update(@PathVariable Long id, @Valid @RequestBody AirBaseRequest request) {
        return airBaseService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        airBaseService.delete(id);
    }
}
