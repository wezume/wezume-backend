package com.example.vprofile.successstories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SuccessStoryRepository extends JpaRepository<SuccessStory, Long> {
    List<SuccessStory> findAllByOrderByIdAsc();
}
