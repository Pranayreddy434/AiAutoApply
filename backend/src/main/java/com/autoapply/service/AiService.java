package com.autoapply.service;

import com.autoapply.dto.ResumeParseResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
public class AiService {

    @Value("${ai.provider:openai}")
    private String provider;

    @Value("${ai.openai.api-key}")
    private String openaiApiKey;

    @Value("${ai.openai.base-url}")
    private String openaiBaseUrl;

    @Value("${ai.openai.model}")
    private String openaiModel;

    @Value("${ai.gemini.api-key}")
    private String geminiApiKey;

    @Value("${ai.gemini.base-url}")
    private String geminiBaseUrl;

    @Value("${ai.gemini.model}")
    private String geminiModel;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    public ResumeParseResult enhanceResumeExtraction(String resumeText, List<String> detectedSkills, Integer years) {
        String prompt = """
                Analyze this resume text and extract structured information. Return ONLY valid JSON.

                Resume Text:
                %s

                Return JSON with these fields:
                {
                  "skills": "comma separated list of all technical and soft skills",
                  "experience": "brief summary of work experience",
                  "jobTitles": "comma separated list of previous job titles",
                  "technologies": "comma separated list of all technologies and tools",
                  "yearsOfExperience": number or null,
                  "summary": "2-3 sentence professional summary",
                  "education": "highest education qualification",
                  "certifications": "comma separated list of certifications"
                }
                """.formatted(resumeText.substring(0, Math.min(resumeText.length(), 6000)));

        try {
            String response = callAi(prompt);
            JsonNode json = extractJson(response);

            return ResumeParseResult.builder()
                    .rawText(resumeText)
                    .skills(getJsonText(json, "skills", String.join(", ", detectedSkills)))
                    .experience(getJsonText(json, "experience", ""))
                    .jobTitles(getJsonText(json, "jobTitles", ""))
                    .technologies(getJsonText(json, "technologies", ""))
                    .yearsOfExperience(json.has("yearsOfExperience") && !json.get("yearsOfExperience").isNull()
                            ? json.get("yearsOfExperience").asInt()
                            : years)
                    .summary(getJsonText(json, "summary", ""))
                    .education(getJsonText(json, "education", ""))
                    .certifications(getJsonText(json, "certifications", ""))
                    .build();
        } catch (Exception e) {
            log.error("AI resume extraction failed: {}", e.getMessage());
            return ResumeParseResult.builder()
                    .rawText(resumeText)
                    .skills(String.join(", ", detectedSkills))
                    .yearsOfExperience(years)
                    .build();
        }
    }

    public double calculateMatchScore(String resumeSkills, String resumeText, String jobDescription, String jobSkills) {
        String prompt = """
                You are a job matching expert. Calculate the match percentage between this resume and job description.

                Resume Skills: %s

                Resume Text (excerpt): %s

                Job Required Skills: %s

                Job Description: %s

                Return ONLY a JSON object like: {"score": 85, "reasoning": "explanation"}
                Score must be between 0-100.
                """.formatted(
                resumeSkills,
                resumeText != null ? resumeText.substring(0, Math.min(resumeText.length(), 2000)) : "",
                jobSkills,
                jobDescription != null ? jobDescription.substring(0, Math.min(jobDescription.length(), 2000)) : "");

        try {
            String response = callAi(prompt);
            JsonNode json = extractJson(response);
            return json.has("score") ? json.get("score").asDouble() : calculateBasicScore(resumeSkills, jobSkills);
        } catch (Exception e) {
            log.error("AI match scoring failed: {}", e.getMessage());
            return calculateBasicScore(resumeSkills, jobSkills);
        }
    }

    public String optimizeResumeLine(String originalLine, String jobDescription) {
        String prompt = """
                Rewrite this resume bullet point to better match the following job description.
                Keep it concise, impactful, and use action verbs. Return ONLY the rewritten line.

                Original: %s

                Job Description excerpt: %s
                """.formatted(originalLine, jobDescription.substring(0, Math.min(jobDescription.length(), 1000)));

        try {
            return callAi(prompt).trim();
        } catch (Exception e) {
            log.error("Resume optimization failed: {}", e.getMessage());
            return originalLine;
        }
    }

    public String generateCoverLetter(String userName, String userSkills, String userExperience,
            String jobTitle, String company, String jobDescription) {
        String prompt = """
                Generate a professional, personalized cover letter for this job application.
                Keep it under 300 words. Be specific and compelling.

                Applicant Name: %s
                Applicant Skills: %s
                Applicant Experience: %s

                Job Title: %s
                Company: %s
                Job Description excerpt: %s

                Write the cover letter body (no headers/addresses needed):
                """.formatted(
                userName, userSkills, userExperience,
                jobTitle, company,
                jobDescription.substring(0, Math.min(jobDescription.length(), 1500)));

        try {
            return callAi(prompt).trim();
        } catch (Exception e) {
            log.error("Cover letter generation failed: {}", e.getMessage());
            return generateBasicCoverLetter(userName, jobTitle, company);
        }
    }

