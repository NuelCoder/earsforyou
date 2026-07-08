package com.therapy.earsforyou.model.dtos;

import com.therapy.earsforyou.enums.ResourceType;
import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class EmergencyDashboardResponse {

    // Top-Level Metrics
    private long totalHotlines;
    private long totalWebsites;
    private long totalClinics;
    private long activeCountriesCount;

    // The actual list of cards
    private List<ResourceDTO> resources;

    @Data
    @Builder
    public static class ResourceDTO {
        private Long id;
        private String name;
        private String country;
        private ResourceType resourceType;
        private String contactInfo;
        private boolean active;
    }
}