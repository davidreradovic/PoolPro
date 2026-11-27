package com.example.backend.mapper;

import com.example.backend.dto.PublicProjectResponse;
import com.example.backend.entity.Project;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import java.util.List;

@Mapper(config = CentralMapperConfig.class, componentModel = "spring") // Dodaj uses = {TaskPhotoMapper.class} ukoliko imaš kreiran maper za fotografije zadataka/projekata
public interface PublicProjectMapper {

    @Mapping(target = "photos", ignore = true) // Fotografije se učitavaju i mapiraju naknadno u servisu
    PublicProjectResponse toResponse(Project project);

    List<PublicProjectResponse> toResponseList(List<Project> projects);
}