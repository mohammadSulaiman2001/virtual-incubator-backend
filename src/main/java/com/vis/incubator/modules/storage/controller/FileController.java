package com.vis.incubator.modules.storage.controller;

import com.vis.incubator.modules.storage.service.FileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping({"/api/v1/files", "/api/files"})
public class FileController {

    private final FileStorageService fileStorageService;

    public FileController(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    /**
     * Streams or serves static files (photos, pitch decks, PDFs) safely.
     * Content type is dynamically detected based on file extension.
     */
    @GetMapping("/{subDirectory}/{fileName:.+}")
    public ResponseEntity<Resource> getFile(
            @PathVariable("subDirectory") String subDirectory,
            @PathVariable("fileName") String fileName) {

        Resource resource = fileStorageService.loadFileAsResource(subDirectory, fileName);
        MediaType mediaType = MediaTypeFactory.getMediaType(resource)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
