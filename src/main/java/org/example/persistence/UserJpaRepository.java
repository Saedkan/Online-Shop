package org.example.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserJpaRepository extends JpaRepository<UserEntity, UUID> {
    Optional<UserEntity> findByUsername(String username);

    @Query("select (count(u) > 0) from UserEntity u join u.roles r where r = :role")
    boolean existsByRolesContaining(@Param("role") String role);

    List<UserEntity> findAllByOrderByCreatedAtDesc();
}
