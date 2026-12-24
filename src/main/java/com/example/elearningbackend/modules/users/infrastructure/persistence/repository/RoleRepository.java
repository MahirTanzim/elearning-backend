package com.example.elearningbackend.modules.users.infrastructure.persistence.repository;

import com.example.elearningbackend.modules.users.infrastructure.persistence.entity.Role;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(String name);
}