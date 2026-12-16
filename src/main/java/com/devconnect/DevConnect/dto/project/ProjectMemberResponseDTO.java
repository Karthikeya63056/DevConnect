package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectMember;
import com.devconnect.DevConnect.model.ProjectMemberRole;

import java.time.LocalDateTime;

/**
 * Bounded summary of a ProjectMember embedded in ProjectResponseDTO.
 * Exposes the developer as id + name only; never the member entity's
 * project/developer associations.
 */
public class ProjectMemberResponseDTO {

    private Long developerId;
    private String name;
    private ProjectMemberRole role;
    private LocalDateTime joinedAt;

    public ProjectMemberResponseDTO() {}

    public static ProjectMemberResponseDTO from(ProjectMember member) {
        ProjectMemberResponseDTO dto = new ProjectMemberResponseDTO();
        if (member.getDeveloper() != null) {
            dto.developerId = member.getDeveloper().getDeveloperId();
            dto.name = member.getDeveloper().getName();
        }
        dto.role = member.getRole();
        dto.joinedAt = member.getJoinedAt();
        return dto;
    }

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ProjectMemberRole getRole() {
        return role;
    }

    public void setRole(ProjectMemberRole role) {
        this.role = role;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}
