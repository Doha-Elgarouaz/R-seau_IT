package ma.emsi.pfa.itnetwork.service;

import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;

/**
 * Extracteur léger de texte et compétences IT depuis un document PDF (flux bruts & FlateDecode)
 * sans dépendance externe lourde.
 */
@Component
public class PdfTextExtractor {

    private static final List<String> TECH_DICTIONARY = List.of(
            "Java", "Spring Boot", "Spring Security", "Spring Data", "Hibernate", "JPA",
            "React", "TypeScript", "JavaScript", "Angular", "Vue.js", "Next.js", "Node.js",
            "Python", "Django", "FastAPI", "PostgreSQL", "MySQL", "MongoDB", "Redis",
            "Docker", "Kubernetes", "Git", "GitHub Actions", "CI/CD", "Linux",
            "AWS", "Azure", "REST", "Microservices", "Tailwind", "HTML", "CSS", "LLM"
    );

    private static final Pattern STREAM_PATTERN = Pattern.compile("stream\\r?\\n(.*?)\\r?\\nendstream", Pattern.DOTALL);

    public List<String> extractSkills(byte[] pdfBytes) {
        String extracted = extractReadableText(pdfBytes);
        String lower = extracted.toLowerCase();
        LinkedHashSet<String> found = new LinkedHashSet<>();
        for (String tech : TECH_DICTIONARY) {
            if (lower.contains(tech.toLowerCase())) {
                found.add(tech);
            }
        }
        return new ArrayList<>(found);
    }

    public String extractReadableText(byte[] pdfBytes) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String rawIso = new String(pdfBytes, StandardCharsets.ISO_8859_1);
        sb.append(rawIso).append('\n');

        Matcher matcher = STREAM_PATTERN.matcher(rawIso);
        while (matcher.find()) {
            byte[] streamBytes = matcher.group(1).getBytes(StandardCharsets.ISO_8859_1);
            String inflated = tryInflate(streamBytes);
            if (!inflated.isEmpty()) {
                sb.append(inflated).append('\n');
            }
        }
        return sb.toString();
    }

    private String tryInflate(byte[] data) {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(data);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int guard = 0;
            while (!inflater.finished() && guard++ < 512) {
                int count = inflater.inflate(buffer);
                if (count == 0) break;
                out.write(buffer, 0, count);
            }
            return out.toString(StandardCharsets.ISO_8859_1);
        } catch (Exception ignored) {
            return "";
        } finally {
            inflater.end();
        }
    }
}
