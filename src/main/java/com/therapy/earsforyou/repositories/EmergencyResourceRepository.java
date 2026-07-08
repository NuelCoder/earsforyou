package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.enums.ResourceType;
import com.therapy.earsforyou.model.entities.EmergencyResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmergencyResourceRepository extends JpaRepository <EmergencyResource, Long>{
    List<EmergencyResource> findByCountryOrCountry(String country, String global);

    List<EmergencyResource> findAllByOrderByCountryAscNameAsc();

    long countByResourceTypeAndActiveTrue(ResourceType type);

    @Query("SELECT COUNT(DISTINCT e.country) FROM EmergencyResource e WHERE e.active = true")
    long countDistinctActiveCountries();

    List<EmergencyResource> findByCountryIgnoreCaseAndActiveTrue(String country);
}
