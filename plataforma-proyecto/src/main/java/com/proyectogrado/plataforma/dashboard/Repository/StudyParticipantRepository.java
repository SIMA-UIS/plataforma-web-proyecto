package com.proyectogrado.plataforma.dashboard.Repository;

import com.proyectogrado.plataforma.dashboard.Model.StudyParticipant;
import com.proyectogrado.plataforma.simulation.Model.StudyGroup;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface StudyParticipantRepository extends MongoRepository<StudyParticipant, String> {
    List<StudyParticipant> findByCourseIdOrderByParticipantCodeAsc(String courseId);
    List<StudyParticipant> findByCourseIdAndStudyGroupOrderByParticipantCodeAsc(String courseId, StudyGroup studyGroup);
    Optional<StudyParticipant> findByCourseIdAndParticipantCode(String courseId, String participantCode);
    Optional<StudyParticipant> findByCourseIdAndStudentId(String courseId, String studentId);
}
