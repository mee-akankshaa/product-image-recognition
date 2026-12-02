package dev.akanksha.recognition;

import java.util.Map;

import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tells the UI which AI provider and model are answering. */
@RestController
public class ModelInfoController {

    private static final Map<String, String> MODEL_PROPERTY = Map.of(
            "google-genai", "spring.ai.google.genai.chat.options.model",
            "ollama", "spring.ai.ollama.chat.options.model",
            "openai", "spring.ai.openai.chat.options.model");

    private static final Map<String, String> PROVIDER_LABEL = Map.of(
            "google-genai", "Google Gemini",
            "ollama", "Ollama (local)",
            "openai", "OpenAI");

    private final ModelInfo info;

    public ModelInfoController(Environment env) {
        String provider = env.getProperty("spring.ai.model.chat", "google-genai");
        String modelProperty = MODEL_PROPERTY.get(provider);
        String model = modelProperty == null ? "unknown" : env.getProperty(modelProperty, "default");
        this.info = new ModelInfo(PROVIDER_LABEL.getOrDefault(provider, provider), model);
    }

    @GetMapping("/api/info")
    public ModelInfo info() {
        return info;
    }

    public record ModelInfo(String provider, String model) {
    }
}
