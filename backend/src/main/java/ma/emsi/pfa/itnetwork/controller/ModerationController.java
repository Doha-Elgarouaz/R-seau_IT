package ma.emsi.pfa.itnetwork.controller;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.dto.ModerationDtos.ModerationQueueResponse;
import ma.emsi.pfa.itnetwork.service.ModerationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/moderation")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class ModerationController {

    private final ModerationService moderationService;

    @GetMapping("/signalements")
    public ResponseEntity<ModerationQueueResponse> listerSignalements() {
        return ResponseEntity.ok(moderationService.listerContenusSignales());
    }

    @PatchMapping("/posts/{postId}")
    public ResponseEntity<Void> modererPost(@PathVariable Long postId, @RequestParam String action) {
        moderationService.modererPost(postId, action);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/commentaires/{commentId}")
    public ResponseEntity<Void> modererCommentaire(@PathVariable Long commentId, @RequestParam String action) {
        moderationService.modererCommentaire(commentId, action);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/salons/{salonId}")
    public ResponseEntity<Void> modererSalon(@PathVariable Long salonId, @RequestParam String action) {
        moderationService.modererSalon(salonId, action);
        return ResponseEntity.noContent().build();
    }
}
