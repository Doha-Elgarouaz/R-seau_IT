package ma.emsi.pfa.itnetwork.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.dto.PostDtos.*;
import ma.emsi.pfa.itnetwork.security.AuthenticatedUser;
import ma.emsi.pfa.itnetwork.service.PostService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Pattern GRASP Contrôleur (Tableau 13 du rapport PFA).
 */
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @GetMapping
    public ResponseEntity<List<PostResponse>> listerPostsPublics() {
        return ResponseEntity.ok(postService.listerPostsPublics());
    }

    @PostMapping
    public ResponseEntity<PostResponse> publierPost(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreatePostRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(postService.publierPost(user.getUserId(), request.contenu()));
    }

    @GetMapping("/{postId}/commentaires")
    public ResponseEntity<List<CommentResponse>> listerCommentaires(@PathVariable Long postId) {
        return ResponseEntity.ok(postService.listerCommentaires(postId));
    }

    @PostMapping("/{postId}/commentaires")
    public ResponseEntity<CommentResponse> ajouterCommentaire(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long postId,
            @Valid @RequestBody CreateCommentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(postService.ajouterCommentaire(user.getUserId(), postId, request.texte()));
    }

    @PostMapping("/{postId}/signaler")
    public ResponseEntity<Void> signalerPost(@PathVariable Long postId) {
        postService.signalerPost(postId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/commentaires/{commentId}/signaler")
    public ResponseEntity<Void> signalerCommentaire(@PathVariable Long commentId) {
        postService.signalerCommentaire(commentId);
        return ResponseEntity.noContent().build();
    }
}
