package com.familyspace.social;

import com.familyspace.common.ApiResponse;
import com.familyspace.security.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
public class PostController {
    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    @PostMapping
    public ApiResponse<Post> create(Authentication authentication, @Valid @RequestBody SocialDtos.CreatePostRequest req) {
        return ApiResponse.ok(postService.create(SecurityUtils.currentUserId(authentication), req));
    }

    @GetMapping("/friends")
    public ApiResponse<List<SocialDtos.PostDto>> friendsFeed() {
        // 起步版本先返回最近 50 条；之后可以结合 friend_relation 做好友过滤。
        return ApiResponse.ok(postService.feed());
    }

    @PostMapping("/{id}/like")
    public ApiResponse<String> like(Authentication authentication, @PathVariable Long id) {
        return ApiResponse.ok(postService.toggleLike(id, SecurityUtils.currentUserId(authentication)));
    }

    @PostMapping("/{id}/comments")
    public ApiResponse<PostComment> comment(Authentication authentication, @PathVariable Long id,
                                            @Valid @RequestBody SocialDtos.CommentRequest req) {
        return ApiResponse.ok(postService.comment(id, SecurityUtils.currentUserId(authentication), req));
    }

    @PostMapping("/{id}/delete")
    public ApiResponse<String> delete(Authentication authentication, @PathVariable Long id) {
        postService.delete(id, SecurityUtils.currentUserId(authentication));
        return ApiResponse.ok("删除成功");
    }
}
