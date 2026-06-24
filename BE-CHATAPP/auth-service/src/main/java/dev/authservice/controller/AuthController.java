package dev.authservice.controller;

import dev.authservice.dto.*;
import dev.authservice.entity.User;
import dev.authservice.service.AuthService;
import dev.authservice.service.RefreshTokenService;
import dev.authservice.service.UserService;
import dev.echochatcommon.api.ApiResponse;
import dev.echochatcommon.exception.AppException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@Validated
public class AuthController {
    private final UserService userService;
    private final AuthService authService;
    private final RefreshTokenService refreshTokenService;
    private final String uploadDir;
    private final String publicBaseUrl;
    @Autowired
    public AuthController(
            UserService userService,
            AuthService authService,
            RefreshTokenService refreshTokenService,
            @Value("${app.upload.dir:uploads}") String uploadDir,
            @Value("${app.public-base-url:http://localhost:8081}") String publicBaseUrl) {
        this.userService = userService;
        this.authService = authService;
        this.refreshTokenService = refreshTokenService;
        this.uploadDir = uploadDir;
        this.publicBaseUrl = publicBaseUrl;
    }
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletResponse response) {

        AuthTokenResponse tokenResponse = authService.login(loginRequest);

        ResponseCookie cookie = ResponseCookie.from("refreshToken", tokenResponse.refreshToken())
                .httpOnly(true)
                .secure(false) // local thì false, production phải true
                .path("/")
                .maxAge(Duration.ofDays(7))
                .sameSite("None") // nếu khác domain dùng "None"
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        // Trả về access token thôi
        AuthTokenResponse accessOnly = new AuthTokenResponse(
                tokenResponse.accessToken(),
                null,
                tokenResponse.tokenType(),
                tokenResponse.expiresIn()
        );

        return ResponseEntity.ok(ApiResponse.success(accessOnly));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthTokenResponse>> refresh(
            HttpServletRequest request) {

        String refreshToken = null;

        if (request.getCookies() != null) {
            refreshToken = Arrays.stream(request.getCookies())
                    .filter(cookie -> "refreshToken".equals(cookie.getName()))
                    .findFirst()
                    .map(Cookie::getValue)
                    .orElse(null);
        }

        if (refreshToken == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        AuthTokenResponse tokenResponse = refreshTokenService.refresh(refreshToken);

        return ResponseEntity.ok(ApiResponse.success(
                new AuthTokenResponse(
                        tokenResponse.accessToken(),
                        null,
                        tokenResponse.tokenType(),
                        tokenResponse.expiresIn()
                )
        ));
    }
    @GetMapping("/get/user/id/by/token")
    public ApiResponse<String> getUserByToken(@RequestHeader("X-User-Id") String userId) {
        return ApiResponse.success(userId);
    }
//    @PostMapping("/register")
//    public ApiResponse<AuthTokenResponse> register(@Valid @RequestBody RegisterRequest request) {
//        return ApiResponse.success(authService.register(request));
//    }

    @PostMapping("/register")
    public ApiResponse<UserDTO> register(@Valid @ModelAttribute RegisterRequest request) {
        if (request.avatarUrl() == null || request.avatarUrl().isEmpty()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Avatar image is required");
        }

        Path uploadPath = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(uploadPath);
        } catch (IOException e) {
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to create upload directory");
        }

        String originalFileName = request.avatarUrl().getOriginalFilename();
        if (!StringUtils.hasText(originalFileName)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Avatar file name is invalid");
        }
        originalFileName = StringUtils.cleanPath(originalFileName);
        String fileName = System.currentTimeMillis() + "_" + UUID.randomUUID() + "_" + originalFileName;
        Path filePath = uploadPath.resolve(fileName);
        try (InputStream inputStream = request.avatarUrl().getInputStream()) {
            Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to upload avatar image");
        }

        String normalizedBaseUrl = publicBaseUrl.endsWith("/")
                ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1)
                : publicBaseUrl;
        String imageUrl = normalizedBaseUrl + "/images/" + fileName;
        UserDTO user = userService.createUser(
                request.username(),
                request.password(),
                imageUrl
        );

        return ApiResponse.success(user);
    }


    @PostMapping("/logout")
    public ApiResponse<String> logout(@Valid @RequestBody LogoutRequest request) {
        refreshTokenService.revoke(request.refreshToken());
        return ApiResponse.success("Logout successful");
    }
    @GetMapping("/hello")
    public ResponseEntity<String> hello() {
        return new ResponseEntity<>("Hello, World!", HttpStatus.OK);
    }
    @GetMapping("/get-group-option-member")
    public ApiResponse<List<GroupMemberOptionsDTO>> getGroupOptionMember(@RequestHeader("X-User-Id") String userId) {
        return ApiResponse.success(authService.getAllUserOthers(UUID.fromString(userId)));
    }
    @GetMapping("/get/current-userId")
    public ApiResponse<String> getCurrentUserId(@RequestHeader("X-User-Id") String userId) {
        return ApiResponse.success(userId);
    }

    @GetMapping("/users/me")
    public ApiResponse<UserDTO> getCurrentUserInfo(@RequestHeader("X-User-Id") String userId) {
        return ApiResponse.success(userService.getUserProfile(UUID.fromString(userId)));
    }

    @GetMapping("/users/{id}")
    public ApiResponse<UserInfor> getUserById(@PathVariable("id") UUID id) {
        return ApiResponse.success(toUserInfor(id));
    }

    // ── End-to-end encryption: public key exchange ──────────────────────────────
    @PostMapping("/users/public-key")
    public ApiResponse<String> savePublicKey(@RequestHeader("X-User-Id") String userId,
                                             @RequestBody PublicKeyRequest request) {
        userService.savePublicKey(UUID.fromString(userId), request.publicKey());
        return ApiResponse.success("Public key saved");
    }

    @GetMapping("/users/{id}/public-key")
    public ApiResponse<String> getPublicKey(@PathVariable("id") UUID id) {
        return ApiResponse.success(userService.getPublicKey(id));
    }

    @GetMapping("/users/search")
    public ApiResponse<List<UserDTO>> searchUsers(@RequestParam("keyword") String keyword) {
        return ApiResponse.success(userService.findUserByKeyword(keyword));
    }

    // Backward-compatible aliases for existing callers.
    @GetMapping("/get/user-infor")
    public ApiResponse<UserInfor> getUserInfor(@RequestHeader("X-User-Id") String userId) {
        return ApiResponse.success(toUserInfor(UUID.fromString(userId)));
    }

    @GetMapping("/get/user-info/{id}")
    public ApiResponse<UserInfor> getUserInfo(@PathVariable("id") UUID id) {
        return getUserById(id);
    }

    @GetMapping("/get/user-infor-by-id/{id}")
    public ApiResponse<UserInfor> getUserInforById(@PathVariable("id") UUID id) {
        return getUserById(id);
    }

    @PostMapping("/get/user/by/keyword")
    public ApiResponse<List<UserDTO>> getUserByKeyword(@RequestParam("keyword") String keyword) {
        return searchUsers(keyword);
    }

    private UserInfor toUserInfor(UUID id) {
        User user = authService.getUserById(id);
        return new UserInfor(user.getUsername(), user.getAvatarUrl());
    }
}
