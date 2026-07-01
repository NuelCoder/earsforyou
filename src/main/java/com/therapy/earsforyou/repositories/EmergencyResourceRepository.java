package com.therapy.earsforyou.repositories;

import com.therapy.earsforyou.model.entities.EmergencyResource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmergencyResourceRepository extends JpaRepository <EmergencyResource, Long>{
    List<EmergencyResource> findByCountryOrCountry(String country, String global);
}
