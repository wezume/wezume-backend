package com.example.vprofile.logincredentials;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);

    Optional<User> findByShareToken(String shareToken);

    // Writes only the new column, only if it is still empty: no other user data is touched.
    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.shareToken = :token WHERE u.id = :id AND u.shareToken IS NULL")
    int setShareTokenIfAbsent(@Param("id") Long id, @Param("token") String token);

    // Scalar read straight from the database (an entity read could return a stale cached copy).
    @Query("SELECT u.shareToken FROM User u WHERE u.id = :id")
    String findShareTokenById(@Param("id") Long id);
    @SuppressWarnings("override")
    boolean existsById(Long id);
    boolean existsByEmail(String email);
    boolean existsByPhoneNumber(String phoneNumber);
     @Query("SELECT COUNT(u) FROM User u")
    long countAllUsers();

    @Query("SELECT COUNT(u) FROM User u WHERE u.jobOption = 'Employer'")
long countRecruiters();
List<User> findByJobOption(String jobOption);

List<User> findAllByIdIn(List<Long> userIds);

long countByJobid(String jobid);

long countByCohortCodeId(Long cohortCodeId);

    // Private-video owners (small list): used to hide their videos from viewers who may not see them.
    @Query("SELECT u.id FROM User u WHERE u.videoPrivate = true")
    List<Long> findPrivateUserIds();

    // Same, but keeps students of the given cohort codes visible (their own placement cell).
    @Query("SELECT u.id FROM User u WHERE u.videoPrivate = true AND (u.cohortCodeId IS NULL OR u.cohortCodeId NOT IN :codeIds)")
    List<Long> findPrivateUserIdsOutside(@Param("codeIds") List<Long> codeIds);

    @Modifying
    @Transactional
    @Query("UPDATE User u SET u.videoPrivate = :value WHERE u.id = :id")
    int setVideoPrivate(@Param("id") Long id, @Param("value") boolean value);

    @Query("SELECT u.videoPrivate FROM User u WHERE u.id = :id")
    Boolean findVideoPrivateById(@Param("id") Long id);

}
