package com.example.vprofile.logincredentials;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.example.vprofile.emailservices.VerificationTokenService;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private VerificationTokenService tokenService;

    public User saveUser(User user) {
        return userRepository.save(user); // Save user details to the database
    }

    public boolean authenticateUser(String email, String password) {
        Optional<User> userOptional = userRepository.findByEmail(email);

        // Check if user exists and the password matches
        if (userOptional.isPresent()) {
            User user = userOptional.get(); // Retrieve the User object
            return user.getPassword().equals(password);
        }
        return false; // User not found or password doesn't match
    }

    public boolean isEmailExists(String email) {
        return userRepository.existsByEmail(email);  // This will return true if email exists
    }

    public boolean isPhoneExists(String phoneNumber) {
        return userRepository.existsByPhoneNumber(phoneNumber);
    }

    public User getUserById(Long userId) {
        return userRepository.findById(userId).orElse(null);
    }

    public User updateUser(Long id, User updatedUser) {
        return userRepository.findById(id).map(existingUser -> {
            // Update fields if they are not null
            if (updatedUser.getFirstName() != null) {
                existingUser.setFirstName(updatedUser.getFirstName());
            }
            if (updatedUser.getLastName() != null) {
                existingUser.setLastName(updatedUser.getLastName());
            }
            if (updatedUser.getPhoneNumber() != null) {
                existingUser.setPhoneNumber(updatedUser.getPhoneNumber());
            }
            if (updatedUser.getEmail() != null) {
                existingUser.setEmail(updatedUser.getEmail());
            }
            if (updatedUser.getPassword() != null) {
                existingUser.setPassword(updatedUser.getPassword());
            }
            if (updatedUser.getJobOption() != null) {
                existingUser.setJobOption(updatedUser.getJobOption());
            }
            if (updatedUser.getProfilePic() != null) {
                existingUser.setProfilePic(updatedUser.getProfilePic());
            }
            if (updatedUser.getCurrentRole() != null) {
                existingUser.setCurrentRole(updatedUser.getCurrentRole());
            }
            if (updatedUser.getKeySkills() != null) {
                existingUser.setKeySkills(updatedUser.getKeySkills());
            }
            if (updatedUser.getExperience() != null) {
                existingUser.setExperience(updatedUser.getExperience());
            }
            if (updatedUser.getIndustry() != null) {
                existingUser.setIndustry(updatedUser.getIndustry());
            }
            if (updatedUser.getCurrentEmployer() != null) {
                existingUser.setCurrentEmployer(updatedUser.getCurrentEmployer());
            }
            if (updatedUser.getCity() != null) {
                existingUser.setCity(updatedUser.getCity());
            }
            if (updatedUser.getEstablishedYear() != null) {
                existingUser.setEstablishedYear(updatedUser.getEstablishedYear());
            }
            if (updatedUser.getLinks() != null && !updatedUser.getLinks().isBlank()) {

                String[] pairs = updatedUser.getLinks().split(",");

                if (pairs.length > 4) {
                    throw new RuntimeException("Links cannot be more than 4");
                }

                for (String pair : pairs) {
                    if (!pair.contains(":")) {
                        throw new RuntimeException("Enter The Correct Format For Links (e.g., LinkedIn:https://linkedin.com/in/username)");
                    }
                }

                existingUser.setLinks(updatedUser.getLinks());
            }

            if (updatedUser.getEducation() != null) {
                existingUser.setEducation(updatedUser.getEducation());
            }

            existingUser.setEnabled(updatedUser.isEnabled());
            return userRepository.save(existingUser);
        }).orElseThrow(() -> new RuntimeException("User not found with ID: " + id));
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public User registerNewUser(User user) {
        user.setEnabled(false);
        User savedUser = userRepository.save(user);

        // Jobseekers are not mailed at signup; they can request the verification email
        // later from the dashboard (POST /api/verify/send). Only roles that must verify
        // before login (employer, investor, placement, academy) get the mail now.
        if (LoginController.requiresVerification(savedUser.getJobOption())) {
            // Best-effort — never block registration if it fails
            try {
                tokenService.createVerificationTokenForUser(savedUser);
            } catch (Exception e) {
                System.err.println("Verification email failed for " + savedUser.getEmail() + ": " + e.getMessage());
            }
        }

        return savedUser;
    }

    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    public boolean updatePasswordByEmail(String email, String newPassword) {
        // Find the user by email
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isPresent()) {
            User user = userOptional.get();
            user.setPassword(newPassword); // Update the password
            userRepository.save(user); // Save the updated user
            return true;
        } else {
            return false; // If user not found
        }
    }

    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    public boolean existsByPhoneNumber(String phoneNumber) {
        return userRepository.existsByPhoneNumber(phoneNumber);
    }

}
