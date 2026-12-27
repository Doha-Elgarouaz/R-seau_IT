package ma.emsi.pfa.itnetwork.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.dto.SalonDtos.*;
import ma.emsi.pfa.itnetwork.security.AuthenticatedUser;
import ma.emsi.pfa.itnetwork.service.SalonService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Pattern GRASP Contrôleur (Tableau 13 du rapport PFA).
 */
@RestController
@RequestMapping("/api/salons")
@RequiredArgsConstructor
public class SalonController {

    private final SalonService salonService;

    @GetMapping
    public ResponseEntity<List<SalonResponse>> listerSalons(@AuthenticationPrincipal AuthenticatedUser user) {
        Long userId = user != null ? user.getUserId() : null;
        return ResponseEntity.ok(salonService.listerSalons(userId));
    }

    @PostMapping
    public ResponseEntity<SalonResponse> creerSalon(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateSalonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(salonService.creerSalon(user.getUserId(), request));
    }

    @PostMapping("/{salonId}/rejoindre")
    public ResponseEntity<AdhesionResponse> rejoindreSalon(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long salonId) {
        return ResponseEntity.ok(salonService.rejoindreSalon(user.getUserId(), salonId));
    }

    @GetMapping("/{salonId}/adhesions-en-attente")
    public ResponseEntity<List<AdhesionResponse>> listerAdhesionsEnAttente(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long salonId) {
        return ResponseEntity.ok(salonService.listerAdhesionsEnAttente(user.getUserId(), salonId));
    }

    @PatchMapping("/{salonId}/adhesions/{membreId}/approuver")
    public ResponseEntity<AdhesionResponse> approuverAdhesion(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long salonId,
            @PathVariable Long membreId) {
        return ResponseEntity.ok(salonService.traiterAdhesion(user.getUserId(), salonId, membreId, true));
    }

    @PatchMapping("/{salonId}/adhesions/{membreId}/refuser")
    public ResponseEntity<AdhesionResponse> refuserAdhesion(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long salonId,
            @PathVariable Long membreId) {
        return ResponseEntity.ok(salonService.traiterAdhesion(user.getUserId(), salonId, membreId, false));
    }

    @GetMapping("/{salonId}/session-active")
    public ResponseEntity<SessionChatResponse> sessionActive(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long salonId) {
        return ResponseEntity.ok(salonService.obtenirOuOuvrirSessionActive(user.getUserId(), salonId));
    }

    @GetMapping("/{salonId}/sessions")
    public ResponseEntity<List<SessionChatResponse>> listerSessions(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long salonId) {
        return ResponseEntity.ok(salonService.listerSessions(user.getUserId(), salonId));
    }

    @PostMapping("/{salonId}/sessions/nouvelle")
    public ResponseEntity<SessionChatResponse> cloturerEtNouvelleSession(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long salonId) {
        return ResponseEntity.ok(salonService.cloturerEtNouvelleSession(user.getUserId(), salonId));
    }

    @GetMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<List<MessageResponse>> listerMessages(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long sessionId) {
        return ResponseEntity.ok(salonService.listerMessages(user.getUserId(), sessionId));
    }

    @PostMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<MessageResponse> envoyerMessage(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long sessionId,
            @Valid @RequestBody SendMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(salonService.envoyerMessage(user.getUserId(), sessionId, request.contenu()));
    }

    @PostMapping("/sessions/{sessionId}/assistant")
    public ResponseEntity<AssistantResponse> solliciterAssistant(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable Long sessionId,
            @Valid @RequestBody AssistantRequest request) {
        return ResponseEntity.ok(salonService.solliciterAssistantIA(user.getUserId(), sessionId, request));
    }

    @PostMapping("/{salonId}/signaler")
    public ResponseEntity<Void> signalerSalon(@PathVariable Long salonId) {
        salonService.signalerSalon(salonId);
        return ResponseEntity.noContent().build();
    }
}
