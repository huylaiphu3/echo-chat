package dev.authservice.service.serviceImpl;

import dev.authservice.dto.AuthTokenResponse;
import dev.authservice.dto.GroupMemberOptionsDTO;
import dev.authservice.dto.LoginRequest;
import dev.authservice.dto.RegisterRequest;
import dev.authservice.entity.User;
import dev.authservice.repository.UserRepository;
import dev.authservice.service.AuthService;
import dev.authservice.service.RefreshTokenService;
import dev.authservice.service.UserService;
import dev.echochatcommon.error.UnauthorizedException;
import dev.echochatcommon.error.ValidationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {
    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    @Autowired
    private UserRepository userRepository;
    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            UserService userService,
            RefreshTokenService refreshTokenService
    ) {
        this.authenticationManager = authenticationManager;
        this.userService = userService;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    public AuthTokenResponse register(RegisterRequest request) {
//        String normalizedUsername = request.username().trim().toLowerCase();
//        userService.createUser(request.username(), request.password(), request.avatarUrl());
//        User user = userService.getUserByUsername(normalizedUsername);
//        return refreshTokenService.issueTokenPair(user);
        return null;
    }

    @Override
    public AuthTokenResponse login(LoginRequest request) {
        String normalizedUsername = request.username().trim().toLowerCase();
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            normalizedUsername,
                            request.password()
                    )
            );
        } catch (BadCredentialsException e) {
            throw new UnauthorizedException("Invalid username or password");
        } catch (AuthenticationException e) {
            throw new UnauthorizedException("Authentication failed");
        }

        User user = userService.getUserByUsername(normalizedUsername);
        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new UnauthorizedException("User account is inactive");
        }

        refreshTokenService.revokeAllByUserId(user);
        return refreshTokenService.issueTokenPair(user);
    }

    @Override
    public List<GroupMemberOptionsDTO> getAllUserOthers(UUID userId) {
        List<User> users = userRepository.findOtherUsers(userId);
        List<GroupMemberOptionsDTO> groupMemberOptionsDTOs = new ArrayList<>();
        for (User user : users) {
            GroupMemberOptionsDTO groupMemberOptionsDTO = new GroupMemberOptionsDTO(
                    user.getId(),
                    user.getUsername(),
                    user.getAvatarUrl()
            );
            groupMemberOptionsDTOs.add(groupMemberOptionsDTO);
        }
        return groupMemberOptionsDTOs;
    }

    @Override
    public User getUserById(UUID id) {
        return userRepository.findUserById(id).orElse(null);
    }
}
