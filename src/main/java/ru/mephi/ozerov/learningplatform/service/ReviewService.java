package ru.mephi.ozerov.learningplatform.service;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mephi.ozerov.learningplatform.dto.review.CreateReviewRequest;
import ru.mephi.ozerov.learningplatform.dto.review.ReviewResponse;
import ru.mephi.ozerov.learningplatform.entity.Course;
import ru.mephi.ozerov.learningplatform.entity.CourseReview;
import ru.mephi.ozerov.learningplatform.entity.User;
import ru.mephi.ozerov.learningplatform.exception.ConflictException;
import ru.mephi.ozerov.learningplatform.exception.NotFoundException;
import ru.mephi.ozerov.learningplatform.repository.CourseRepository;
import ru.mephi.ozerov.learningplatform.repository.CourseReviewRepository;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final CourseReviewRepository reviewRepository;
    private final CourseRepository courseRepository;
    private final ParticipantGuard participants;

    /** Отзыв может оставить только записанный на курс студент, и только один раз. */
    @Transactional
    public ReviewResponse create(Long courseId, CreateReviewRequest request) {
        Course course = courseRepository.findRequired(courseId);
        User student = participants.requireStudent(request.studentId());
        participants.requireEnrolled(student, course);
        if (reviewRepository.existsByCourseIdAndStudentId(courseId, student.getId())) {
            throw new ConflictException("Студент «%s» уже оставил отзыв о курсе «%s»"
                    .formatted(student.getName(), course.getTitle()));
        }
        CourseReview review = reviewRepository.save(new CourseReview(course, student, request.rating(), request.comment()));
        log.info("Review created: id={}, courseId={}, rating={}", review.getId(), courseId, review.getRating());
        return ReviewResponse.from(review);
    }

    public List<ReviewResponse> findByCourse(Long courseId) {
        if (!courseRepository.existsById(courseId)) {
            throw NotFoundException.of("курс", courseId);
        }
        return reviewRepository.findByCourseIdOrderByCreatedAtDesc(courseId).stream().map(ReviewResponse::from).toList();
    }

    @Transactional
    public void delete(Long reviewId) {
        reviewRepository.delete(reviewRepository.findRequired(reviewId));
        log.info("Review deleted: id={}", reviewId);
    }
}
