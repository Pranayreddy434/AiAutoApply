package com.autoapply.service;

import com.autoapply.dto.ResumeParseResult;
import com.autoapply.exception.FileProcessingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.parser.pdf.PDFParser;
import org.apache.tika.parser.microsoft.OfficeParser;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResumeParserService {

    private final AiService aiService;

    private static final List<String> COMMON_TECH_SKILLS = Arrays.asList(
            "Java", "Python", "JavaScript", "TypeScript", "C++", "C#", "Go", "Rust", "Ruby",
            "Angular", "React", "Vue", "Node.js", "Spring Boot", "Django", "FastAPI", "Express",
            "PostgreSQL", "MySQL", "MongoDB", "Redis", "Elasticsearch",
            "Docker", "Kubernetes", "AWS", "Azure", "GCP", "Terraform",
            "Git", "Jenkins", "GitHub Actions", "CI/CD",
            "Machine Learning", "Deep Learning", "TensorFlow", "PyTorch",
            "REST", "GraphQL", "Microservices", "Kafka", "RabbitMQ",
            "HTML", "CSS", "SASS", "Tailwind", "Bootstrap",
            "Linux", "Bash", "PowerShell", "Agile", "Scrum");

    public String extractText(MultipartFile file) {
        try {
            Tika tika = new Tika();
            return tika.parseToString(file.getInputStream());
        } catch (Exception e) {
            log.error("Error extracting text from resume: {}", e.getMessage());
            throw new FileProcessingException("Failed to parse resume: " + e.getMessage());
        }
    }

    public ResumeParseResult parseResume(MultipartFile file) {
        String rawText = extractText(file);
        return parseResumeText(rawText);
    }

    public ResumeParseResult parseResumeText(String rawText) {
        log.debug("Parsing resume text of length: {}", rawText.length());

        // Extract skills by matching against known skill keywords
        List<String> detectedSkills = new ArrayList<>();
        for (String skill : COMMON_TECH_SKILLS) {
            if (rawText.toLowerCase().contains(skill.toLowerCase())) {
                detectedSkills.add(skill);
            }
        }

        // Extract years of experience using regex
        Integer yearsOfExperience = extractYearsOfExperience(rawText);

        // Use AI to enhance the extraction
        try {
            return aiService.enhanceResumeExtraction(rawText, detectedSkills, yearsOfExperience);
        } catch (Exception e) {
            log.warn("AI enhancement failed, using basic extraction: {}", e.getMessage());
            return ResumeParseResult.builder()
                    .rawText(rawText)
                    .skills(String.join(", ", detectedSkills))
                    .yearsOfExperience(yearsOfExperience)
                    .build();
        }
    }

    private Integer extractYearsOfExperience(String text) {
        Pattern pattern = Pattern.compile(
                "(?i)(\\d+)\\+?\\s*(?:years?|yrs?)\\s*(?:of\\s*)?(?:experience|exp)",
                Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(text);
        int maxYears = 0;
        while (matcher.find()) {
            int years = Integer.parseInt(matcher.group(1));
            maxYears = Math.max(maxYears, years);
        }
        return maxYears > 0 ? maxYears : null;
    }
}
