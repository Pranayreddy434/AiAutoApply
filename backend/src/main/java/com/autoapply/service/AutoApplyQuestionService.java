package com.autoapply.service;

import com.autoapply.model.AutoApplyAnswer;
import com.autoapply.model.PlatformAccount;
import com.autoapply.repository.AutoApplyAnswerRepository;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AutoApplyQuestionService {

    private final AutoApplyAnswerRepository answerRepository;
    private final AiService aiService;

    public Map<String, String> getAnswers(String userId, PlatformAccount.PlatformName platform) {
        Map<String, String> answers = new HashMap<>();
        // 1. Get exact matches for this platform
        for (AutoApplyAnswer answer : answerRepository.findByUserIdAndPlatform(userId, platform)) {
            answers.put(answer.getQuestionKey(), answer.getAnswerValue());
        }
        
        // 2. Overlay broadly known intents if not already present
        for (AutoApplyAnswer answer : answerRepository.findByUserId(userId)) {
            if (answer.getIntentKey() != null && !answer.getIntentKey().equals("OTHER")) {
                // Key the intent so it can be used for lookup
                answers.put("INTENT_" + answer.getIntentKey(), answer.getAnswerValue());
            }
        }
        return answers;
    }

    public void saveAnswers(String userId, PlatformAccount.PlatformName platform, Map<String, String> answers) {
        if (answers == null || answers.isEmpty()) {
            return;
        }

        for (Map.Entry<String, String> entry : answers.entrySet()) {
            String label = entry.getKey().trim();
            String key = normalizeKey(label);
            String value = entry.getValue() == null ? "" : entry.getValue().trim();
            if (key.isBlank() || value.isBlank()) {
                continue;
            }

            String intentKey = aiService.identifyQuestionIntent(label);

            AutoApplyAnswer answer = answerRepository
                    .findByUserIdAndPlatformAndQuestionKey(userId, platform, key)
                    .orElseGet(() -> AutoApplyAnswer.builder()
                            .userId(userId)
                            .platform(platform)
                            .questionKey(key)
                            .build());

            answer.setQuestionLabel(label);
            answer.setAnswerValue(value);
            answer.setIntentKey(intentKey);
            answerRepository.save(answer);
        }
    }

    public QuestionFillResult fillKnownAnswers(Page page, String userId, PlatformAccount.PlatformName platform) {
        Map<String, String> memory = getAnswers(userId, platform);
        List<QuestionPrompt> missingQuestions = new ArrayList<>();
        Set<String> seenKeys = new HashSet<>();

        Locator fields = page.locator("input, textarea, select");
        int count = Math.min(fields.count(), 30);
        for (int i = 0; i < count; i++) {
            try {
                Locator field = fields.nth(i);
                FieldMetadata metadata = extractMetadata(field);
                if (metadata == null || metadata.key().isBlank() || !seenKeys.add(metadata.key())) {
                    continue;
                }

                // 1. Try exact key match
                String answer = memory.get(metadata.key());
                
                // 2. If no exact match, try AI Intent match
                if (answer == null || answer.isBlank()) {
                    String intent = aiService.identifyQuestionIntent(metadata.label());
                    if (!"OTHER".equals(intent)) {
                        answer = memory.get("INTENT_" + intent);
                    }
                }

                if (answer != null && !answer.isBlank()) {
                    fillField(field, metadata, answer);
                    continue;
                }

                boolean needsAnswer = metadata.required() || metadata.value().isBlank();
                if (needsAnswer) {
                    missingQuestions.add(new QuestionPrompt(
                            metadata.key(),
                            metadata.label(),
                            metadata.fieldType(),
                            metadata.options(),
                            true));
                }
            } catch (Exception e) {
                log.debug("Skipping auto-apply field extraction: {}", e.getMessage());
            }
        }

        return new QuestionFillResult(missingQuestions);
    }

    public Map<String, Object> buildQuestionResponse(
            PlatformAccount.PlatformName platform, List<QuestionPrompt> questions, String message) {
        return Map.of(
                "status", "QUESTIONS_REQUIRED",
                "message", message,
                "platform", platform.name(),
                "questions", questions);
    }

    private FieldMetadata extractMetadata(Locator field) {
        Object rawValue = field.evaluate("""
                el => {
                  const tag = (el.tagName || '').toLowerCase();
                  const type = tag === 'input' ? ((el.getAttribute('type') || 'text').toLowerCase()) : tag;
                  if (['hidden', 'submit', 'button', 'image', 'file'].includes(type)) return null;
                  if (el.disabled || el.readOnly) return null;
                  const style = window.getComputedStyle(el);
                  if (style.display === 'none' || style.visibility === 'hidden') return null;
                  const rect = el.getBoundingClientRect();
                  if (rect.width === 0 || rect.height === 0) return null;
                  const getLabel = () => {
                    if (el.labels && el.labels.length > 0) {
                      const text = Array.from(el.labels).map(l => l.innerText || l.textContent || '').join(' ').trim();
                      if (text) return text;
                    }
                    const ariaLabel = el.getAttribute('aria-label');
                    if (ariaLabel) return ariaLabel.trim();
                    const placeholder = el.getAttribute('placeholder');
                    if (placeholder) return placeholder.trim();
                    const name = el.getAttribute('name');
                    if (name) return name.trim();
                    const id = el.getAttribute('id');
                    if (id) return id.trim();
                    const labelEl = el.closest('label');
                    if (labelEl) return labelEl.innerText.trim();
                    const parentText = (el.closest('div, section, form')?.innerText || '').trim();
                    return parentText.split('\\n').map(v => v.trim()).find(Boolean) || '';
                  };
                  const options = tag === 'select'
                    ? Array.from(el.options || []).map(o => (o.textContent || '').trim()).filter(Boolean).slice(0, 20)
                    : [];
                  return {
                    label: getLabel(),
                    type,
                    tag,
                    required: el.required || el.getAttribute('aria-required') === 'true',
                    value: (el.value || '').trim(),
                    options
                  };
                }
                """);

        if (!(rawValue instanceof Map<?, ?> rawMap)) {
            return null;
        }

        Map<String, Object> raw = new HashMap<>();
        rawMap.forEach((key, value) -> raw.put(String.valueOf(key), value));

        String label = String.valueOf(raw.getOrDefault("label", "")).trim();
        if (label.isBlank()) {
            return null;
        }

        String fieldType = String.valueOf(raw.getOrDefault("type", "text")).trim();
        if ("radio".equals(fieldType) || "checkbox".equals(fieldType)) {
            return null;
        }

        @SuppressWarnings("unchecked")
        List<String> options = raw.get("options") instanceof List<?> values
                ? values.stream().map(String::valueOf).filter(v -> !v.isBlank()).toList()
                : List.of();

        return new FieldMetadata(
                normalizeKey(label),
                sanitizeLabel(label),
                fieldType,
                Boolean.parseBoolean(String.valueOf(raw.getOrDefault("required", false))),
                String.valueOf(raw.getOrDefault("value", "")),
                options);
    }

    private void fillField(Locator field, FieldMetadata metadata, String answer) {
        if ("select".equals(metadata.fieldType())) {
            try {
                field.selectOption(answer);
                return;
            } catch (Exception ignored) {
            }
            field.selectOption(new String[] { answer });
            return;
        }
        field.fill(answer);
    }

    private String sanitizeLabel(String label) {
        return label.replaceAll("\\s+", " ").trim();
    }

    private String normalizeKey(String label) {
        String normalized = Normalizer.normalize(label == null ? "" : label, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("(^_|_$)", "");
        return normalized.length() > 160 ? normalized.substring(0, 160) : normalized;
    }

    private record FieldMetadata(
            String key,
            String label,
            String fieldType,
            boolean required,
            String value,
            List<String> options) {
    }

    public record QuestionPrompt(
            String key,
            String label,
            String type,
            List<String> options,
            boolean required) {
    }

    public record QuestionFillResult(List<QuestionPrompt> missingQuestions) {
        public boolean hasMissingQuestions() {
            return missingQuestions != null && !missingQuestions.isEmpty();
        }
    }
}
