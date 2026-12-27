package ma.emsi.pfa.itnetwork.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.emsi.pfa.itnetwork.dto.AuthDtos.*;
import ma.emsi.pfa.itnetwork.exception.BusinessException;
import ma.emsi.pfa.itnetwork.security.AuthenticatedUser;
import ma.emsi.pfa.itnetwork.service.AuthService;
import ma.emsi.pfa.itnetwork.service.PdfTextExtractor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final PdfTextExtractor pdfTextExtractor;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(authService.getProfile(user.getUserId()));
    }

    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(authService.updateProfile(user.getUserId(), request));
    }

    @PostMapping(value = "/me/cv-extract", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> extractSkillsFromCv(@RequestPart("cv") MultipartFile cv) {
        if (cv == null || cv.isEmpty()) {
            throw new BusinessException("Veuillez sélectionner un fichier PDF.");
        }
        String name = cv.getOriginalFilename() != null ? cv.getOriginalFilename() : "";
        if (!name.toLowerCase().endsWith(".pdf")) {
            throw new BusinessException("Le CV doit être au format PDF.");
        }
        try {
            byte[] bytes = cv.getBytes();
            String magic = new String(bytes, 0, Math.min(5, bytes.length), StandardCharsets.US_ASCII);
            if (!magic.startsWith("%PDF-")) {
                throw new BusinessException("Fichier PDF invalide.");
            }
            List<String> skills = pdfTextExtractor.extractSkills(bytes);
            return ResponseEntity.ok(Map.of("competences", skills));
        } catch (IOException e) {
            throw new BusinessException("Erreur lors de la lecture du CV PDF.");
        }
    }
}
