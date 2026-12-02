package dev.akanksha.recognition;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/**
 * Structured result returned by the vision model. Spring AI turns these field
 * descriptions into the JSON schema that the model is asked to follow.
 */
public record RecognitionResult(
        @JsonPropertyDescription("true if the image shows a recognisable product, false otherwise")
        boolean isProduct,

        @JsonPropertyDescription("Specific product name, including brand and model if visible, e.g. 'Apple AirPods Pro (2nd generation)'. "
                + "Never 'Unknown': if there is no visible brand, give a descriptive generic name, e.g. 'Black cast-iron frying pan'")
        String productName,

        @JsonPropertyDescription("Brand name if a logo or text identifies it, otherwise 'Unknown'")
        String brand,

        @JsonPropertyDescription("Category path from broad to specific, separated by ' > ', e.g. 'Home & Kitchen > Cookware > Frying pans'")
        String category,

        @JsonPropertyDescription("Confidence in the identification of the exact product, from 0.0 to 1.0. "
                + "Use below 0.6 when the brand or model cannot be confirmed from the image")
        double confidence,

        @JsonPropertyDescription("One or two sentences describing what the image shows, including any other items visible")
        String description,

        @JsonPropertyDescription("Up to 6 visible attributes such as colour, material, shape or text on labels")
        List<String> features,

        @JsonPropertyDescription("Up to 8 short lowercase search keywords")
        List<String> tags) {
}
