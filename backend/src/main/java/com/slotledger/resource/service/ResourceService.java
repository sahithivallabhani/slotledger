package com.slotledger.resource.service;

import com.slotledger.common.error.SlotLedgerException;
import com.slotledger.resource.domain.Resource;
import com.slotledger.resource.dto.CreateResourceRequest;
import com.slotledger.resource.dto.ResourceResponse;
import com.slotledger.resource.dto.UpdateResourceRequest;
import com.slotledger.resource.repository.ResourceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceService {

    private static final Logger log = LoggerFactory.getLogger(ResourceService.class);

    private final ResourceRepository resourceRepository;

    public ResourceService(ResourceRepository resourceRepository) {
        this.resourceRepository = resourceRepository;
    }

    @Transactional
    public ResourceResponse create(CreateResourceRequest request) {
        String normalizedCode = request.code().trim().toUpperCase();
        if (resourceRepository.existsByCode(normalizedCode)) {
            throw new SlotLedgerException(
                    HttpStatus.CONFLICT,
                    "RESOURCE_CODE_EXISTS",
                    "A resource with code '" + normalizedCode + "' already exists");
        }

        Resource saved = resourceRepository.save(new Resource(
                normalizedCode,
                request.name().trim(),
                request.description(),
                request.defaultCapacity()));
        log.info("Created resource id={} code={}", saved.getId(), saved.getCode());
        return ResourceResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<ResourceResponse> list(Boolean active, String query, Pageable pageable) {
        String searchPattern = (query == null || query.isBlank())
                ? null
                : "%" + query.trim().toLowerCase() + "%";
        return resourceRepository.searchResources(active, searchPattern, pageable)
                .map(ResourceResponse::from);
    }

    @Transactional(readOnly = true)
    public ResourceResponse getById(Long id) {
        Resource resource = findResourceOrThrow(id);
        return ResourceResponse.from(resource);
    }

    @Transactional
    public ResourceResponse update(Long id, UpdateResourceRequest request) {
        Resource resource = findResourceOrThrow(id);
        if (request.name() != null) {
            resource.setName(request.name().trim());
        }
        if (request.description() != null) {
            resource.setDescription(request.description());
        }
        if (request.defaultCapacity() != null) {
            resource.setDefaultCapacity(request.defaultCapacity());
        }
        if (request.active() != null) {
            resource.setActive(request.active());
        }
        Resource saved = resourceRepository.save(resource);
        log.info("Updated resource id={} active={}", saved.getId(), saved.isActive());
        return ResourceResponse.from(saved);
    }

    private Resource findResourceOrThrow(Long id) {
        return resourceRepository.findById(id)
                .orElseThrow(() -> new SlotLedgerException(
                        HttpStatus.NOT_FOUND,
                        "RESOURCE_NOT_FOUND",
                        "Resource not found: " + id));
    }
}