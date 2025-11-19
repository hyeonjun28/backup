package com.example.demo.controller;

import com.example.demo.CustomUserDetails; 
import com.example.demo.domain.Post;
import com.example.demo.repository.PostRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/posts")
public class PostController {

    private final PostRepository postRepository;

    public PostController(PostRepository postRepository) {
        this.postRepository = postRepository;
    }

    // DTO 레코드
    public static record PostCreateReq(String title, String content) {}
    public static record PostUpdateReq(String title, String content) {}

    // 글 작성
    @PostMapping
    public ResponseEntity<?> create(@RequestBody PostCreateReq req,
                                    @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }

        Post p = new Post();
        p.setTitle(req.title());
        p.setContent(req.content());
        p.setAuthor(userDetails.getUsername()); // CustomUserDetails.getUsername()이 이메일 반환
        postRepository.save(p);
        return ResponseEntity.ok(p);
    }

    // 글 전체 조회
    @GetMapping
    public List<Post> list() {
        return postRepository.findAll();
    }

    // 글 단건 조회
    @GetMapping("/{id}")
    public Post getOne(@PathVariable("id") Long id) {
        return postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("post not found: " + id));
    }

    // 글 수정 (작성자만)
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable("id") Long id,
                                    @RequestBody PostUpdateReq req,
                                    @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }

        Post p = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("post not found: " + id));

        if (!p.getAuthor().equals(userDetails.getUsername())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("작성자만 수정 가능합니다.");
        }

        p.setTitle(req.title());
        p.setContent(req.content());
        postRepository.save(p);
        return ResponseEntity.ok(p);
    }

    // 글 삭제 (작성자만)
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable("id") Long id,
                                    @AuthenticationPrincipal CustomUserDetails userDetails) {

        if (userDetails == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("로그인이 필요합니다.");
        }

        Post p = postRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("post not found: " + id));

        if (!p.getAuthor().equals(userDetails.getUsername())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("작성자만 삭제 가능합니다.");
        }

        postRepository.delete(p);
        return ResponseEntity.ok("삭제 완료: " + id);
    }
}
