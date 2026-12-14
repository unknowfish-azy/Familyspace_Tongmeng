package com.familyspace.social;

import com.familyspace.common.BizException;
import com.familyspace.user.UserAccount;
import com.familyspace.user.UserAccountRepository;
import com.familyspace.user.UserProfile;
import com.familyspace.user.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PostService {
    private final PostRepository postRepository;
    private final PostLikeRepository likeRepository;
    private final PostCommentRepository commentRepository;
    private final UserAccountRepository accountRepository;
    private final UserProfileRepository profileRepository;

    public PostService(PostRepository postRepository, PostLikeRepository likeRepository, PostCommentRepository commentRepository,
                       UserAccountRepository accountRepository, UserProfileRepository profileRepository) {
        this.postRepository = postRepository;
        this.likeRepository = likeRepository;
        this.commentRepository = commentRepository;
        this.accountRepository = accountRepository;
        this.profileRepository = profileRepository;
    }

    public Post create(Long userId, SocialDtos.CreatePostRequest req) {
        Post post = new Post();
        post.setUserId(userId);
        post.setContent(req.content());
        post.setVisibility(req.visibility() == null ? "FRIENDS" : req.visibility());
        return postRepository.save(post);
    }

    public List<SocialDtos.PostDto> feed() {
        List<Post> posts = postRepository.findTop50ByOrderByCreatedAtDesc();
        if (posts.isEmpty()) return List.of();

        Set<Long> userIds = posts.stream().map(Post::getUserId).collect(Collectors.toSet());
        Map<Long, UserAccount> accounts = accountRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserAccount::getId, a -> a));
        Map<Long, UserProfile> profiles = profileRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(UserProfile::getUserId, p -> p));

        return posts.stream().map(p -> {
            UserAccount acc = accounts.get(p.getUserId());
            UserProfile prof = profiles.get(p.getUserId());
            return new SocialDtos.PostDto(
                    p.getId(), p.getUserId(),
                    acc != null ? acc.getPublicId() : null,
                    prof != null ? prof.getNickname() : null,
                    prof != null ? prof.getAvatarUrl() : null,
                    p.getContent(), p.getVisibility(), p.getCreatedAt()
            );
        }).toList();
    }

    @Transactional
    public String toggleLike(Long postId, Long userId) {
        Post post = postRepository.findById(postId).orElseThrow(() -> new BizException("动态不存在"));
        return likeRepository.findByPostIdAndUserId(post.getId(), userId).map(like -> {
            likeRepository.delete(like);
            return "已取消点赞";
        }).orElseGet(() -> {
            PostLike like = new PostLike();
            like.setPostId(postId);
            like.setUserId(userId);
            likeRepository.save(like);
            return "点赞成功";
        });
    }

    public PostComment comment(Long postId, Long userId, SocialDtos.CommentRequest req) {
        if (!postRepository.existsById(postId)) throw new BizException("动态不存在");
        PostComment comment = new PostComment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(req.content());
        comment.setParentId(req.parentId());
        return commentRepository.save(comment);
    }

    @Transactional
    public void delete(Long postId, Long userId) {
        System.out.println("[PostService.delete] postId=" + postId + ", userId=" + userId);
        Post post = postRepository.findById(postId).orElseThrow(() -> new BizException("动态不存在"));
        UserAccount operator = accountRepository.findById(userId).orElseThrow(() -> new BizException("用户不存在"));
        boolean isOwner = post.getUserId().equals(userId);
        boolean isAdmin = "ADMIN".equals(operator.getRole()) || "SUPER_ADMIN".equals(operator.getRole());
        System.out.println("[PostService.delete] postUserId=" + post.getUserId() + ", operatorRole=" + operator.getRole() + ", isOwner=" + isOwner + ", isAdmin=" + isAdmin);
        if (!isOwner && !isAdmin) throw new BizException("没有权限删除此动态");
        likeRepository.deleteByPostId(postId);
        commentRepository.deleteByPostId(postId);
        postRepository.delete(post);
        System.out.println("[PostService.delete] 删除成功 postId=" + postId);
    }
}
