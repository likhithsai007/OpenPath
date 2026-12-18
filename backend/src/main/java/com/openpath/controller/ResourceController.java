package com.openpath.controller;

import com.openpath.dto.resource.ResourceCreateRequest;
import com.openpath.dto.resource.ResourceResponse;
import com.openpath.entity.enums.ResourceFormat;
import com.openpath.entity.enums.ResourceLevel;
import com.openpath.service.ResourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resources")
@RequiredArgsConstructor
public class ResourceController {
    private final ResourceService resourceService;

    @PostMapping
    public ResponseEntity<ResourceResponse> create(@Valid @RequestBody ResourceCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceService.create(request));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResourceResponse> upload(
            @Valid @ModelAttribute com.openpath.dto.resource.ResourceUploadRequest request,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resourceService.createUploaded(request, file));
    }

    @GetMapping
    public Page<ResourceResponse> search(@RequestParam(required = false) String language,
                                        @RequestParam(required = false) String topic,
                                        @RequestParam(required = false) ResourceLevel level,
                                        @RequestParam(required = false) ResourceFormat format,
                                        @RequestParam(required = false) Integer maxDuration,
                                        @RequestParam(required = false) Boolean lowBandwidth,
                                        @RequestParam(required = false) String q,
                                        @PageableDefault(size = 12, sort = "createdAt") Pageable pageable) {
        return resourceService.search(language, topic, level, format, maxDuration, lowBandwidth, q, pageable);
    }

    @GetMapping("/{id}")
    public ResourceResponse get(@PathVariable Long id) { return resourceService.get(id); }

    @GetMapping("/{id}/file")
    public ResponseEntity<org.springframework.core.io.Resource> file(@PathVariable Long id) {
        ResourceService.FileDownload download = resourceService.download(id);
        MediaType contentType;
        try { contentType = MediaType.parseMediaType(download.contentType()); }
        catch (InvalidMediaTypeException ignored) { contentType = MediaType.APPLICATION_OCTET_STREAM; }
        String disposition = download.originalFilename() != null && download.originalFilename().toLowerCase().endsWith(".pdf") ? "inline" : "attachment";
        return ResponseEntity.ok().contentType(contentType).header(HttpHeaders.CONTENT_DISPOSITION,
                disposition + "; filename*=UTF-8''" + java.net.URLEncoder.encode(download.originalFilename(), java.nio.charset.StandardCharsets.UTF_8).replace("+", "%20"))
                .body(download.file());
    }

    @PostMapping("/{id}/submit")
    public ResourceResponse submit(@PathVariable Long id) { return resourceService.submit(id); }

    @PostMapping("/{id}/publish")
    public ResourceResponse publish(@PathVariable Long id) { return resourceService.publish(id); }

    @GetMapping("/mine")
    public Page<ResourceResponse> mine(@PageableDefault(size = 20, sort = "updatedAt") Pageable pageable) {
        return resourceService.mine(pageable);
    }

    @GetMapping("/review-queue")
    public Page<ResourceResponse> reviewQueue(@PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return resourceService.reviewQueue(pageable);
    }
}
