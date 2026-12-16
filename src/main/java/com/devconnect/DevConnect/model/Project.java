package com.devconnect.DevConnect.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long projectId;

    @Column(name = "project_title", nullable = false)
    private String projectTitle;

    @Column(name = "description", nullable = false)
    private String description;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "project_tech_stack",
            joinColumns = @JoinColumn(name = "project_id"),
            inverseJoinColumns = @JoinColumn(name = "skill_id")
    )
    private List<Skill> techStack = new ArrayList<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id", nullable = false)
    private Developer owner;

    @Column(name = "github_url")
    private String githubUrl;

    /**
     * Membership rows. orphanRemoval=true makes removing a ProjectMember from
     * this list delete the row when the project is flushed, so replacing the
     * membership list through PUT / PATCH really removes memberships that are
     * no longer requested.
     */
    @OneToMany(mappedBy = "project", cascade = CascadeType.ALL, orphanRemoval = true)
    @JsonIgnore
    private List<ProjectMember> members = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        // Microsecond precision matches what the database stores, so createdAt
        // in a 201 response equals createdAt on later GETs.
        this.createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }


    public Project() {}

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

    public List<Skill> getTechStack() {
        return techStack;
    }

    /**
     * Full replacement of the tech stack.
     * The starter appended to the existing list, which duplicated every skill
     * on each PUT / PATCH. Updates must replace, not accumulate.
     */
    public void setTechStack(List<Skill> techStack) {
        if(this.techStack == null){
            this.techStack = new ArrayList<>();
        }
        this.techStack.clear();
        if(techStack != null){
            this.techStack.addAll(techStack);
        }
    }

    public Developer getOwner() {
        return owner;
    }

    public void setOwner(Developer owner) {
        this.owner = owner;
    }

    public String getGithubUrl() {
        return githubUrl;
    }

    public void setGithubUrl(String githubUrl) {
        this.githubUrl = githubUrl;
    }

    public List<ProjectMember> getMembers() {
        return members;
    }

    public void addMembers(List<ProjectMember> members) {
        if(members == null || members.isEmpty()){
            return;
        }

        if(this.members == null){
            this.members = new ArrayList<>();
        }
        this.members.addAll(members);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
