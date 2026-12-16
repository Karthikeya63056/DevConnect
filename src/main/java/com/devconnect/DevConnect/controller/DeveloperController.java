package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.developer.CreateDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.DeveloperResponseDTO;
import com.devconnect.DevConnect.dto.developer.PatchDeveloperRequestDTO;
import com.devconnect.DevConnect.dto.developer.UpdateDeveloperRequestDTO;
import com.devconnect.DevConnect.service.DeveloperService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * HTTP boundary for the Developer module.
 * Controllers only bind HTTP input, delegate to the service and pick the
 * status code. Missing resources (404) and duplicates (409) are raised by the
 * service and translated by GlobalExceptionHandler.
 */
@RestController
@RequestMapping("/api/v1/developers")
public class DeveloperController {

    private final DeveloperService developerService;

    public DeveloperController(DeveloperService developerService) {
        this.developerService = developerService;
    }

    /** List all developers. Returns 200 with [] when none exist. */
    @GetMapping
    public List<DeveloperResponseDTO> getDevelopers() {
        return developerService.getAllDevelopers();
    }

    /** Retrieve one developer by ID. 404 if unknown. */
    @GetMapping("/{id}")
    public DeveloperResponseDTO getDeveloperById(@PathVariable Long id) {
        return developerService.getDeveloperById(id);
    }

    /** Skill-based search. Returns 200 with [] when no developer matches. */
    @GetMapping("/search")
    public List<DeveloperResponseDTO> getDevelopersBySkill(@RequestParam String skill) {
        return developerService.getDevelopersBySkill(skill);
    }

    /**
     * Create a developer. 201 + Location header on success, 409 on duplicate
     * email or phone. Unknown JSON fields (including server-managed id /
     * createdAt / updatedAt) are rejected with 400.
     */
    @PostMapping
    public ResponseEntity<DeveloperResponseDTO> createDeveloper(
            @Valid @RequestBody CreateDeveloperRequestDTO createDeveloperRequestDTO) {
        DeveloperResponseDTO created = developerService.createDeveloper(createDeveloperRequestDTO);
        return ResponseEntity.created(URI.create("/api/v1/developers/" + created.getId())).body(created);
    }

    /** Full update (PUT). 200 on success, 404 if unknown, 409 on duplicate email or phone. */
    @PutMapping("/{id}")
    public DeveloperResponseDTO replaceDeveloper(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDeveloperRequestDTO updateDeveloperRequestDTO) {
        return developerService.replaceDeveloper(id, updateDeveloperRequestDTO);
    }

    /**
     * Partial update (PATCH). Omitted fields stay unchanged; explicit null
     * clears optional nullable fields and is rejected for required fields.
     */
    @PatchMapping("/{id}")
    public DeveloperResponseDTO updateDeveloper(
            @PathVariable Long id,
            @Valid @RequestBody PatchDeveloperRequestDTO patchDeveloperRequestDTO) {
        return developerService.updateDeveloper(id, patchDeveloperRequestDTO);
    }
}
