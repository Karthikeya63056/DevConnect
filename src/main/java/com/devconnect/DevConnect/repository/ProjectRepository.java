package com.devconnect.DevConnect.repository;

import com.devconnect.DevConnect.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    /**
     * Skill-based project search.
     * DISTINCT: a project with several skills would otherwise be returned once
     * per matching skill row produced by the join.
     */
    @Query("""
            SELECT DISTINCT p FROM Project p
            JOIN p.techStack s
            WHERE LOWER(s.name) = LOWER(:skillName)
            ORDER BY p.projectId
            """)
    List<Project> getProjectsBySkill(@Param("skillName") String skillName);

    /**
     * Projects a developer is involved in, using BOTH relationships of the
     * model: ownership (Project.owner) and membership (ProjectMember).
     *
     * DISTINCT is mandatory here — the LEFT JOIN on the members collection
     * produces one row per membership, so a developer who owns a project and
     * is also recorded as a member of it would otherwise receive it twice.
     */
    @Query("""
            SELECT DISTINCT p FROM Project p
            LEFT JOIN p.members m
            WHERE p.owner.developerId = :developerId
               OR m.developer.developerId = :developerId
            ORDER BY p.projectId
            """)
    List<Project> getProjectsByDeveloperId(@Param("developerId") Long developerId);

}
