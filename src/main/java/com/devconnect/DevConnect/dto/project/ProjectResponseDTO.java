package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.dto.developer.DeveloperSummaryDTO;
import com.devconnect.DevConnect.dto.skill.SkillResponseDTO;
import com.devconnect.DevConnect.model.Project;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * Response contract for Project: used for single-object AND list endpoints.
 *
 * Related records are represented by bounded summaries:
 *   owner     → DeveloperSummaryDTO { id, name }
 *   techStack → List<SkillResponseDTO> { id, name, category }
 * ProjectMember rows are not exposed as an entity graph; only their count.
 */
public class ProjectResponseDTO {

    private Long projectId;
    private String projectTitle;
    private String description;
    private String githubUrl;
    private DeveloperSummaryDTO owner;
    private List<SkillResponseDTO> techStack;
    private int memberCount;
    private LocalDateTime createdAt;

    public ProjectResponseDTO() {}

    public static ProjectResponseDTO from(Project project) {
        ProjectResponseDTO dto = new ProjectResponseDTO();
        dto.projectId = project.getProjectId();
        dto.projectTitle = project.getProjectTitle();
        dto.description = project.getDescription();
        dto.githubUrl = project.getGithubUrl();
        dto.owner = project.getOwner() == null ? null : DeveloperSummaryDTO.from(project.getOwner());

        if (project.getTechStack() != null) {
            dto.techStack = project.getTechStack()
                    .stream()
                    .map(SkillResponseDTO::from)
                    .sorted(Comparator.comparing(SkillResponseDTO::getName,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                    .toList();
        } else {
            dto.techStack = List.of();
        }

        dto.memberCount = project.getMembers() == null ? 0 : project.getMembers().size();
        dto.createdAt = project.getCreatedAt();
        return dto;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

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

    public DeveloperSummaryDTO getOwner() {
        return owner;
    }

    public void setOwner(DeveloperSummaryDTO owner) {
        this.owner = owner;
    }

    public List<SkillResponseDTO> getTechStack() {
        return techStack;
    }

    public void setTechStack(List<SkillResponseDTO> techStack) {
        this.techStack = techStack;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
