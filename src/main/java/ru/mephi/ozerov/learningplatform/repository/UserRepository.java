package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.ozerov.learningplatform.entity.Role;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    Optional<User> findByEmailIgnoreCase(String email);

    List<User> findAllByOrderByIdAsc();

    List<User> findByRoleOrderByIdAsc(Role role);

    default User findRequired(Long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("пользователь", id));
    }
}
