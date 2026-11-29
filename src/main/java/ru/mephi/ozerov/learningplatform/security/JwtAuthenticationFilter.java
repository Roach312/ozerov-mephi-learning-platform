package ru.mephi.ozerov.learningplatform.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.UnauthorizedException;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;
import ru.mephi.ozerov.learningplatform.web.ProblemResponses;

/**
 * Читает {@code Authorization: Bearer}. Роль берётся из базы, а не из токена,
 * поэтому смена роли или удаление пользователя действуют сразу.
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            chain.doFilter(request, response);
            return;
        }
        String token = header.substring(7).trim();
        if (token.isEmpty()) {
            ProblemResponses.write(response, 401, "Требуется аутентификация", "Пустой токен");
            return;
        }
        try {
            AuthPrincipal claimed = jwtService.parse(token);
            User user = userRepository.findById(claimed.id())
                    .orElseThrow(() -> new UnauthorizedException("Пользователь токена не найден"));
            AuthPrincipal principal = new AuthPrincipal(user.getId(), user.getEmail(), user.getRole());
            var authentication = new UsernamePasswordAuthenticationToken(principal, null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            chain.doFilter(request, response);
        } catch (UnauthorizedException ex) {
            SecurityContextHolder.clearContext();
            ProblemResponses.write(response, 401, "Требуется аутентификация", ex.getMessage());
        }
    }
}
