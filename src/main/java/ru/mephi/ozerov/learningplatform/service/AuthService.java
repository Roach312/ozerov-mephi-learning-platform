package ru.mephi.ozerov.learningplatform.service;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.auth.AuthResponse;
import ru.mephi.ozerov.learningplatform.dto.auth.LoginRequest;
import ru.mephi.ozerov.learningplatform.dto.auth.RegisterRequest;
import ru.mephi.ozerov.learningplatform.dto.user.CreateUserRequest;
import ru.mephi.ozerov.learningplatform.dto.user.UserResponse;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.UnauthorizedException;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;
import ru.mephi.ozerov.learningplatform.security.JwtService;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        UserResponse created = userService.create(new CreateUserRequest(
                request.name(), request.email(), Role.STUDENT, request.password(), null));
        User user = userRepository.findRequired(created.id());
        return token(user, created);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(email)
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Неверный email или пароль"));
        return token(user, UserResponse.from(user, null));
    }

    private AuthResponse token(User user, UserResponse response) {
        return new AuthResponse(jwtService.issue(user), "Bearer", jwtService.expirationSeconds(), response);
    }
}
