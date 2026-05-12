package com.lms.course_service.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.lms.course_service.entity.Course;
import com.lms.course_service.repository.CourseRepository;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private CourseRepository courseRepository;

    @InjectMocks
    private CourseService courseService;

    @Test
    void getCourseByIdReturnsCourseAndNormalizesEmptyFields() {
        Course course = new Course();
        course.setId(10L);
        course.setTitle("DevOps");

        when(courseRepository.findById(10L)).thenReturn(Optional.of(course));

        Course result = courseService.getCourseById(10L);

        assertEquals("DevOps", result.getTitle());
        assertEquals("", result.getContent());
        assertEquals("0", result.getDuration());
    }

    @Test
    void deleteCourseRejectsMissingCourse() {
        when(courseRepository.existsById(99L)).thenReturn(false);

        assertThrows(RuntimeException.class, () -> courseService.deleteCourse(99L));
        verify(courseRepository).existsById(99L);
    }
}

