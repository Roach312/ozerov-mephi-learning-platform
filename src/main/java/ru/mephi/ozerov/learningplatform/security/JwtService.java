package ru.mephi.ozerov.learningplatform.security;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import ru.mephi.ozerov.learningplatform.config.JwtSettings;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.UnauthorizedException;

/**
 * Подписанный HMAC-SHA256 токен (JWT) без внешних библиотек.
 * В токене только id, email и роль; при каждом запросе роль перечитывается из БД.
 */
@Component
public class JwtService {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();
    private static final String HMAC = "HmacSHA256";

    private final byte[] secret;
    private final long expirationSeconds;

    public JwtService(JwtSettings settings) {
        if (settings.secret() == null || settings.secret().getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret должен быть не короче 32 байт. Задайте JWT_SECRET");
        }
        if (settings.expirationHours() <= 0) {
            throw new IllegalStateException("app.jwt.expiration-hours должен быть больше нуля");
        }
        this.secret = settings.secret().getBytes(StandardCharsets.UTF_8);
        this.expirationSeconds = settings.expirationHours() * 3600;
    }

    public long expirationSeconds() {
        return expirationSeconds;
    }

    public String issue(User user) {
        long issuedAt = Instant.now().getEpochSecond();
        long expiresAt = issuedAt + expirationSeconds;
        String header = encode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = encode("""
                {"sub":"%d","email":"%s","role":"%s","iat":%d,"exp":%d}\
                """.formatted(user.getId(), escape(user.getEmail()), user.getRole().name(), issuedAt, expiresAt));
        String signingInput = header + "." + payload;
        return signingInput + "." + encode(sign(signingInput));
    }

    public AuthPrincipal parse(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new UnauthorizedException("Некорректный токен");
        }
        byte[] expected = sign(parts[0] + "." + parts[1]);
        byte[] actual;
        try {
            actual = DECODER.decode(parts[2]);
        } catch (IllegalArgumentException ex) {
            throw new UnauthorizedException("Некорректная подпись токена");
        }
        if (!java.security.MessageDigest.isEqual(expected, actual)) {
            throw new UnauthorizedException("Некорректная подпись токена");
        }
        String json;
        try {
            json = new String(DECODER.decode(parts[1]), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw new UnauthorizedException("Некорректный токен");
        }
        long expiresAt = jsonLong(json, "exp");
        if (Instant.now().getEpochSecond() >= expiresAt) {
            throw new UnauthorizedException("Срок действия токена истёк");
        }
        long userId = Long.parseLong(jsonString(json, "sub"));
        String email = jsonString(json, "email");
        Role role = Role.valueOf(jsonString(json, "role"));
        return new AuthPrincipal(userId, email, role);
    }

    private byte[] sign(String signingInput) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(secret, HMAC));
            return mac.doFinal(signingInput.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("Не удалось подписать токен", ex);
        }
    }

    private static String encode(String value) {
        return ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String encode(byte[] value) {
        return ENCODER.encodeToString(value);
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String jsonString(String json, String field) {
        String key = "\"" + field + "\":\"";
        int start = json.indexOf(key);
        if (start < 0) {
            throw new UnauthorizedException("В токене нет поля " + field);
        }
        start += key.length();
        StringBuilder result = new StringBuilder();
        for (int i = start; i < json.length(); i++) {
            char current = json.charAt(i);
            if (current == '\\' && i + 1 < json.length()) {
                result.append(json.charAt(++i));
                continue;
            }
            if (current == '"') {
                return result.toString();
            }
            result.append(current);
        }
        throw new UnauthorizedException("Некорректный токен");
    }

    private static long jsonLong(String json, String field) {
        String key = "\"" + field + "\":";
        int start = json.indexOf(key);
        if (start < 0) {
            throw new UnauthorizedException("В токене нет поля " + field);
        }
        start += key.length();
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
            end++;
        }
        try {
            return Long.parseLong(json.substring(start, end));
        } catch (NumberFormatException ex) {
            throw new UnauthorizedException("Некорректный токен");
        }
    }
}
