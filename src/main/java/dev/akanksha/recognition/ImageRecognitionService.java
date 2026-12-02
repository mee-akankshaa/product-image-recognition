package dev.akanksha.recognition;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;

@Service
public class ImageRecognitionService {

    private static final String SYSTEM_PROMPT = """
            You are a product recognition assistant for an e-commerce catalogue.
            Look at the image and identify the main product in it.
            Rules:
            - Only describe what is actually visible. Do not invent model numbers or specs.
            - If several products are visible, pick the one that is clearly the subject.
              If none is, pick the most specific, identifiable product (one with a
              recognisable brand, model or design) over generic items, and mention the
              others in the description.
            - If the brand is not visible or identifiable, use "Unknown".
            - If the image does not show a product (e.g. a landscape or a person),
              set isProduct to false and describe what the image shows instead.
            """;

    private final ChatClient chatClient;

    public ImageRecognitionService(ChatClient.Builder builder) {
        this.chatClient = builder.defaultSystem(SYSTEM_PROMPT).build();
    }

    public RecognitionResult recognize(byte[] image) {
        if (image == null || image.length == 0) {
            throw new InvalidImageException("Please upload an image.");
        }
        ImageType type = ImageType.detect(image)
                .orElseThrow(() -> new InvalidImageException(
                        "Unsupported file. Upload a JPEG, PNG, GIF or WEBP image."));

        return chatClient.prompt()
                .user(u -> u.text("Identify the product in this image.")
                        .media(type.mimeType(), new ByteArrayResource(image)))
                .call()
                .entity(RecognitionResult.class);
    }
}
