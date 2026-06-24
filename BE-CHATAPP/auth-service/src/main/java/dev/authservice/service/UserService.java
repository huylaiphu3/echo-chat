package dev.authservice.service;

import dev.authservice.dto.UserDTO;
import dev.authservice.entity.User;

import java.util.List;
import java.util.UUID;

public interface UserService {
    UserDTO createUser(String username, String password, String avatarUrl);
    UserDTO getUserProfile(UUID userId);
    User getUserByUsername(String username);
    List<UserDTO> findUserByKeyword(String keyword);
    void savePublicKey(UUID userId, String publicKey);
    String getPublicKey(UUID userId);
}
