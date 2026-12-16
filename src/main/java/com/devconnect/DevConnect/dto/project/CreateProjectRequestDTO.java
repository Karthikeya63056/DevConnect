package com.devconnect.DevConnect.dto.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.ArrayList;
import java.util.List;

/**
 * Request body for POST /api/v1/projects.
 * Relationships are referenced by ID (ownerId, skillIds, members[].developerId)
 * - never by embedding entities. Server-managed values (projectId, createdAt)
 * are absent.
 */
public class CreateProjectRequestDTO {

    @NotBlank(message = "Project title is required and must not be blank")
    @Size(max = 150, message = "Project title must not exceed 150 characters")
    private String projectTitle;

    @NotBlank(message = "Description is required and must not be blank")
    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @URL(message = "Please enter a valid URL")
    private String githubUrl;

    @NotNull(message = "ownerId is required")
    private Long ownerId;

    /** Optional skill IDs from GET /api/v1/skills; unknown IDs yield 404. */
    private List<Long> skillIds;

    /**
     * Optional memberships. Omitted means "no members"; each entry needs an
     * existing developerId and a role (defaults to CONTRIBUTOR). An explicit
     * null is rejected - send [] for no members.
     */
    private List<ProjectMemberRequestDTO> members = new ArrayList<>();

    public CreateProjectRequestDTO() {}

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
    }
}
