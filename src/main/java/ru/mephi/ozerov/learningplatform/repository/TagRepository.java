package ru.mephi.ozerov.learningplatform.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.mephi.ozerov.learningplatform.entity.Tag;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;

public interface TagRepository extends JpaRepository<Tag, Long> {

    Optional<Tag> findByNameIgnoreCase(String name);

    List<Tag> findAllByOrderByNameAsc();

    default Tag findRequired(Long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("тег", id));
    }
}
