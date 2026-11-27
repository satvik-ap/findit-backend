package com.example.demo.service;

import com.example.demo.model.User;
import com.example.demo.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // Register a new user with validation, BCrypt password hashing, and forced Student role
    public User registerUser(User user) {
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required.");
        }
        if (user.getPassword() == null || user.getPassword().trim().isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }
        String normalizedEmail = user.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email is already registered: " + normalizedEmail);
        }

        user.setEmail(normalizedEmail);
        // Requirement 2: Hash passwords using BCrypt. Never store plain-text passwords.
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        // Requirement 7: Public registration must ALWAYS create a Student account.
        user.setRole("Student");

        return userRepository.save(user);
    }

    // Credential check using BCrypt matches
    public Optional<User> login(String email, String password) {
        return userRepository.findByEmail(email.trim().toLowerCase())
                .filter(u -> u.getPassword() != null && passwordEncoder.matches(password, u.getPassword()));
    }

    // Find a user by their unique ID
    public Optional<User> getUserById(Long userId) {
        return userRepository.findById(userId);
    }

    // Find a user by their email
    public Optional<User> getUserByEmail(String email) {
        return userRepository.findByEmail(email.trim().toLowerCase());
    }

    // Check if an email is already registered
    public boolean emailExists(String email) {
        return userRepository.existsByEmail(email.trim().toLowerCase());
    }

    // Get all registered users (used by Admin)
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Update user profile information
    public User updateUser(Long userId, User updatedDetails) {
        return userRepository.findById(userId).map(user -> {
            if (updatedDetails.getName() != null) user.setName(updatedDetails.getName());
            if (updatedDetails.getPassword() != null && !updatedDetails.getPassword().trim().isEmpty()) {
                user.setPassword(passwordEncoder.encode(updatedDetails.getPassword()));
            }
            if (updatedDetails.getRole() != null) user.setRole(updatedDetails.getRole());
            return userRepository.save(user);
        }).orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
    }

    // Delete a user by ID
    public void deleteUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new RuntimeException("User not found with id: " + userId);
        }
        userRepository.deleteById(userId);
    }
}
