package com.openpath.service;

import com.openpath.dto.resource.ResourceCreateRequest;
import com.openpath.dto.resource.ResourceResponse;
import com.openpath.entity.LearningResource;
import com.openpath.entity.ResourceViewEvent;
import com.openpath.entity.enums.ResourceStatus;
import com.openpath.entity.enums.UserRole;
import com.openpath.exception.BusinessRuleException;
import com.openpath.exception.ResourceNotFoundException;
import com.openpath.repository.LearningResourceRepository;
import com.openpath.repository.ResourceViewEventRepository;
import com.openpath.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URISyntaxException;

@Service
@RequiredArgsConstructor
public class ResourceService {
    private final LearningResourceRepository resourceRepository;
    private final ResourceViewEventRepository viewEventRepository;
    private final FileStorageService fileStorageService;

    @Transactional
    public ResourceResponse create(ResourceCreateRequest request) {
        validateUrl(request.url());
        validateJson(request.accessibilityAttrs());
        LearningResource saved = resourceRepository.save(LearningResource.builder()
                .contributorId(SecurityUtils.principal().getId())
                .title(request.title().trim()).topic(request.topic().trim()).language(request.language().trim().toLowerCase())
                .level(request.level()).format(request.format()).durationMinutes(request.durationMinutes())
                .url(request.url().trim()).fileSizeMb(request.fileSizeMb()).lowBandwidth(Boolean.TRUE.equals(request.lowBandwidth()))
                .accessibilityAttrs(request.accessibilityAttrs()).status(ResourceStatus.DRAFT).build());
        return toResponse(saved);
    }

    @Transactional
    public ResourceResponse createUploaded(com.openpath.dto.resource.ResourceUploadRequest request, MultipartFile file) {
        validateJson(request.accessibilityAttrs());
        FileStorageService.StoredFile stored = fileStorageService.store(file, request.format());
        try {
            LearningResource saved = resourceRepository.save(LearningResource.builder()
                    .contributorId(SecurityUtils.principal().getId())
                    .title(request.title().trim()).topic(request.topic().trim()).language(request.language().trim().toLowerCase())
                    .level(request.level()).format(request.format()).durationMinutes(request.durationMinutes())
                    .url("uploaded://" + stored.storageKey()).fileSizeMb(BigDecimal.valueOf(stored.sizeBytes()).divide(BigDecimal.valueOf(1024 * 1024L), 2, java.math.RoundingMode.HALF_UP))
                    .lowBandwidth(Boolean.TRUE.equals(request.lowBandwidth())).accessibilityAttrs(request.accessibilityAttrs())
                    .storageKey(stored.storageKey()).originalFilename(stored.originalFilename()).contentType(stored.contentType())
                    .uploadedFile(true).status(ResourceStatus.DRAFT).build());
            return toResponse(saved);
        } catch (RuntimeException ex) {
            fileStorageService.deleteQuietly(stored.storageKey());
            throw ex;
        }
    }

    @Transactional
    public ResourceResponse submit(Long id) {
        LearningResource resource = find(id);
        requireContributor(resource);
        if (resource.getStatus() != ResourceStatus.DRAFT && resource.getStatus() != ResourceStatus.CHANGES_REQUESTED) {
            throw new BusinessRuleException("Only draft resources can be submitted");
        }
        validateResourceSource(resource);
        validateJson(resource.getAccessibilityAttrs());
        resource.setStatus(ResourceStatus.SUBMITTED);
        return toResponse(resourceRepository.save(resource));
    }

