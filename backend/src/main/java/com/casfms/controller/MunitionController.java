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

import com.casfms.dto.MunitionRequest;
import com.casfms.dto.MunitionResponse;
import com.casfms.service.MunitionService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/munitions")
@Tag(name = "Envanter")
@RequiredArgsConstructor
public class MunitionController {

    private final MunitionService munitionService;

    @GetMapping
    public List<MunitionResponse> list() {
        return munitionService.list();
    }

    @GetMapping("/{id}")
    public MunitionResponse get(@PathVariable Long id) {
        return munitionService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MunitionResponse create(@Valid @RequestBody MunitionRequest request) {
        return munitionService.create(request);
    }

    @PutMapping("/{id}")
    public MunitionResponse update(@PathVariable Long id, @Valid @RequestBody MunitionRequest request) {
        return munitionService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        munitionService.delete(id);
    }
}
