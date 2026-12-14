package com.familyspace.social;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

public interface PostCommentRepository extends JpaRepository<PostComment, Long> {
    List<PostComment> findByPostIdOrderByCreatedAtAsc(Long postId);
    @Modifying
    @Transactional
    @Query("DELETE FROM PostComment pc WHERE pc.postId = :postId")
    void deleteByPostId(@Param("postId") Long postId);
}