    public String identifyQuestionIntent(String questionText) {
        String prompt = """
                Map this job application question to a simple uppercase INTENT_KEY.
                Available keys: 
                - WILLING_TO_RELOCATE
                - NOTICE_PERIOD
                - CURRENT_CTC
                - EXPECTED_CTC
                - YEARS_OF_EXPERIENCE
                - RELEVANT_EXPERIENCE
                - HIGHEST_QUALIFICATION
                - CURRENT_LOCATION
                - GENDER
                - ETHNICITY
                - SPONSORSHIP_REQUIRED
                - OTHER (if none match)

                Question: "%s"

                Return ONLY the key.
                """.formatted(questionText);

        try {
            String intent = callAi(prompt).trim().toUpperCase().replaceAll("[^A-Z_]", "");
            return intent.isBlank() ? "OTHER" : intent;
        } catch (Exception e) {
            log.error("AI intent identification failed: {}", e.getMessage());
            return "OTHER";
        }
    }

    private String callAi(String prompt) throws Exception {
        if ("gemini".equalsIgnoreCase(provider)) {
            return callGemini(prompt);
        } else {
            return callOpenAI(prompt);
        }
    }

    private String callOpenAI(String prompt) throws Exception {
        String requestBody = objectMapper.writeValueAsString(Map.of(
                "model", openaiModel,
                "messages", List.of(Map.of("role", "user", "content", prompt)),
                "temperature", 0.3,
                "max_tokens", 2000));

        Request request = new Request.Builder()
                .url(openaiBaseUrl + "/chat/completions")
                .post(RequestBody.create(requestBody, MediaType.parse("application/json")))
                .header("Authorization", "Bearer " + openaiApiKey)
                .header("Content-Type", "application/json")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("OpenAI API error: " + response.code() + " " + response.message());
            }
            String responseBody = response.body().string();
            JsonNode json = objectMapper.readTree(responseBody);
            return json.path("choices").get(0).path("message").path("content").asText();
        }
    }

    private String callGemini(String prompt) throws Exception {
        String requestBody = objectMapper.writeValueAsString(Map.of(
                "contents", List.of(Map.of(
                        "parts", List.of(Map.of("text", prompt))))));

        String url = geminiBaseUrl + "/" + geminiModel + ":generateContent?key=" + geminiApiKey;
        Request request = new Request.Builder()
                .url(url)
                .post(RequestBody.create(requestBody, MediaType.parse("application/json")))
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("Gemini API error: " + response.code());
            }
            String responseBody = response.body().string();
            JsonNode json = objectMapper.readTree(responseBody);
            return json.path("candidates").get(0)
                    .path("content").path("parts").get(0).path("text").asText();
        }
    }

    private JsonNode extractJson(String text) throws Exception {
        // Try to extract JSON from the response if wrapped in markdown
        String cleaned = text.trim();
        if (cleaned.contains("```json")) {
            cleaned = cleaned.substring(cleaned.indexOf("```json") + 7);
            cleaned = cleaned.substring(0, cleaned.lastIndexOf("```")).trim();
        } else if (cleaned.contains("```")) {
            cleaned = cleaned.substring(cleaned.indexOf("```") + 3);
            cleaned = cleaned.substring(0, cleaned.lastIndexOf("```")).trim();
        }
        return objectMapper.readTree(cleaned);
    }

    private double calculateBasicScore(String resumeSkills, String jobSkills) {
        if (resumeSkills == null || jobSkills == null)
            return 0.0;
        String[] resumeArr = resumeSkills.toLowerCase().split("[,;]");
        String[] jobArr = jobSkills.toLowerCase().split("[,;]");
        long matched = Arrays.stream(jobArr)
                .filter(skill -> Arrays.stream(resumeArr).anyMatch(r -> r.trim().contains(skill.trim())))
                .count();
        return jobArr.length > 0 ? (double) matched / jobArr.length * 100 : 0.0;
    }

    private String generateBasicCoverLetter(String name, String jobTitle, String company) {
        return String.format("""
                Dear Hiring Manager,

                I am writing to express my strong interest in the %s position at %s.
                With my background and skills, I am confident in my ability to contribute
                effectively to your team.

                I look forward to the opportunity to discuss how my experience aligns with
                your requirements.

                Best regards,
                %s
                """, jobTitle, company, name);
    }

    private String getJsonText(JsonNode node, String field, String defaultValue) {
        return node.has(field) && !node.get(field).isNull() ? node.get(field).asText() : defaultValue;
    }
}
