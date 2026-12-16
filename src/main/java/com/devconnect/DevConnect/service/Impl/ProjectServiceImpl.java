package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.dto.project.CreateProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.PatchProjectRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectMemberRequestDTO;
import com.devconnect.DevConnect.dto.project.ProjectResponseDTO;
import com.devconnect.DevConnect.dto.project.UpdateProjectRequestDTO;
import com.devconnect.DevConnect.exception.DuplicateResourceException;
import com.devconnect.DevConnect.exception.RequestValidationException;
import com.devconnect.DevConnect.exception.ResourceNotFoundException;
import com.devconnect.DevConnect.model.Developer;
import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;
import com.devconnect.DevConnect.model.Skill;
import com.devconnect.DevConnect.repository.DeveloperRepository;
import com.devconnect.DevConnect.repository.ProjectRepository;
import com.devconnect.DevConnect.service.ProjectService;
import com.devconnect.DevConnect.service.SkillService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Transaction boundaries matter here: response DTOs are built from lazy JPA
 * associations (owner, techStack, members), so every method runs inside a
 * transaction (open-in-view is disabled in application.properties).
 *
 * PUT vs PATCH:
 *   PUT   - full replacement. Required fields must be present; githubUrl,
 *           skillIds and members are written as sent, so omitting them clears
 *           them.
 *   PATCH - presence-aware partial update. Fields absent from the JSON body are
 *           left unchanged; explicit JSON null clears githubUrl and is rejected
 *           with 400 for required fields (projectTitle, description, ownerId)
 *           and for skillIds / members (send [] to clear).
 *
 * Memberships are replaced as a whole list. A developer who keeps their place
 * in the list is updated in existing row (role change keeps the membership id
 * and original joinedAt); removed developers lose their row (orphanRemoval).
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

    /** Resolved membership entry: existing Developer + validated role. */
    private record MemberAssignment(Developer developer, ProjectMemberRole role) {
    }

    @Override
    public List<ProjectResponseDTO> getAllProjects() {
        return projectRepository.findAll(Sort.by(Sort.Direction.ASC, "projectId"))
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
        String title = requiredText(dto.getProjectTitle(), "projectTitle");
        String description = requiredText(dto.getDescription(), "description");
        String githubUrl = optionalText(dto.getGithubUrl());
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());
        List<Skill> techStack = skillService.resolveSkills(dto.getSkillIds());
        List<MemberAssignment> members = resolveMembers(dto.getMembers());

        Project project = new Project();
        project.setProjectTitle(title);
        project.setDescription(description);
        project.setGithubUrl(githubUrl);
        project.setOwner(owner);
        project.setTechStack(techStack);
        applyMembers(project, members);

        // saveAndFlush so @PrePersist (project createdAt, membership joinedAt)
        // runs before the response is mapped.
        Project saved = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO replaceProject(Long id, UpdateProjectRequestDTO dto) {
        Project project = findProjectOrThrow(id);

        String title = requiredText(dto.getProjectTitle(), "projectTitle");
        String description = requiredText(dto.getDescription(), "description");
        String githubUrl = optionalText(dto.getGithubUrl());
        Developer owner = findDeveloperOrThrow(dto.getOwnerId());
        // PUT is a full replacement: omitted skillIds / members are cleared.
        List<Skill> techStack = skillService.resolveSkills(dto.getSkillIds());
        List<MemberAssignment> members = resolveMembers(dto.getMembers());

        project.setProjectTitle(title);
        project.setDescription(description);
        project.setGithubUrl(githubUrl);
        project.setOwner(owner);
        project.setTechStack(techStack);
        applyMembers(project, members);

        Project saved = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(saved);
    }

    @Override
    @Transactional
    public ProjectResponseDTO updateProject(Long id, PatchProjectRequestDTO dto) {
        Project project = findProjectOrThrow(id);

        // Resolve and validate every supplied field BEFORE mutating the managed
        // entity, so a rejected field never leaves a half-applied object behind.
        String title = dto.hasField("projectTitle")
                ? requiredText(dto.getProjectTitle(), "projectTitle") : project.getProjectTitle();
        String description = dto.hasField("description")
                ? requiredText(dto.getDescription(), "description") : project.getDescription();
        // Explicit JSON null (or blank) clears this optional nullable column.
        String githubUrl = dto.hasField("githubUrl")
                ? optionalText(dto.getGithubUrl()) : project.getGithubUrl();

        Developer owner = project.getOwner();
        if (dto.hasField("ownerId")) {
            if (dto.getOwnerId() == null) {
                throw new RequestValidationException("ownerId must not be null");
            }
            owner = findDeveloperOrThrow(dto.getOwnerId());
        }

        List<Skill> techStack = null;
        if (dto.hasField("skillIds")) {
            if (dto.getSkillIds() == null) {
                throw new RequestValidationException(
                        "skillIds must be an array; use [] to clear the tech stack");
            }
            techStack = skillService.resolveSkills(dto.getSkillIds());
        }

        List<MemberAssignment> members = null;
        if (dto.hasField("members")) {
            if (dto.getMembers() == null) {
                throw new RequestValidationException(
                        "members must be an array; use [] to remove all members");
            }
            members = resolveMembers(dto.getMembers());
        }

        project.setProjectTitle(title);
        project.setDescription(description);
        project.setGithubUrl(githubUrl);
        project.setOwner(owner);
        if (techStack != null) {
            project.setTechStack(techStack);
        }
        if (members != null) {
            applyMembers(project, members);
        }

        Project saved = projectRepository.saveAndFlush(project);
        return ProjectResponseDTO.from(saved);
    }

    /**
     * Validates a requested members list and resolves each developerId through
     * DeveloperRepository before any mutation happens.
     *   400 - null list/entry, missing or non-positive developerId, null role
     *   409 - the same developer appears twice in the list
     *   404 - a developerId does not exist
     */
    private List<MemberAssignment> resolveMembers(List<ProjectMemberRequestDTO> requests) {
        if (requests == null) {
            throw new RequestValidationException(
                    "members must be an array; use [] to remove all members");
        }
        Set<Long> seenDeveloperIds = new HashSet<>();
        List<MemberAssignment> assignments = new ArrayList<>();
        for (ProjectMemberRequestDTO request : requests) {
            if (request == null || request.getDeveloperId() == null || request.getDeveloperId() <= 0) {
                throw new RequestValidationException(
                        "Each member needs a positive developerId");
            }
            if (request.getRole() == null) {
                throw new RequestValidationException(
                        "Each member needs a role; omit role to default to CONTRIBUTOR");
            }
            if (!seenDeveloperIds.add(request.getDeveloperId())) {
                throw new DuplicateResourceException("ProjectMember",
                        "developer id '" + request.getDeveloperId() + "' in the members list");
            }
            assignments.add(new MemberAssignment(
                    findDeveloperOrThrow(request.getDeveloperId()), request.getRole()));
        }
        return assignments;
    }

    /**
     * Reconciles the project's membership rows with the resolved assignments:
     *   - rows for developers no longer requested are removed (orphanRemoval);
     *   - rows for developers still requested are kept and only their role is
     *     updated, preserving the membership id and original joinedAt;
     *   - new developers get a fresh ProjectMember row.
     */
    private void applyMembers(Project project, List<MemberAssignment> assignments) {
        Set<Long> requestedIds = new HashSet<>();
        for (MemberAssignment assignment : assignments) {
            requestedIds.add(assignment.developer().getDeveloperId());
        }

        project.getMembers().removeIf(member ->
                member.getDeveloper() == null
                        || !requestedIds.contains(member.getDeveloper().getDeveloperId()));

        for (MemberAssignment assignment : assignments) {
            Long developerId = assignment.developer().getDeveloperId();
            ProjectMember existing = project.getMembers().stream()
                    .filter(member -> member.getDeveloper() != null
                            && developerId.equals(member.getDeveloper().getDeveloperId()))
                    .findFirst()
                    .orElse(null);
            if (existing == null) {
                project.getMembers().add(
                        new ProjectMember(assignment.developer(), project, assignment.role()));
            } else {
                existing.setRole(assignment.role());
            }
        }
    }

    private Project findProjectOrThrow(Long id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
    }

    private Developer findDeveloperOrThrow(Long developerId) {
        if (developerId == null) {
            throw new RequestValidationException("developerId must not be null");
        }
        return developerRepository.findById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer", "id", developerId));
    }

    /** Required text (projectTitle, description): null/blank -> 400, stored trimmed. */
    private static String requiredText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new RequestValidationException(field + " must not be null or blank");
        }
        return value.trim();
    }

    /** Optional text (githubUrl): null or blank means "no value" (null), stored trimmed. */
    private static String optionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
