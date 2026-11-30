package com.ecoloop.repository;

import com.ecoloop.entity.Role;
import com.ecoloop.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("select count(u) from User u where u.role = :role and u.active = true")
    long countActiveByRole(Role role);

    @Query("select u from User u where (:role is null or u.role = :role) order by u.createdAt desc")
    List<User> findFiltered(Role role);
}
