package com.example.backend.mapper;

import org.mapstruct.Named;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@Component
public class ImageUrlResolver {

    @Named("publicImageUrl")
    public String publicImageUrl(String imagePath) {
        if (imagePath == null || imagePath.startsWith("http://") || imagePath.startsWith("https://")) {
            return imagePath;
        }

        String fileName = imagePath.startsWith("poolpro_uploads/")
                ? imagePath.substring("poolpro_uploads/".length())
                : imagePath;

        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/poolpro_uploads/")
                .path(fileName)
                .toUriString();
    }
}