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

import com.casfms.dto.SquadronRequest;
import com.casfms.dto.SquadronResponse;
import com.casfms.service.SquadronService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/squadrons")
@Tag(name = "Envanter")
@RequiredArgsConstructor
public class SquadronController {

    private final SquadronService squadronService;

    @GetMapping
    public List<SquadronResponse> list() {
        return squadronService.list();
    }

    @GetMapping("/{id}")
    public SquadronResponse get(@PathVariable Long id) {
        return squadronService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SquadronResponse create(@Valid @RequestBody SquadronRequest request) {
        return squadronService.create(request);
    }

    @PutMapping("/{id}")
    public SquadronResponse update(@PathVariable Long id, @Valid @RequestBody SquadronRequest request) {
        return squadronService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        squadronService.delete(id);
    }
}
