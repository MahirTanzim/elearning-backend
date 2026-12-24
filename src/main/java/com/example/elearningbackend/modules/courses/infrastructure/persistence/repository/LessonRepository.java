package com.example.elearningbackend.modules.courses.infrastructure.persistence.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.elearningbackend.modules.courses.infrastructure.persistence.entity.Lesson;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    long countBySectionCourseId(Long courseId);

    // rows of [courseId, lessonCount] for many courses at once
    @Query("select s.course.id, count(l) from Lesson l join l.section s where s.course.id in :ids group by s.course.id")
    List<Object[]> countByCourseIds(@Param("ids") Collection<Long> ids);
}