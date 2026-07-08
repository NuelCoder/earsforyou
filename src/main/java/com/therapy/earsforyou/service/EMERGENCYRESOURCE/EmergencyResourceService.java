package com.therapy.earsforyou.service.EMERGENCYRESOURCE;

import com.therapy.earsforyou.enums.ResourceType;
import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.EmergencyDashboardResponse;
import com.therapy.earsforyou.model.entities.EmergencyResource;
import com.therapy.earsforyou.repositories.EmergencyResourceRepository;
import com.therapy.earsforyou.service.SYSTEMCONFIGURATION.SystemConfigurationService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmergencyResourceService {

    private static final Logger log = LoggerFactory.getLogger(EmergencyResourceService.class);
    private final EmergencyResourceRepository resourceRepository;


    private final SystemConfigurationService configService;


    public EmergencyDashboardResponse getDashboardData() {
        // 1. Fetch Metrics
        long hotlines = resourceRepository.countByResourceTypeAndActiveTrue(ResourceType.HOTLINE);
        long websites = resourceRepository.countByResourceTypeAndActiveTrue(ResourceType.WEBSITE);
        long clinics = resourceRepository.countByResourceTypeAndActiveTrue(ResourceType.CLINIC);
        long countries = resourceRepository.countDistinctActiveCountries();

        // 2. Fetch the Cards
        List<EmergencyResource> rawResources = resourceRepository.findAllByOrderByCountryAscNameAsc();

        List<EmergencyDashboardResponse.ResourceDTO> dtos = rawResources.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());

        // 3. Build Response
        return EmergencyDashboardResponse.builder()
                .totalHotlines(hotlines)
                .totalWebsites(websites)
                .totalClinics(clinics)
                .activeCountriesCount(countries)
                .resources(dtos)
                .build();
    }

    /**
     * Allows Admins to add new resources via the blue "+ Add Resource" button.
     */
    public EmergencyDashboardResponse.ResourceDTO addResource(EmergencyDashboardResponse.ResourceDTO request, String adminEmail) {
        EmergencyResource newResource = EmergencyResource.builder()
                .name(request.getName())
                .country(request.getCountry())
                .resourceType(request.getResourceType() != null ? request.getResourceType() : ResourceType.HOTLINE)
                .contactInfo(request.getContactInfo())
                .active(true)
                .build();

        EmergencyResource saved = resourceRepository.save(newResource);

        // Secure Audit Logging
        configService.logAdminAction(adminEmail, "ADDED_RESOURCE", saved.getName() + " (" + saved.getCountry() + ")");

        return mapToDTO(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    public List<EmergencyResource> getAllEmergencyResources() {
        return resourceRepository.findAll();
    }

    /**
     * Allows Admins to edit an existing resource if a phone number or website changes.
     */
    public EmergencyDashboardResponse.ResourceDTO updateEmergencyResource(Long id, EmergencyDashboardResponse.ResourceDTO updatedData, String currentAdminEmail) {
        EmergencyResource existing = resourceRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Resource not found."));

        existing.setName(updatedData.getName());
        existing.setContactInfo(updatedData.getContactInfo());
        existing.setResourceType(updatedData.getResourceType() != null ? updatedData.getResourceType() : existing.getResourceType());
        existing.setCountry(updatedData.getCountry());

        // Allow activating/deactivating a resource without deleting it
        existing.setActive(updatedData.isActive());

        EmergencyResource saved = resourceRepository.save(existing);

        configService.logAdminAction(currentAdminEmail, "UPDATED_RESOURCE", "Resource ID: " + id);
        return mapToDTO(saved);
    }

    /**
     * Permanently deletes a resource from the database.
     */
    public void deleteEmergencyResource(Long id, String currentAdminEmail) {
        EmergencyResource existing = resourceRepository.findById(id)
                .orElseThrow(() -> new BadRequestException("Resource not found."));

        String resourceName = existing.getName();
        resourceRepository.deleteById(id);

        configService.logAdminAction(currentAdminEmail, "DELETED_RESOURCE", resourceName);
    }

    private EmergencyDashboardResponse.ResourceDTO mapToDTO(EmergencyResource r) {
        return EmergencyDashboardResponse.ResourceDTO.builder()
                .id(r.getId())
                .name(r.getName())
                .country(r.getCountry())
                .resourceType(r.getResourceType())
                .contactInfo(r.getContactInfo())
                .active(r.isActive())
                .build();
    }
}
