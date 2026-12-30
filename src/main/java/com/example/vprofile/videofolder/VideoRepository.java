package com.example.vprofile.videofolder;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VideoRepository extends JpaRepository<Video, Long>, JpaSpecificationExecutor<Video> {

        Optional<Video> findByUserId(Long userId);

        Optional<Video> findByFileName(String fileName);

        Optional<Video> findByUrl(String url);

        Optional<Video> findTopByUserIdOrderByCreatedAtDesc(Long userId);

        Optional<Video> findTopByUserIdOrderByIdDesc(Long userId);

        @Override
        Optional<Video> findById(Long videoId);

        @Override
        List<Video> findAll();

        @Override
        Page<Video> findAll(Pageable pageable);

        Page<Video> findByJobId(String jobId, Pageable pageable);

        // Placement dashboards: a job's videos AND-ed with students who joined the given cohort codes.
        @Query("SELECT v FROM Video v WHERE v.jobId = :jobId AND v.userId IN "
                        + "(SELECT u.id FROM User u WHERE u.cohortCodeId IN :codeIds)")
        Page<Video> findByJobIdAndCohortCodeIds(@Param("jobId") String jobId,
                        @Param("codeIds") List<Long> codeIds, Pageable pageable);

        @Query("SELECT COUNT(v) FROM Video v WHERE v.jobId = :jobId AND v.userId IN "
                        + "(SELECT u.id FROM User u WHERE u.cohortCodeId IN :codeIds)")
        long countByJobIdAndCohortCodeIds(@Param("jobId") String jobId, @Param("codeIds") List<Long> codeIds);

        @Query("SELECT COUNT(DISTINCT v.userId) FROM Video v WHERE v.jobId = :jobId AND v.userId IN "
                        + "(SELECT u.id FROM User u WHERE u.cohortCodeId IN :codeIds)")
        long countStudentsByJobIdAndCohortCodeIds(@Param("jobId") String jobId, @Param("codeIds") List<Long> codeIds);

        @Query("SELECT v.id FROM Video v WHERE v.userId = :userId")
        List<Long> findVideoIdsByUserId(@Param("userId") Long userId);

        @Query(value = "SELECT v.* FROM video v "
                        + "JOIN likes l ON l.video_id = v.id "
                        + "WHERE l.created_at >= :startOfWeek AND l.is_like = 1 "
                        + "GROUP BY l.video_id "
                        + "ORDER BY COUNT(l.id) DESC", nativeQuery = true)
        List<Video> findTrendingVideos(@Param("startOfWeek") LocalDateTime startOfWeek);

        @Query("SELECT DISTINCT u.id FROM User u "
                        + "LEFT JOIN Video v ON v.userId = u.id "
                        + "WHERE (:keySkills IS NULL OR LOWER(u.keySkills) LIKE %:keySkills%) AND "
                        + "(:experiences IS NULL OR u.experience IN :experiences) AND "
                        + "(:industries IS NULL OR u.industry IN :industries) AND "
                        + "(:cities IS NULL OR u.city IN :cities) AND "
                        + "(:jobId IS NULL OR v.jobId = :jobId) AND "
                        + // Existing jobId filter
                        "(:college IS NULL OR LOWER(u.college) LIKE %:college%)") // New college filter
        List<Long> findUserIdsByFilters(
                        @Param("keySkills") String keySkills,
                        @Param("experiences") List<String> experiences,
                        @Param("industries") List<String> industries,
                        @Param("cities") List<String> cities,
                        @Param("jobId") String jobId,
                        @Param("college") String college); // New parameter for college

        @Query("SELECT COUNT(v) FROM Video v")
        long countAllUpload();

        List<Video> findByJobId(String jobId);

        long countByJobId(String jobid);

        Video findFirstByEmbeddingVectorIsNullAndTranscriptionIsNotNull();

        List<Video> findAllByUserId(Long userId);

        List<Video> findAllByJobId(String jobId);

        List<Video> findAllByUserIdAndJobId(Long userId, String jobId);

        @Query(value = "SELECT v.* FROM video v WHERE NOT EXISTS (SELECT 1 FROM facial_scoring fs WHERE fs.video_id = v.id) AND v.file_path IS NOT NULL AND v.processing_status = 'SCORING' LIMIT 1", nativeQuery = true)
        Optional<Video> findFirstMissingFacialScore();

        @Query(value = "SELECT v.* FROM video v WHERE v.processing_status = 'PROCESSING' AND v.transcription IS NULL AND v.file_path IS NOT NULL LIMIT 1", nativeQuery = true)
        Optional<Video> findFirstNeedingTranscription();

        @Query(value = "SELECT v.* FROM video v WHERE NOT EXISTS (SELECT 1 FROM speech_score ss WHERE ss.video_id = v.id) AND v.transcription IS NOT NULL AND v.processing_status = 'SCORING' LIMIT 1", nativeQuery = true)
        Optional<Video> findFirstMissingSpeechScore();

        @Query(value = "SELECT v.* FROM video v " +
                       "LEFT JOIN (SELECT video_id, COUNT(*) AS like_count FROM likes WHERE is_like = 1 GROUP BY video_id) lc " +
                       "ON v.id = lc.video_id " +
                       "WHERE (v.processing_status IS NULL OR v.processing_status NOT IN ('PROCESSING','SCORING')) " +
                       "AND v.user_id NOT IN (:hidden) " +
                       "ORDER BY COALESCE(lc.like_count, 0) DESC",
               countQuery = "SELECT COUNT(*) FROM video v WHERE (v.processing_status IS NULL OR v.processing_status NOT IN ('PROCESSING','SCORING')) AND v.user_id NOT IN (:hidden)",
               nativeQuery = true)
        Page<Video> findAllOrderByLikeCountDesc(@Param("hidden") List<Long> hiddenUserIds, Pageable pageable);

        List<Video> findAllByOrderByCreatedAtDesc();

        Page<Video> findAllByOrderByCreatedAtDesc(Pageable pageable);

}
