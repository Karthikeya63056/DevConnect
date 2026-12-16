package com.devconnect.DevConnect.dto.project;

import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Request body for PATCH /api/v1/projects/{id} - partial update.
 *
 * SEMANTICS (also documented in README):
 *   - A field that is OMITTED in the JSON body is left unchanged.
 *   - A field sent as JSON null IS distinguished from an omitted field: every
 *     setter records its field name in suppliedFields.
 *       * Optional field githubUrl sent as null is CLEARED.
 *       * Required fields (projectTitle, description, ownerId) sent as null or
 *         blank are rejected with 400.
 *       * members / skillIds sent as null are rejected with 400; send [] to
 *         clear the list.
 *   - members, when present, replaces the whole membership list (existing
 *     rows keep their id and joinedAt when only their role changes).
 *   - skillIds, when present, replaces the whole tech stack.
 */
public class PatchProjectRequestDTO {

    private final Set<String> suppliedFields = new HashSet<>();

    @Size(max = 150, message = "Project title must not exceed 150 characters")
    private String projectTitle;

    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @URL(message = "Please enter a valid URL")
    private String githubUrl;

    private Long ownerId;

    private List<Long> skillIds;

    private List<ProjectMemberRequestDTO> members;

    public PatchProjectRequestDTO() {}

    public String getProjectTitle() {
        return projectTitle;
    }

    public void setProjectTitle(String projectTitle) {
        this.projectTitle = projectTitle;
        suppliedFields.add("projectTitle");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        suppliedFields.add("description");
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
        suppliedFields.add("githubUrl");
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        suppliedFields.add("ownerId");
    }

    public List<Long> getSkillIds() {
        return skillIds;
    }

    public void setSkillIds(List<Long> skillIds) {
        this.skillIds = skillIds;
        suppliedFields.add("skillIds");
    }

    public List<ProjectMemberRequestDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberRequestDTO> members) {
        this.members = members;
        suppliedFields.add("members");
    }

    /** True when the JSON body contained this field, even with a null value. */
    public boolean hasField(String field) {
        return suppliedFields.contains(field);
    }
}
