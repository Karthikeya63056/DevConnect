package com.devconnect.DevConnect.service;

import com.devconnect.DevConnect.model.Project;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

public interface ProjectService {

    public List<Project> getAllProjects();

    public Project getProjectById(Long id);

    public List<Project> getProjectsBySkill( String skill);

    public List<Project> getProjectsByDeveloperId( Long id);

    public Project createProject(Project project);

    public Project replaceProject(Long id, Project project);

    public Project updateProject(Long id, Map<String, Object> updatedValues);

}
