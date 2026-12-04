package com.bloom.bloomschool.student.repository;

import com.bloom.bloomschool.student.entity.Student;
import com.bloom.bloomschool.student.enums.StudentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long>{
    Optional<Student> findByUuid(UUID uuid);

    @Query("SELECT COUNT(st) FROM Student st WHERE st.gradeEntity.uuid = :gradeUuid AND st.stream = :stream AND st.status = :status")
    int getStreamCapacity(@Param("gradeUuid") UUID gradeUuid,
                                  @Param("stream") String stream,
                                  @Param("status") StudentStatus studentStatus);

    @Query("SELECT COUNT(st) FROM Student st WHERE st.gradeEntity.uuid = :gradeUuid AND st.status = :status")
    int getGradeCapacity(@Param("gradeUuid") UUID gradeUuid,
                                 @Param("status") StudentStatus studentStatus);

    boolean existsByEntryNumber(String entryNumber);

    boolean existsByUuid(UUID uuid);

    @Query("SELECT s FROM Student s " +
            "WHERE s.status = :status " +
            "AND (:grade IS NULL OR s.gradeEntity.name = :grade) " +
            "AND (:stream IS NULL OR s.stream = :stream)")
    List<Student> findRoster(@Param("status") StudentStatus status, @Param("grade") String grade, @Param("stream") String stream);

}
