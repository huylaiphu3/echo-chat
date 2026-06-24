package dev.authservice.service.serviceImpl;

import dev.authservice.dto.UserDTO;
import dev.authservice.entity.User;
import dev.authservice.repository.UserRepository;
import dev.authservice.service.UserService;
import dev.echochatcommon.api.ApiViolation;
import dev.echochatcommon.error.BaseException;
import dev.echochatcommon.error.ErrorCode;
import dev.echochatcommon.error.ValidationException;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class UserServiceImpl implements UserService {
    private final PasswordEncoder passwordEncoder;
    private final UserRepository userRepository;

    public UserServiceImpl(PasswordEncoder passwordEncoder, UserRepository userRepository) {
        this.passwordEncoder = passwordEncoder;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public UserDTO createUser(String username, String password, String avatarUrl) {
        String normalizedUsername = normalizeUsername(username);

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new ValidationException(
                    "Username already exists",
                    List.of(new ApiViolation("username", "Username already exists", username))
            );
        }

        User user = new User();
        user.setUsername(normalizedUsername);
        user.setPassword(passwordEncoder.encode(password));
        user.setAvatarUrl(normalizeAvatarUrl(avatarUrl));
        user.setStatus("ACTIVE");
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        try {
            User savedUser = userRepository.save(user);
            return new UserDTO(savedUser.getId(), savedUser.getUsername(), savedUser.getAvatarUrl());
        } catch (DataIntegrityViolationException ex) {
            throw new ValidationException(
                    "Username already exists",
                    List.of(new ApiViolation("username", "Username already exists", username))
            );
        }
    }

    @Override
    public UserDTO getUserProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "User not found"));
        return new UserDTO(user.getId(), user.getUsername(), user.getAvatarUrl());
    }

    @Override
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(normalizeUsername(username))
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "User not found"));
    }

    @Override
    public List<UserDTO> findUserByKeyword(String keyword) {
        List<User> users = userRepository.findUserByKey(keyword);
        List<UserDTO> userDTOs = new ArrayList<>();
        for (User user : users) {
            userDTOs.add(new UserDTO(user.getId(), user.getUsername(), user.getAvatarUrl()));
        }
        return userDTOs;
    }

    @Override
    @Transactional
    public void savePublicKey(UUID userId, String publicKey) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "User not found"));
        user.setPublicKey(publicKey);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);
    }

    @Override
    public String getPublicKey(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BaseException(ErrorCode.NOT_FOUND, "User not found"));
        return user.getPublicKey();
    }

    private String normalizeUsername(String username) {
        return username == null ? null : username.trim().toLowerCase();
    }

    private String normalizeAvatarUrl(String avatarUrl) {
        if (avatarUrl == null) {
            return null;
        }
        String normalizedAvatarUrl = avatarUrl.trim();
        return normalizedAvatarUrl.isEmpty() ? null : normalizedAvatarUrl;
    }
}
