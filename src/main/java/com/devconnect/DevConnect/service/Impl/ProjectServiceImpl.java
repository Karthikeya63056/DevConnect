package com.devconnect.DevConnect.service.Impl;

import com.devconnect.DevConnect.model.Project;
import com.devconnect.DevConnect.service.ProjectService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ProjectServiceImpl implements ProjectService {
    @Override
    public List<Project> getAllProjects() {
        return List.of();
    }

    @Override
    public Project getProjectById(Long id) {
        return null;
    }

    @Override
    public List<Project> getProjectsBySkill(String skill) {
        return List.of();
    }

    @Override
    public List<Project> getProjectsByDeveloperId(Long id) {
        return List.of();
    }

    @Override
    public Project createProject(Project project) {
        return null;
    }

    @Override
    public Project replaceProject(Long id, Project project) {
        return null;
    }

    @Override
    public Project updateProject(Long id, Map<String, Object> updatedValues) {
        return null;
    }
}
