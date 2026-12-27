package ma.emsi.pfa.itnetwork.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.enums.TypeEvenement;
import ma.emsi.pfa.itnetwork.dto.EvenementDtos.CreateEvenementRequest;
import ma.emsi.pfa.itnetwork.dto.EvenementDtos.EvenementResponse;
import ma.emsi.pfa.itnetwork.security.AuthenticatedUser;
import ma.emsi.pfa.itnetwork.service.EvenementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evenements")
@RequiredArgsConstructor
public class EvenementController {

    private final EvenementService evenementService;

    @GetMapping
    public ResponseEntity<List<EvenementResponse>> listerEvenements(
            @RequestParam(required = false) TypeEvenement type,
            @AuthenticationPrincipal AuthenticatedUser user) {
        Long userId = user != null ? user.getUserId() : null;
        return ResponseEntity.ok(evenementService.listerEvenements(type, userId));
    }

    @PostMapping
    public ResponseEntity<EvenementResponse> creerEvenement(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateEvenementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(evenementService.creerEvenement(user.getUserId(), request));
    }

    @PostMapping("/{evenementId}/participer")
    public ResponseEntity<EvenementResponse> participer(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long evenementId) {
        return ResponseEntity.ok(evenementService.participer(user.getUserId(), evenementId));
    }

    @DeleteMapping("/{evenementId}/participer")
    public ResponseEntity<EvenementResponse> annulerParticipation(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long evenementId) {
        return ResponseEntity.ok(evenementService.annulerParticipation(user.getUserId(), evenementId));
    }
}
