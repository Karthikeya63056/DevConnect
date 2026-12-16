package com.devconnect.DevConnect.dto.project;

import com.devconnect.DevConnect.model.ProjectMemberRole;

/**
 * One membership entry in a project create / PUT / PATCH request.
 *
 * developerId must reference an existing Developer. role defaults to
 * CONTRIBUTOR when omitted; an explicit null is rejected with 400.
 */
public class ProjectMemberRequestDTO {

    private Long developerId;

    private ProjectMemberRole role = ProjectMemberRole.CONTRIBUTOR;

    public ProjectMemberRequestDTO() {}

    public Long getDeveloperId() {
        return developerId;
    }

    public void setDeveloperId(Long developerId) {
        this.developerId = developerId;
    }

    public ProjectMemberRole getRole() {
        return role;
    }

    public void setRole(ProjectMemberRole role) {
        this.role = role;
    }
}
