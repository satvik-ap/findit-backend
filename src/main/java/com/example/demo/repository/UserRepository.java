package com.example.demo.repository;

import com.example.demo.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // Find a user by their unique email address (used for login and profile lookup)
    Optional<User> findByEmail(String email);

    // Check if an email is already registered (used during user registration)
    boolean existsByEmail(String email);
}
