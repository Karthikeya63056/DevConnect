package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.RequestValidationException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Transaction boundaries matter here: response DTOs are built from lazy JPA
 * associations (owner, techStack, members), so every method runs inside a
 * transaction (open-in-view is disabled in application.properties).
 */
@Service
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private final ProjectRepository projectRepository;
    private final DeveloperRepository developerRepository;
    private final SkillService skillService;

    public ProjectServiceImpl(ProjectRepository projectRepository,
                              DeveloperRepository developerRepository,
                              SkillService skillService) {
        this.projectRepository = projectRepository;
        this.developerRepository = developerRepository;
        this.skillService = skillService;
    }

    @Override
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll()
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    public ProjectResponseDTO getProjectById(Long id) {
        return ProjectResponseDTO.from(findProjectOrThrow(id));
    }

    @Override
    public List<ProjectResponseDTO> getProjectsBySkill(String skill) {
        if (skill == null || skill.isBlank()) {
            throw new RequestValidationException("skill must not be blank");
        }
        return projectRepository.getProjectsBySkill(skill.trim())
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    public List<ProjectResponseDTO> getProjectsByDeveloperId(Long developerId) {
        // Distinguish "developer does not exist" (404) from "developer exists
        // but has no projects yet" (200 with []).
        if (!developerRepository.existsById(developerId)) {
            throw new ResourceNotFoundException("Developer", "id", developerId);
        }
        return projectRepository.getProjectsByDeveloperId(developerId)
                .stream()
                .map(ProjectResponseDTO::from)
                .toList();
    }

    @Override
    @Transactional
    public ProjectResponseDTO createProject(CreateProjectRequestDTO dto) {
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());

        Project project = new Project();
        project.setProjectTitle(dto.getProjectTitle());
        project.setDescription(dto.getDescription());
        project.setGithubUrl(dto.getGithubUrl());
        project.setOwner(owner);
        project.setTechStack(skillService.resolveSkills(dto.getSkillIds()));

        // saveAndFlush so @PrePersist (createdAt) runs before the response is mapped.
        Project saved = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO dto) {
        Project project = findProjectOrThrow(id);
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());

        project.setProjectTitle(dto.getProjectTitle());
        project.setDescription(dto.getDescription());
        project.setGithubUrl(dto.getGithubUrl());
        project.setOwner(owner);
        // PUT is a full replacement: omitted skillIds means "no tech stack".
        project.setTechStack(skillService.resolveSkills(dto.getSkillIds()));

        Project saved = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO dto) {
        Project project = findProjectOrThrow(id);

        // Null means "not supplied" (or explicit JSON null, documented as
        // identical to omitted): the field is left untouched.
        if (dto.getProjectTitle() != null) project.setProjectTitle(dto.getProjectTitle());
        if (dto.getDescription() != null) project.setDescription(dto.getDescription());
        if (dto.getGithubUrl() != null) project.setGithubUrl(dto.getGithubUrl());
        if (dto.getOwnerId() != null) project.setOwner(findDeveloperOrThrow(dto.getOwnerId()));
        if (dto.getSkillIds() != null) {
            // Empty array clears the tech stack; null leaves it unchanged.
            project.setTechStack(skillService.resolveSkills(dto.getSkillIds()));
        }

        Project saved = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(saved);
    }

    private Project findProjectOrThrow(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));
    }
}
