package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;

import java.util.List;

/**
 * Project use cases. All methods return DTOs — entities never cross the
 * controller boundary.
 */
public interface ProjectService {

    List<ProjectResponseDTO> getAllProjects();

    ProjectResponseDTO getProjectById(Long id);

    List<ProjectResponseDTO> getProjectsBySkill(String skill);

    /** Projects the developer owns or is a member of (deduplicated). */
    List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId);

    ProjectResponseDTO createProject(CreateProjectRequestDTO createProjectRequestDTO);

    /**
     * PUT: full replacement of the editable fields, tech stack and memberships.
     * Omitted githubUrl, skillIds and members are cleared.
     */
    ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO updateProjectRequestDTO);

    /**
     * PATCH: presence-aware partial update. Omitted fields are unchanged;
     * explicit null clears githubUrl and is rejected for required fields,
     * skillIds and members. A supplied members list replaces all memberships.
     */
    ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO patchProjectRequestDTO);
}
