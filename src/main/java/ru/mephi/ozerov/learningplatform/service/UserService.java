package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.user.CreateUserRequest;
import ru.mephi.ozerov.learningplatform.dto.user.ProfileRequest;
import ru.mephi.ozerov.learningplatform.dto.user.ProfileResponse;
import ru.mephi.ozerov.learningplatform.dto.user.UpdateUserRequest;
import ru.mephi.ozerov.learningplatform.dto.user.UserResponse;
import ru.mephi.ozerov.learningplatform.entity.Profile;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.ProfileRepository;
import ru.mephi.ozerov.learningplatform.repository.UserRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final CourseRepository courseRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Пользователь с email %s уже существует".formatted(email));
        }
        User user = new User(request.name().trim(), email, request.role());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);
        Profile profile = request.profile() == null ? null : saveProfile(new Profile(user), request.profile());
        log.info("User created: id={}, role={}", user.getId(), user.getRole());
        return UserResponse.from(user, profile);
    }

    /** Два запроса на любой размер списка: пользователи и все их профили разом. */
    public List<UserResponse> findAll(Role role) {
        List<User> users = role == null
                ? userRepository.findAllByOrderByIdAsc()
                : userRepository.findByRoleOrderByIdAsc(role);
        Map<Long, Profile> profiles = profileRepository.findByUserIdIn(users.stream().map(User::getId).toList())
                .stream()
                .collect(Collectors.toMap(p -> p.getUser().getId(), Function.identity()));
        return users.stream().map(u -> UserResponse.from(u, profiles.get(u.getId()))).toList();
    }

    public UserResponse get(Long id) {
        User user = userRepository.findRequired(id);
        return UserResponse.from(user, profileRepository.findByUserId(id).orElse(null));
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request) {
        User user = userRepository.findRequired(id);
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Email %s уже занят другим пользователем".formatted(email));
        }
        if (user.hasRole(Role.TEACHER) && request.role() != Role.TEACHER && courseRepository.existsByTeacherId(id)) {
            throw new ConflictException("Нельзя сменить роль преподавателя, за которым закреплены курсы");
        }
        user.setName(request.name().trim());
        user.setEmail(email);
        user.setRole(request.role());
        log.info("User updated: id={}", id);
        return UserResponse.from(user, profileRepository.findByUserId(id).orElse(null));
    }

    /** Создаёт профиль, если его ещё нет, иначе обновляет существующий. */
    @Transactional
    public ProfileResponse updateProfile(Long userId, ProfileRequest request) {
        User user = userRepository.findRequired(userId);
        Profile profile = profileRepository.findByUserId(userId).orElseGet(() -> new Profile(user));
        return ProfileResponse.from(saveProfile(profile, request));
    }

    /**
     * Удаляет пользователя вместе с записями, решениями, результатами тестов, отзывами
     * и уведомлениями (cascade REMOVE) и профилем (ON DELETE CASCADE в БД).
     * Преподавателя с курсами удалить нельзя.
     */
    @Transactional
    public void delete(Long id) {
        User user = userRepository.findRequired(id);
        if (courseRepository.existsByTeacherId(id)) {
            throw new ConflictException(
                    "Нельзя удалить преподавателя «%s»: за ним закреплены курсы. Сначала назначьте другого преподавателя"
                            .formatted(user.getName()));
        }
        userRepository.delete(user);
        log.info("User deleted: id={}", id);
    }

    private Profile saveProfile(Profile profile, ProfileRequest request) {
        profile.setBio(request.bio());
        profile.setAvatarUrl(request.avatarUrl());
        profile.setPhone(request.phone());
        profile.setCity(request.city());
        return profileRepository.save(profile);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
