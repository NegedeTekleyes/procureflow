package com.procureflow.repository;

import com.procureflow.entites.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    @EntityGraph(attributePaths = "department")
    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
