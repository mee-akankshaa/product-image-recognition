package dev.akanksha.recognition;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** The app starts with each provider, and the switch picks the right model. */
class ProductImageRecognitionApplicationTests {

    @Nested
    @SpringBootTest(properties = "spring.ai.google.genai.api-key=test-key")
    class GeminiByDefault {

        @Autowired
        ChatModel chatModel;

        @Autowired
        ModelInfoController info;

        @Test
        void usesGemini() {
            assertThat(chatModel).isInstanceOf(GoogleGenAiChatModel.class);
            assertThat(info.info().provider()).isEqualTo("Google Gemini");
            assertThat(info.info().model()).isEqualTo("gemini-3.5-flash-lite");
        }
    }

    @Nested
    @SpringBootTest(properties = {"spring.ai.model.chat=ollama", "spring.ai.ollama.init.pull-model-strategy=never"})
    class Ollama {

        @Autowired
        ChatModel chatModel;

        @Autowired
        ModelInfoController info;

        @Test
        void usesOllama() {
            assertThat(chatModel).isInstanceOf(OllamaChatModel.class);
            assertThat(info.info().model()).isEqualTo("gemma3:4b");
        }
    }

    @Nested
    @SpringBootTest(properties = {"spring.ai.model.chat=openai", "spring.ai.openai.api-key=test-key"})
    class OpenAi {

        @Autowired
        ChatModel chatModel;

        @Test
        void usesOpenAi() {
            assertThat(chatModel).isInstanceOf(OpenAiChatModel.class);
        }
    }
}
