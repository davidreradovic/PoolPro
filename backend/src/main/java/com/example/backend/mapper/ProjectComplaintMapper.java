package com.example.backend.mapper;

import com.example.backend.dto.ProjectComplaintResponse;
import com.example.backend.entity.ProjectComplaint;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring")
public interface ProjectComplaintMapper {

    @Mapping(source = "project.idProject", target = "projectId")
    @Mapping(source = "project.title", target = "projectTitle")
    @Mapping(source = "project.client.idClient", target = "clientUserId") // Prilagodi putanju ako je klijent drugačije povezan na Project
    @Mapping(source = "project.client.user.username", target = "clientUsername")
    @Mapping(expression = "java(projectComplaint.getProject().getClient().getUser().getFirstName() + \" \" + projectComplaint.getProject().getClient().getUser().getLastName())", target = "clientName")
    ProjectComplaintResponse toResponse(ProjectComplaint projectComplaint);

    List<ProjectComplaintResponse> toResponseList(List<ProjectComplaint> projectComplaints);
}