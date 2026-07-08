package com.therapy.earsforyou.service.USER;

import com.therapy.earsforyou.exceptions.BadRequestException;
import com.therapy.earsforyou.model.dtos.EmergencyDashboardResponse;
import com.therapy.earsforyou.model.entities.EmergencyResource;
import com.therapy.earsforyou.model.entities.User;
import com.therapy.earsforyou.repositories.EmergencyResourceRepository;
import com.therapy.earsforyou.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserSupportService {

    private final EmergencyResourceRepository emergencyResourceRepository;
    private final UserRepository userRepository;

    public List<EmergencyDashboardResponse.ResourceDTO> getLocalEmergencyResources() {
        // 1. Get the authenticated user
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadRequestException("User not found"));

        // 2. Fetch only the active resources matching their profile's country
        List<EmergencyResource> localResources = emergencyResourceRepository
                .findByCountryIgnoreCaseAndActiveTrue(user.getCountry());

        // 3. Map to DTOs for the frontend
        return localResources.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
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