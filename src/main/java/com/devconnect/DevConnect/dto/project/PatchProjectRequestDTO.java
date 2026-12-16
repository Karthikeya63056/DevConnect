package com.devconnect.DevConnect.dto.project;

import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.List;

/**
 * Request body for PATCH /api/v1/projects/{id} — partial update.
 *
 * SEMANTICS (also documented in README):
 *   - Omitted fields are left unchanged.
 *   - JSON null is treated the same as omitted (no change); this DTO uses
 *     plain nullable fields, so the service cannot distinguish the two.
 *   - PATCH therefore cannot clear a value; use PUT for that.
 *   - skillIds, when present, replaces the whole tech stack; [] clears it.
 */
public class PatchProjectRequestDTO {

    @Size(max = 150, message = "Project title must not exceed 150 characters")
    private String projectTitle;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @URL(message = "Please enter a valid URL")
    private String githubUrl;

    private Long ownerId;

    private List<Long> skillIds;

    public PatchProjectRequestDTO() {}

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
}
