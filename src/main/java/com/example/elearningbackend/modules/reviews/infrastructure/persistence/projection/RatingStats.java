package com.example.elearningbackend.modules.reviews.infrastructure.persistence.projection;

public interface RatingStats {
    Double getAverage();
    Long getTotal();
}