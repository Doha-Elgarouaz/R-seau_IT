package ma.emsi.pfa.itnetwork.controller;

import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.dto.AuthDtos.TalentProfileResponse;
import ma.emsi.pfa.itnetwork.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/talents")
@RequiredArgsConstructor
public class TalentController {

    private final AuthService authService;

    @GetMapping
    @PreAuthorize("hasAnyRole('RESP_ENTREPRISE', 'ADMIN')")
    public ResponseEntity<List<TalentProfileResponse>> rechercherTalents(
            @RequestParam(required = false, defaultValue = "") String tech) {
        return ResponseEntity.ok(authService.rechercherTalents(tech));
    }
}
