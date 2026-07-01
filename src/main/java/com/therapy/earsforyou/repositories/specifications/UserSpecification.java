package com.therapy.earsforyou.repositories.specifications;

import com.therapy.earsforyou.enums.Role;
import com.therapy.earsforyou.model.entities.User;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public class UserSpecification {
    public static Specification<User> filterUsers(String searchTerm, String status) {
        return ((root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 1. Search Bar (Matches Full Name OR Email)
            if (searchTerm != null && !searchTerm.trim().isEmpty()) {
                String likePattern = "%" + searchTerm.toLowerCase() + "%";
                Predicate nameMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), likePattern);
                Predicate emailMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), likePattern);
                predicates.add(criteriaBuilder.or(nameMatch, emailMatch));
            }

            // 2. Role Tab (USER)
            predicates.add(criteriaBuilder.equal(root.get("role"), Role.USER));

            // 3. Status Tabs (ALL, ACTIVE, SUSPENDED)
            if (status != null && !status.equalsIgnoreCase("ALL")) {
                if (status.equalsIgnoreCase("ACTIVE")) {
                    predicates.add(criteriaBuilder.isFalse(root.get("suspended")));
                } else if (status.equalsIgnoreCase("SUSPENDED")) {
                    predicates.add(criteriaBuilder.isTrue(root.get("suspended")));
                }
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        });
    }
}
