package ma.emsi.pfa.itnetwork.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.CandidatureResponse;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.NotificationResponse;
import ma.emsi.pfa.itnetwork.dto.OffreDtos.PlanifierEntretienRequest;
import ma.emsi.pfa.itnetwork.security.AuthenticatedUser;
import ma.emsi.pfa.itnetwork.service.CandidatureService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Pattern GRASP Contrôleur (Tableau 13 du rapport PFA).
 */
@RestController
@RequestMapping("/api/candidatures")
@RequiredArgsConstructor
public class CandidatureController {

    private final CandidatureService candidatureService;

    @PostMapping(value = "/offres/{offreId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CANDIDAT')")
    public ResponseEntity<CandidatureResponse> soumettreCandidature(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long offreId,
            @RequestPart("cv") MultipartFile cv,
            @RequestParam(value = "message", required = false, defaultValue = "") String message) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(candidatureService.soumettreCandidature(user.getUserId(), offreId, cv, message));
    }

    @GetMapping("/mes-candidatures")
    @PreAuthorize("hasRole('CANDIDAT')")
    public ResponseEntity<List<CandidatureResponse>> listerMesCandidatures(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(candidatureService.listerMesCandidatures(user.getUserId()));
    }

    @PatchMapping("/{candidatureId}/retirer")
    @PreAuthorize("hasRole('CANDIDAT')")
    public ResponseEntity<CandidatureResponse> retirerCandidature(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long candidatureId) {
        return ResponseEntity.ok(candidatureService.retirerCandidature(user.getUserId(), candidatureId));
    }

    @GetMapping("/offres/{offreId}")
    @PreAuthorize("hasRole('RESP_ENTREPRISE')")
    public ResponseEntity<List<CandidatureResponse>> listerCandidaturesOffre(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long offreId) {
        return ResponseEntity.ok(candidatureService.listerCandidaturesOffre(user.getUserId(), offreId));
    }

    @GetMapping(value = "/offres/{offreId}/export-csv", produces = "text/csv; charset=UTF-8")
    @PreAuthorize("hasRole('RESP_ENTREPRISE')")
    public ResponseEntity<String> exportCandidaturesCsv(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long offreId) {
        String csv = candidatureService.exportCandidaturesCsv(user.getUserId(), offreId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"candidatures-offre-" + offreId + ".csv\"")
                .body(csv);
    }

    @PatchMapping("/{candidatureId}/preselectionner")
    @PreAuthorize("hasRole('RESP_ENTREPRISE')")
    public ResponseEntity<CandidatureResponse> preselectionner(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long candidatureId) {
        return ResponseEntity.ok(candidatureService.preselectionnerCandidature(user.getUserId(), candidatureId));
    }

    @PatchMapping("/{candidatureId}/entretien")
    @PreAuthorize("hasRole('RESP_ENTREPRISE')")
    public ResponseEntity<CandidatureResponse> planifierEntretien(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long candidatureId,
            @Valid @RequestBody PlanifierEntretienRequest request) {
        return ResponseEntity.ok(candidatureService.planifierEntretien(user.getUserId(), candidatureId, request));
    }

    @PatchMapping("/{candidatureId}/accepter")
    @PreAuthorize("hasRole('RESP_ENTREPRISE')")
    public ResponseEntity<CandidatureResponse> accepter(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long candidatureId) {
        return ResponseEntity.ok(candidatureService.traiterCandidature(user.getUserId(), candidatureId, true));
    }

    @PatchMapping("/{candidatureId}/refuser")
    @PreAuthorize("hasRole('RESP_ENTREPRISE')")
    public ResponseEntity<CandidatureResponse> refuser(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long candidatureId) {
        return ResponseEntity.ok(candidatureService.traiterCandidature(user.getUserId(), candidatureId, false));
    }

    @GetMapping("/{candidatureId}/cv")
    public ResponseEntity<Resource> telechargerCv(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long candidatureId) {
        Resource resource = candidatureService.chargerCv(user.getUserId(), candidatureId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @GetMapping("/notifications")
    public ResponseEntity<List<NotificationResponse>> listerNotifications(
            @AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(candidatureService.listerNotifications(user.getUserId()));
    }

    @PostMapping("/notifications/lire")
    public ResponseEntity<Void> marquerLues(@AuthenticationPrincipal AuthenticatedUser user) {
        candidatureService.marquerNotificationsLues(user.getUserId());
        return ResponseEntity.noContent().build();
    }
}
