package com.example.elearningbackend.course.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.elearningbackend.course.entity.Lesson;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
}