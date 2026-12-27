package ma.emsi.pfa.itnetwork.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.domain.enums.TypeOffre;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.*;
import ma.emsi.pfa.itnetwork.security.AuthenticatedUser;
import ma.emsi.pfa.itnetwork.service.MatchingService;
import ma.emsi.pfa.itnetwork.service.OffreService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/offres")
@RequiredArgsConstructor
public class OffreController {

    private final OffreService offreService;
    private final MatchingService matchingService;

    @GetMapping
    public ResponseEntity<List<OffreResponse>> listerOffres(@RequestParam(required = false) TypeOffre type) {
        return ResponseEntity.ok(offreService.listerOffres(type));
    }

    @GetMapping("/mes-offres")
    @PreAuthorize("hasRole('RESP_ENTREPRISE')")
    public ResponseEntity<List<OffreResponse>> listerMesOffres(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(offreService.listerMesOffres(user.getUserId()));
    }

    @GetMapping("/recommandations")
    @PreAuthorize("hasRole('CANDIDAT')")
    public ResponseEntity<List<OffreRecommandationResponse>> recommanderOffres(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(matchingService.recommanderOffres(user.getUserId()));
    }

    @GetMapping("/{offreId}")
    public ResponseEntity<OffreResponse> getOffre(@PathVariable Long offreId) {
        return ResponseEntity.ok(offreService.getOffre(offreId));
    }

    @GetMapping("/{offreId}/matching")
    @PreAuthorize("hasRole('CANDIDAT')")
    public ResponseEntity<MatchAnalysisResponse> analyserMatching(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long offreId) {
        return ResponseEntity.ok(matchingService.analyserMatching(user.getUserId(), offreId));
    }

    @PostMapping
    @PreAuthorize("hasRole('RESP_ENTREPRISE')")
    public ResponseEntity<OffreResponse> publierOffre(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateOffreRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(offreService.publierOffre(user.getUserId(), request));
    }
}
