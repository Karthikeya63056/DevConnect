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
 *   owner     -> DeveloperSummaryDTO { id, name }
 *   techStack -> List<SkillResponseDTO> { id, name, category }
 *   members   -> List<ProjectMemberResponseDTO> { developerId, name, role, joinedAt }
 * ProjectMember rows are exposed as small summaries, never as an entity graph;
 * memberCount is kept as a convenience equal to members.size().
 */
public class ProjectResponseDTO {

    private Long projectId;
    private String projectTitle;
    private String description;
    private String githubUrl;
    private DeveloperSummaryDTO owner;
    private List<SkillResponseDTO> techStack;
    private List<ProjectMemberResponseDTO> members;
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

        if (project.getMembers() != null) {
            dto.members = project.getMembers()
                    .stream()
                    .sorted(Comparator.comparing(
                            member -> member.getDeveloper() == null ? null : member.getDeveloper().getDeveloperId(),
                            Comparator.nullsLast(Long::compareTo)))
                    .map(ProjectMemberResponseDTO::from)
                    .toList();
        } else {
            dto.members = List.of();
        }
        dto.memberCount = dto.members.size();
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

    public List<ProjectMemberResponseDTO> getMembers() {
        return members;
    }

    public void setMembers(List<ProjectMemberResponseDTO> members) {
        this.members = members;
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
