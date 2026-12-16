package com.devconnect.DevConnect.controller;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.service.ProjectService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

/**
 * HTTP boundary for the Project module.
 * Controllers only bind HTTP input, delegate to the service and pick the
 * status code. Missing resources (404) are raised by the service and
 * translated by GlobalExceptionHandler.
 */
@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** List all projects. Returns 200 with [] when none exist. */
    @GetMapping
    public List<ProjectResponseDTO> getAllProjects() {
        return projectService.getAllProjects();
    }

    /** Retrieve one project by ID. 404 if unknown. */
    @GetMapping("/{id}")
    public ProjectResponseDTO getProjectById(@PathVariable Long id) {
        return projectService.getProjectById(id);
    }

    /** Skill-based search. Returns 200 with [] when no project matches. */
    @GetMapping("/search")
    public List<ProjectResponseDTO> getProjectsBySkill(@RequestParam String skill) {
        return projectService.getProjectsBySkill(skill);
    }

    /**
     * Projects of one developer (owned or joined via ProjectMember).
     * 404 if the developer ID itself does not exist; 200 with [] if it exists
     * but has no projects.
     */
    @GetMapping("/developers/{id}")
    public List<ProjectResponseDTO> getProjectsByDeveloperId(@PathVariable Long id) {
        return projectService.getProjectsByDeveloperId(id);
    }

    /**
     * Create a project with an optional member list. 201 + Location header on
     * success, 404 if ownerId, a skillId or a member developerId is unknown.
     */
    @PostMapping
    public ResponseEntity<ProjectResponseDTO> createProject(
            @Valid @RequestBody CreateProjectRequestDTO createProjectRequestDTO) {
        ProjectResponseDTO created = projectService.createProject(createProjectRequestDTO);
        return ResponseEntity.created(URI.create("/api/v1/projects/" + created.getProjectId())).body(created);
    }

    /** Full update (PUT). 200 on success, 404 if project, owner or a skill is unknown. */
    @PutMapping("/{id}")
    public ProjectResponseDTO replaceProject(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProjectRequestDTO updateProjectRequestDTO) {
        return projectService.replaceProject(id, updateProjectRequestDTO);
    }

    /**
     * Partial update (PATCH). Omitted fields stay unchanged; explicit null
     * clears githubUrl and is rejected for required fields and collections.
     * A supplied members list replaces the whole membership list.
     */
    @PatchMapping("/{id}")
    public ProjectResponseDTO updateProject(
            @PathVariable Long id,
            @Valid @RequestBody PatchProjectRequestDTO patchProjectRequestDTO) {
        return projectService.updateProject(id, patchProjectRequestDTO);
    }
}
