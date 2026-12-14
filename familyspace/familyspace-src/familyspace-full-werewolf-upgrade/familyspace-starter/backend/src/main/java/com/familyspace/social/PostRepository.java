package com.familyspace.social;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findTop50ByOrderByCreatedAtDesc();
    List<Post> findTop50ByUserIdOrderByCreatedAtDesc(Long userId);
}
