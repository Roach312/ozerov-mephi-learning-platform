package ru.mephi.ozerov.learningplatform.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mephi.ozerov.learningplatform.dto.auth.AuthResponse;
import ru.mephi.ozerov.learningplatform.dto.auth.LoginRequest;
import ru.mephi.ozerov.learningplatform.dto.auth.RegisterRequest;
import ru.mephi.ozerov.learningplatform.dto.user.UserResponse;
import ru.mephi.ozerov.learningplatform.security.AccessGuard;
import ru.mephi.ozerov.learningplatform.service.AuthService;
import ru.mephi.ozerov.learningplatform.service.UserService;

@Tag(name = "Аутентификация", description = "Регистрация студента, вход и текущий пользователь. Токен передаётся как Authorization: Bearer")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final AccessGuard access;

    @Operation(summary = "Зарегистрироваться как студент")
    @SecurityRequirements
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.created(URI.create("/api/users/" + response.user().id())).body(response);
    }

    @Operation(summary = "Войти и получить JWT")
    @SecurityRequirements
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @Operation(summary = "Текущий пользователь по токену")
    @GetMapping("/me")
    public UserResponse me() {
        return userService.get(access.requireUser().id());
    }
}
