package dev.authservice.service;

import dev.authservice.dto.AuthTokenResponse;
import dev.authservice.dto.GroupMemberOptionsDTO;
import dev.authservice.dto.LoginRequest;
import dev.authservice.dto.RegisterRequest;
import dev.authservice.entity.User;

import java.util.List;
import java.util.UUID;

public interface AuthService {
    AuthTokenResponse register(RegisterRequest request);
    AuthTokenResponse login(LoginRequest request);
    List<GroupMemberOptionsDTO> getAllUserOthers(UUID userId);
    User getUserById(UUID id);
}
