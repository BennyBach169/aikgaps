package com.aikgaps.aicgaps.service;

import com.aikgaps.aicgaps.dto.ClassificationResult;
import com.aikgaps.aicgaps.model.CardDataDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiServiceTest {

    @Test
    void enrichFallsBackWhenPrimaryModelFails() {
        StubChatModel chatModel = new StubChatModel(prompt -> {
            String model = prompt.getOptions() != null ? prompt.getOptions().getModel() : null;
            if ("gemini-2.5-flash".equals(model)) {
                throw new RuntimeException("429 quota exceeded");
            }

            return response("{\"estimatedMinutes\":3,\"whatItIs\":\"Gemma fallback card\","
                    + "\"whyItMattersToThisProject\":\"Fallback keeps enrichment running.\","
                    + "\"minimumViableUnderstanding\":[\"Know the dependency direction.\"],"
                    + "\"architecturalConsequencesIfIgnored\":[\"Tighter coupling.\"],"
                    + "\"ignoreForNow\":[\"Framework-specific DIP variations.\"],"
                    + "\"nextConceptsIfYouContinue\":[\"Ports and adapters.\"]}");
        });
        AiService aiService = new AiService(chatModel, new ObjectMapper());
        ReflectionTestUtils.setField(aiService, "enrichmentPromptResource", resource("Topic: {topic}\nNotes: {contextNotes}"));
        ReflectionTestUtils.setField(aiService, "primaryModel", "gemini-2.5-flash");
        ReflectionTestUtils.setField(aiService, "fallbackModel", "gemma-4-31b-it");

        CardDataDto result = aiService.enrich("Dependency Inversion Principle", "SOLID design context");

        assertEquals("Gemma fallback card", result.getWhatItIs());
        assertEquals(List.of("gemini-2.5-flash", "gemma-4-31b-it"), chatModel.requestedModels);
    }

    @Test
    void classifyParsesJsonWrappedInExtraText() {
        StubChatModel chatModel = new StubChatModel(prompt -> response(
                "Here is the result you asked for:\n```json\n"
                        + "{\"isValid\":true,\"rejectionReason\":null,\"concepts\":[{\"topic\":\"SOLID Principles\",\"priority\":\"HIGH\",\"contextNotes\":\"Important for maintainable backend code.\"}]}"
                        + "\n```"
        ));
        AiService aiService = new AiService(chatModel, new ObjectMapper());
        ReflectionTestUtils.setField(aiService, "classificationPromptResource", resource("Upload: {uploadContent}"));
        ReflectionTestUtils.setField(aiService, "primaryModel", "gemma-4-31b-it");
        ReflectionTestUtils.setField(aiService, "fallbackModel", "");

        ClassificationResult result = aiService.classify("SOLID notes");

        assertTrue(result.isValid());
        assertEquals(1, result.getConcepts().size());
        assertEquals("SOLID Principles", result.getConcepts().get(0).getTopic());
        assertEquals(List.of("gemma-4-31b-it"), chatModel.requestedModels);
    }

    @Test
    void classifyRepairsGemmaPseudoJsonWithConceptsArray() {
        String gemmaResponse = "* Role: Classification Agent for aiKgaps. "
                + "* `isValid`: true * `rejectionReason`: null "
                + "* `concepts`: [ "
                + "{ \"topic\": \"REST API Architecture\", \"priority\": \"HIGH\", \"contextNotes\": \"The developer is studying statelessness and HTTP verbs.\" }, "
                + "{ \"topic\": \"Dependency Injection\", \"priority\": \"MEDIUM\", \"contextNotes\": \"The developer relates Dependency Inversion to Spring Boot autowiring.\" } "
                + "] * Valid JSON? Yes. * No extra text? Yes.";
        StubChatModel chatModel = new StubChatModel(prompt -> response(gemmaResponse));
        AiService aiService = new AiService(chatModel, new ObjectMapper());
        ReflectionTestUtils.setField(aiService, "classificationPromptResource", resource("Upload: {uploadContent}"));
        ReflectionTestUtils.setField(aiService, "primaryModel", "gemma-4-31b-it");
        ReflectionTestUtils.setField(aiService, "fallbackModel", "gemini-2.5-flash");

        ClassificationResult result = aiService.classify("REST API study plan");

        assertTrue(result.isValid());
        assertEquals(2, result.getConcepts().size());
        assertEquals("REST API Architecture", result.getConcepts().get(0).getTopic());
        assertEquals("Dependency Injection", result.getConcepts().get(1).getTopic());
    }

    @Test
    void classifyRepairsGemmaNumberedConceptFormat() {
        // This is the EXACT format Gemma returns in production - no JSON array at all,
        // just "Concept N:" lines with topic, priority, and context.
        String gemmaResponse = "*   Role: Classification Agent for Developer Cognitive Sync System (aiKgaps).\n"
                + "    *   `isValid`: true (it's clearly about software engineering).\n"
                + "    *   `rejectionReason`: null.\n"
                + "    *   `concepts`:\n"
                + "        *   *SOLID Principles*: Priority: HIGH.\n"
                + "        *   *Statelessness (REST)*: Priority: HIGH.\n"
                + "\n"
                + "    *   Concept 1: \"SOLID Principles\", Priority: \"HIGH\", Context: \"The document identifies these as crucial architectural principles.\"\n"
                + "    *   Concept 2: \"Statelessness\", Priority: \"HIGH\", Context: \"Discussed as a core requirement for REST APIs.\"\n"
                + "    *   Concept 3: \"Dependency Inversion\", Priority: \"HIGH\", Context: \"Highlighted as the reason for using DI via @Autowired.\"\n"
                + "    *   Concept 4: \"Polymorphism\", Priority: \"MEDIUM\", Context: \"Explained through interfaces for dynamic swapping.\"\n"
                + "    *   Concept 5: \"HTTP Idempotency\", Priority: \"MEDIUM\", Context: \"GET and PUT ensuring repeated requests are safe.\"\n"
                + "    *   Concept 6: \"Encapsulation\", Priority: \"MEDIUM\", Context: \"Data hiding to prevent external state changes.\"\n"
                + "\n"
                + "    *   Valid JSON? Yes.\n"
                + "    *   No extra text? Yes.\n";
        StubChatModel chatModel = new StubChatModel(prompt -> response(gemmaResponse));
        AiService aiService = new AiService(chatModel, new ObjectMapper());
        ReflectionTestUtils.setField(aiService, "classificationPromptResource", resource("Upload: {uploadContent}"));
        ReflectionTestUtils.setField(aiService, "primaryModel", "gemma-4-31b-it");
        ReflectionTestUtils.setField(aiService, "fallbackModel", "");

        ClassificationResult result = aiService.classify("OOP and REST study plan");

        assertTrue(result.isValid());
        assertEquals(6, result.getConcepts().size());
        assertEquals("SOLID Principles", result.getConcepts().get(0).getTopic());
        assertEquals("HIGH", result.getConcepts().get(0).getPriority());
        assertEquals("Statelessness", result.getConcepts().get(1).getTopic());
        assertEquals("Dependency Inversion", result.getConcepts().get(2).getTopic());
        assertEquals("Polymorphism", result.getConcepts().get(3).getTopic());
        assertEquals("MEDIUM", result.getConcepts().get(3).getPriority());
        assertEquals("HTTP Idempotency", result.getConcepts().get(4).getTopic());
        assertEquals("Encapsulation", result.getConcepts().get(5).getTopic());
    }

    @Test
    void classifyFallsBackToSecondModelWhenPrimaryReturnsProse() {
        // Primary returns unparseable prose, fallback returns clean JSON
        StubChatModel chatModel = new StubChatModel(prompt -> {
            String model = prompt.getOptions() != null ? prompt.getOptions().getModel() : null;
            if ("gemma-4-31b-it".equals(model)) {
                return response("This is completely unparseable text with no JSON and no concept lines at all.");
            }
            return response("{\"isValid\":true,\"rejectionReason\":null,\"concepts\":[{\"topic\":\"SOLID\",\"priority\":\"HIGH\",\"contextNotes\":\"Important.\"}]}");
        });
        AiService aiService = new AiService(chatModel, new ObjectMapper());
        ReflectionTestUtils.setField(aiService, "classificationPromptResource", resource("Upload: {uploadContent}"));
        ReflectionTestUtils.setField(aiService, "primaryModel", "gemma-4-31b-it");
        ReflectionTestUtils.setField(aiService, "fallbackModel", "gemini-2.5-flash");

        ClassificationResult result = aiService.classify("some notes");

        assertTrue(result.isValid());
        assertEquals(1, result.getConcepts().size());
        assertEquals("SOLID", result.getConcepts().get(0).getTopic());
        // Should have tried primary first, then fallback
        assertEquals(List.of("gemma-4-31b-it", "gemini-2.5-flash"), chatModel.requestedModels);
    }

    private static ByteArrayResource resource(String text) {
        return new ByteArrayResource(text.getBytes(StandardCharsets.UTF_8));
    }

    private static class StubChatModel implements ChatModel {
        private final List<String> requestedModels = new ArrayList<>();
        private final Function<Prompt, ChatResponse> responder;

        private StubChatModel(Function<Prompt, ChatResponse> responder) {
            this.responder = responder;
        }

        @Override
        public ChatResponse call(Prompt prompt) {
            String model = prompt.getOptions() != null ? prompt.getOptions().getModel() : null;
            requestedModels.add(model);
            return responder.apply(prompt);
        }
    }

    private static ChatResponse response(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }
}