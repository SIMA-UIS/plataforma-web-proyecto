package com.proyectogrado.plataforma.dashboard.Service;

import com.proyectogrado.plataforma.course.Model.Course;
import com.proyectogrado.plataforma.course.Repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Reglas de acceso del dashboard: ADMIN ve cualquier curso; TEACHER solo los
// cursos donde figura en professorIds; STUDENT no tiene acceso (los datos de
// otros estudiantes son confidenciales segun el consentimiento informado)
@Service
@RequiredArgsConstructor
public class StudyAccessService {

    private final CourseRepository courseRepository;

    public Course requireViewableCourse(String courseId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + courseId));
        List<String> roles = currentRoles();
        if (roles.contains("ADMIN")) {
            return course;
        }
        boolean isProfessor = roles.contains("TEACHER")
                && course.getProfessorIds() != null
                && course.getProfessorIds().contains(currentUsername());
        if (!isProfessor) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el docente del curso o un administrador puede ver este dashboard");
        }
        return course;
    }

    public Course requireAdminCourse(String courseId) {
        if (!currentRoles().contains("ADMIN")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo un administrador puede sincronizar datos del estudio");
        }
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Curso no encontrado: " + courseId));
    }

    private List<String> currentRoles() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return List.of();
        }
        return auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
    }

    private String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? null : auth.getName();
    }
}
