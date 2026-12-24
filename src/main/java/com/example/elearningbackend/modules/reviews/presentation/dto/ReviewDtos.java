package com.example.elearningbackend.modules.reviews.presentation.dto;

import com.example.elearningbackend.common.pagination.PageResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ReviewDtos {

    private ReviewDtos() {}

    public record ReviewRequest(
        @NotNull @Min(value = 1, message = "Rating must be 1 to 5") @Max(value = 5, message = "Rating must be 1 to 5") Integer rating,
        @Size(max = 2000, message = "The comment can have at most 2000 characters") String comment
    ) {}

    public record StarCount(int stars, int count) {}

    public record RatingSummary(BigDecimal average, int count, List<StarCount> distribution) {}

    /** What the public sees: a shortened name, never an email. */
    public record ReviewItem(Long id, String reviewerName, int rating, String comment, LocalDateTime createdAt) {}

    public record ReviewList(RatingSummary summary, PageResponse<ReviewItem> page) {}

    public record MyReview(Long id, int rating, String comment, LocalDateTime createdAt, LocalDateTime updatedAt) {}

    /** reason is filled when canReview is false, so the screen can explain why. */
    public record ReviewState(boolean canReview, String reason, MyReview review) {}

    public record ReviewResult(MyReview review, RatingSummary summary) {}
}