    @Transactional(readOnly = true)
    public Page<ResourceResponse> search(String language, String topic, com.openpath.entity.enums.ResourceLevel level,
                                         com.openpath.entity.enums.ResourceFormat format, Integer maxDuration,
                                         Boolean lowBandwidth, String query, Pageable pageable) {
        Specification<LearningResource> spec = (root, q, cb) -> cb.equal(root.get("status"), ResourceStatus.PUBLISHED);
        if (language != null && !language.isBlank()) spec = spec.and((r,q,cb) -> cb.equal(r.get("language"), language.toLowerCase()));
        if (topic != null && !topic.isBlank()) spec = spec.and((r,q,cb) -> cb.like(cb.lower(r.get("topic")), "%" + topic.toLowerCase() + "%"));
        if (level != null) spec = spec.and((r,q,cb) -> cb.equal(r.get("level"), level));
        if (format != null) spec = spec.and((r,q,cb) -> cb.equal(r.get("format"), format));
        if (maxDuration != null) spec = spec.and((r,q,cb) -> cb.lessThanOrEqualTo(r.get("durationMinutes"), maxDuration));
        if (lowBandwidth != null) spec = spec.and((r,q,cb) -> cb.equal(r.get("lowBandwidth"), lowBandwidth));
        if (query != null && !query.isBlank()) spec = spec.and((r,q,cb) -> cb.or(
                cb.like(cb.lower(r.get("title")), "%" + query.toLowerCase() + "%"),
                cb.like(cb.lower(r.get("topic")), "%" + query.toLowerCase() + "%")));
        return resourceRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ResourceResponse> mine(Pageable pageable) {
        return resourceRepository.findByContributorId(SecurityUtils.principal().getId(), pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ResourceResponse> reviewQueue(Pageable pageable) {
        return resourceRepository.findByStatus(ResourceStatus.SUBMITTED, pageable).map(this::toResponse);
    }

    @Transactional
    public ResourceResponse get(Long id) {
        LearningResource resource = find(id);
        if (resource.getStatus() != ResourceStatus.PUBLISHED && !canAccessUnpublished(resource)) {
            throw new ResourceNotFoundException("Published resource not found");
        }
        viewEventRepository.save(ResourceViewEvent.builder().resourceId(id)
                .userId(currentUserIdOrNull()).build());
        return toResponse(resource);
    }

    @Transactional
    public ResourceResponse publish(Long id) {
        LearningResource resource = find(id);
        if (resource.getStatus() != ResourceStatus.APPROVED) throw new BusinessRuleException("Resource must be approved before publication");
        resource.setStatus(ResourceStatus.PUBLISHED);
        return toResponse(resourceRepository.save(resource));
    }

    public LearningResource find(Long id) {
        return resourceRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Resource not found: " + id));
    }
    public ResourceResponse toResponse(LearningResource r) {
        String resourceUrl = Boolean.TRUE.equals(r.getUploadedFile()) ? "/api/resources/" + r.getId() + "/file" : r.getUrl();
        return new ResourceResponse(r.getId(), r.getContributorId(), r.getTitle(), r.getTopic(), r.getLanguage(), r.getLevel(), r.getFormat(), r.getDurationMinutes(), resourceUrl, r.getFileSizeMb(), r.getLowBandwidth(), r.getAccessibilityAttrs(), r.getStatus(), r.getCreatedAt(), r.getUpdatedAt(), r.getOriginalFilename(), r.getContentType(), r.getUploadedFile());
    }

    @Transactional(readOnly = true)
    public FileDownload download(Long id) {
        LearningResource resource = find(id);
        if (!Boolean.TRUE.equals(resource.getUploadedFile())) {
            throw new ResourceNotFoundException("This resource is an external link");
        }
        if (resource.getStatus() != ResourceStatus.PUBLISHED && !canAccessUnpublished(resource)) {
            throw new ResourceNotFoundException("Published resource not found");
        }
        org.springframework.core.io.Resource file = fileStorageService.load(resource.getStorageKey());
        return new FileDownload(file, resource.getOriginalFilename(), resource.getContentType());
    }
    private void requireContributor(LearningResource resource) {
        if (!resource.getContributorId().equals(SecurityUtils.principal().getId())) throw new com.openpath.exception.ForbiddenOperationException("Only the contributor can update this resource");
    }
    private boolean canAccessUnpublished(LearningResource resource) {
        try {
            var principal = SecurityUtils.principal();
            return principal.getRole() == UserRole.REVIEWER || principal.getId().equals(resource.getContributorId());
        } catch (RuntimeException ignored) {
            return false;
        }
    }
    private void validateResourceSource(LearningResource resource) {
        if (Boolean.TRUE.equals(resource.getUploadedFile())) {
            fileStorageService.load(resource.getStorageKey());
        } else {
            validateUrl(resource.getUrl());
        }
    }
    private Long currentUserIdOrNull() {
        try { return SecurityUtils.principal().getId(); } catch (RuntimeException ignored) { return null; }
    }
    private void validateUrl(String value) {
        try { URI uri = new URI(value); if (uri.getScheme() == null || (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme())) || uri.getHost() == null) throw new Exception(); }
        catch (URISyntaxException | RuntimeException ex) { throw new BusinessRuleException("URL must be a valid HTTP or HTTPS link"); }
        catch (Exception ex) { throw new BusinessRuleException("URL must be a valid HTTP or HTTPS link"); }
    }
    private void validateJson(String value) { try { new com.fasterxml.jackson.databind.ObjectMapper().readTree(value); } catch (Exception ex) { throw new BusinessRuleException("Accessibility attributes must be valid JSON"); } }

    public record FileDownload(org.springframework.core.io.Resource file, String originalFilename, String contentType) {}
}
