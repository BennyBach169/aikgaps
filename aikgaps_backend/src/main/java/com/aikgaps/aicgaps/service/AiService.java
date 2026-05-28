package com.aikgaps.aicgaps.service;

import com.aikgaps.aicgaps.dto.ClassificationResult;
import com.aikgaps.aicgaps.model.CardDataDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);
    private static final Pattern IS_VALID_PATTERN = Pattern.compile("`?isValid`?\\s*[=:]\\s*(true|false)", Pattern.CASE_INSENSITIVE);
    private static final Pattern REJECTION_REASON_PATTERN = Pattern.compile("`?rejectionReason`?\\s*[=:]\\s*(null|\"([^\"]*)\"|([^\\n*]+))", Pattern.CASE_INSENSITIVE);
    private static final Pattern CONCEPTS_LABEL_PATTERN = Pattern.compile("`?concepts`?\\s*:", Pattern.CASE_INSENSITIVE);
    // Matches: Concept N: "topic", Priority: "HIGH", Context: "contextNotes"
    // Also handles Context/ContextNotes variants and optional * bullet prefix
    private static final Pattern CONCEPT_ITEM_PATTERN = Pattern.compile(
            "Concept\\s+\\d+\\s*:\\s*\"([^\"]+)\"\\s*,\\s*Priority\\s*:\\s*\"([^\"]+)\"\\s*,\\s*(?:Context(?:Notes)?|context(?:Notes)?)\\s*:\\s*\"([^\"]+)\"",
            Pattern.CASE_INSENSITIVE
    );

    private final ChatModel chatModel;
    private final ObjectMapper objectMapper;

    @Value("classpath:prompts/classification-prompt.txt")
    private Resource classificationPromptResource;

    @Value("classpath:prompts/enrichment-prompt.txt")
    private Resource enrichmentPromptResource;

    @Value("${aikgaps.ai.primary-model:${spring.ai.google.genai.chat.options.model:gemini-2.5-flash}}")
    private String primaryModel;

    @Value("${aikgaps.ai.fallback-model:}")
    private String fallbackModel;

    public AiService(ChatModel chatModel, ObjectMapper objectMapper) {
        this.chatModel = chatModel;
        this.objectMapper = objectMapper;
    }

    public ClassificationResult classify(String markdownContent) {
        String promptTemplate = readResource(classificationPromptResource);
        String prompt = promptTemplate.replace("{uploadContent}", markdownContent);

        // Try primary model first
        String rawResponse = null;
        try {
            rawResponse = callAiModel(prompt, primaryModel);
            log.info("AI classification raw response (primary '{}'): {}", primaryModel, rawResponse);
            ClassificationResult result = parseClassificationResponse(rawResponse);
            logClassificationResult(result);
            return result;
        } catch (Exception primaryEx) {
            log.warn("AI classification failed on primary model '{}': {}", primaryModel, primaryEx.getMessage());
        }

        // Try fallback model if configured and different
        if (hasText(fallbackModel) && !fallbackModel.equals(primaryModel)) {
            try {
                rawResponse = callAiModel(prompt, fallbackModel);
                log.info("AI classification raw response (fallback '{}'): {}", fallbackModel, rawResponse);
                ClassificationResult result = parseClassificationResponse(rawResponse);
                logClassificationResult(result);
                return result;
            } catch (Exception fallbackEx) {
                log.warn("AI classification failed on fallback model '{}': {}", fallbackModel, fallbackEx.getMessage());
            }
        }

        throw new RuntimeException("Failed to parse Stage 1 Classification JSON output from all models. Last raw response: " + rawResponse);
    }

    private void logClassificationResult(ClassificationResult result) {
        log.info(
                "AI classification parsed result: isValid={}, rejectionReason={}, conceptCount={}",
                result.isValid(),
                result.getRejectionReason(),
                result.getConcepts() != null ? result.getConcepts().size() : 0
        );
    }

    public CardDataDto enrich(String topic, String contextNotes) {
        String promptTemplate = readResource(enrichmentPromptResource);
        String prompt = promptTemplate
                .replace("{topic}", topic)
                .replace("{contextNotes}", contextNotes);

        String rawResponse = callAiModelWithFallback(prompt, "enrichment for topic '" + topic + "'");
        log.info("AI enrichment raw response for topic '{}': {}", topic, rawResponse);
        String cleanJson = sanitizeJsonString(rawResponse);

        try {
            CardDataDto result = objectMapper.readValue(cleanJson, CardDataDto.class);
            log.info("AI enrichment parsed successfully for topic '{}'", topic);
            return result;
        } catch (IOException e) {
            throw new RuntimeException("Failed to parse Stage 2 Enrichment JSON output. Raw response: " + rawResponse, e);
        }
    }

    private String readResource(Resource resource) {
        try {
            return resource.getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to read prompt resource file: " + resource.getFilename(), e);
        }
    }

    private String callAiModelWithFallback(String prompt, String operation) {
        try {
            return callAiModel(prompt, primaryModel);
        } catch (RuntimeException primaryFailure) {
            if (!hasText(fallbackModel) || fallbackModel.equals(primaryModel)) {
                throw primaryFailure;
            }

            log.warn(
                    "AI {} failed on primary model '{}': {}. Falling back to '{}'.",
                    operation,
                    primaryModel,
                    primaryFailure.getMessage(),
                    fallbackModel
            );

            try {
                return callAiModel(prompt, fallbackModel);
            } catch (RuntimeException fallbackFailure) {
                primaryFailure.addSuppressed(fallbackFailure);
                throw new RuntimeException(
                        "AI " + operation + " failed on primary model '" + primaryModel
                                + "' and fallback model '" + fallbackModel + "'",
                        primaryFailure
                );
            }
        }
    }

    private String callAiModel(String prompt, String model) {
        ChatOptions options = buildJsonChatOptions(model);
        ChatResponse response = chatModel.call(new Prompt(prompt, options));
        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            throw new RuntimeException("AI model returned an empty response");
        }

        return response.getResult().getOutput().getText();
    }

    private ChatOptions buildJsonChatOptions(String model) {
        GoogleGenAiChatOptions.Builder builder = GoogleGenAiChatOptions.builder()
                .responseMimeType("application/json");

        if (hasText(model)) {
            builder.model(model);
        }

        return builder.build();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private ClassificationResult parseClassificationResponse(String rawResponse) throws IOException {
        String cleanJson = sanitizeJsonString(rawResponse);

        try {
            ClassificationResult result = objectMapper.readValue(cleanJson, ClassificationResult.class);
            if (looksLikeClassificationJson(cleanJson)) {
                return result;
            }
            log.warn("AI classification response contained JSON, but not the expected classification object. Attempting repair.");
        } catch (IOException parseFailure) {
            String repairedJson = repairClassificationJson(rawResponse);
            if (repairedJson != null) {
                log.warn("AI classification response was not strict JSON. Repaired pseudo-JSON response before parsing.");
                return objectMapper.readValue(repairedJson, ClassificationResult.class);
            }
            throw parseFailure;
        }

        String repairedJson = repairClassificationJson(rawResponse);
        if (repairedJson != null) {
            log.warn("AI classification response was missing a root JSON object. Repaired pseudo-JSON response before parsing.");
            return objectMapper.readValue(repairedJson, ClassificationResult.class);
        }

        return objectMapper.readValue(cleanJson, ClassificationResult.class);
    }

    private boolean looksLikeClassificationJson(String json) {
        return json.contains("\"isValid\"") && json.contains("\"concepts\"");
    }

    private String repairClassificationJson(String rawResponse) throws IOException {
        if (!hasText(rawResponse)) {
            return null;
        }

        Matcher isValidMatcher = IS_VALID_PATTERN.matcher(rawResponse);
        if (!isValidMatcher.find()) {
            return null;
        }

        boolean isValid = Boolean.parseBoolean(isValidMatcher.group(1));
        String rejectionReason = extractRejectionReason(rawResponse);

        // Try extracting a JSON array after "concepts:" label
        String conceptsArray = extractConceptsArrayFromLabel(rawResponse);

        // If no JSON array found, try extracting "Concept N:" lines (Gemma format)
        if (conceptsArray == null) {
            conceptsArray = extractConceptsFromNumberedLines(rawResponse);
        }

        if (isValid && conceptsArray == null) {
            return null;
        }

        return "{\"isValid\":" + isValid
                + ",\"rejectionReason\":" + toJsonNullableString(rejectionReason)
                + ",\"concepts\":" + (conceptsArray != null ? conceptsArray : "[]")
                + "}";
    }

    private String extractConceptsArrayFromLabel(String rawResponse) {
        Matcher matcher = CONCEPTS_LABEL_PATTERN.matcher(rawResponse);
        if (!matcher.find()) {
            return null;
        }

        int arrayStart = rawResponse.indexOf('[', matcher.end());
        if (arrayStart < 0) {
            return null;
        }

        return extractJsonBlock(rawResponse, arrayStart);
    }

    /**
     * Extracts concepts from Gemma-style numbered lines like:
     * Concept 1: "SOLID Principles", Priority: "HIGH", Context: "description here"
     */
    private String extractConceptsFromNumberedLines(String rawResponse) throws IOException {
        Matcher matcher = CONCEPT_ITEM_PATTERN.matcher(rawResponse);
        List<String> conceptJsonParts = new ArrayList<>();

        while (matcher.find()) {
            String topic = matcher.group(1);
            String priority = matcher.group(2).toUpperCase();
            String contextNotes = matcher.group(3);
            conceptJsonParts.add("{\"topic\":" + objectMapper.writeValueAsString(topic)
                    + ",\"priority\":" + objectMapper.writeValueAsString(priority)
                    + ",\"contextNotes\":" + objectMapper.writeValueAsString(contextNotes) + "}");
        }

        if (conceptJsonParts.isEmpty()) {
            return null;
        }

        return "[" + String.join(",", conceptJsonParts) + "]";
    }

    private String extractRejectionReason(String rawResponse) {
        Matcher matcher = REJECTION_REASON_PATTERN.matcher(rawResponse);
        if (!matcher.find()) {
            return null;
        }

        String rawValue = matcher.group(1).trim();
        if ("null".equalsIgnoreCase(rawValue)) {
            return null;
        }

        String quotedValue = matcher.group(2);
        if (quotedValue != null) {
            return quotedValue;
        }

        String unquotedValue = matcher.group(3);
        return unquotedValue != null ? unquotedValue.trim() : null;
    }

    private String toJsonNullableString(String value) throws IOException {
        return hasText(value) ? objectMapper.writeValueAsString(value) : "null";
    }

    private String sanitizeJsonString(String rawJson) {
        if (rawJson == null) return "";
        String cleaned = rawJson.trim();

        // Remove starting ```json or ```
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        // Remove ending ```
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }

        cleaned = cleaned.trim();
        String extracted = extractFirstJsonBlock(cleaned);
        return extracted != null ? extracted.trim() : cleaned;
    }

    private String extractFirstJsonBlock(String text) {
        int start = findJsonStart(text);
        if (start < 0) {
            return null;
        }

        return extractJsonBlock(text, start);
    }

    private String extractJsonBlock(String text, int start) {
        if (start < 0 || start >= text.length()) {
            return null;
        }

        char opening = text.charAt(start);
        if (opening != '{' && opening != '[') {
            return null;
        }

        char closing = opening == '{' ? '}' : ']';
        int depth = 0;
        boolean inString = false;
        boolean escaping = false;

        for (int i = start; i < text.length(); i++) {
            char current = text.charAt(i);

            if (escaping) {
                escaping = false;
                continue;
            }

            if (current == '\\' && inString) {
                escaping = true;
                continue;
            }

            if (current == '"') {
                inString = !inString;
                continue;
            }

            if (inString) {
                continue;
            }

            if (current == opening) {
                depth++;
            } else if (current == closing) {
                depth--;
                if (depth == 0) {
                    return text.substring(start, i + 1);
                }
            }
        }

        return null;
    }

    private int findJsonStart(String text) {
        int objectStart = text.indexOf('{');
        int arrayStart = text.indexOf('[');

        if (objectStart < 0) {
            return arrayStart;
        }
        if (arrayStart < 0) {
            return objectStart;
        }
        return Math.min(objectStart, arrayStart);
    }
}
