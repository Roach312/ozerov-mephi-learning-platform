package ru.mephi.ozerov.learningplatform.dto.review;

import java.time.LocalDateTime;
import ru.mephi.ozerov.learningplatform.dto.user.UserRef;
import ru.mephi.ozerov.learningplatform.entity.CourseReview;

public record ReviewResponse(
        Long id,
        Long courseId,
        UserRef student,
        int rating,
        String comment,
        LocalDateTime createdAt) {

    public static ReviewResponse from(CourseReview review) {
        return new ReviewResponse(review.getId(), review.getCourse().getId(), UserRef.from(review.getStudent()),
                review.getRating(), review.getComment(), review.getCreatedAt());
    }
}
