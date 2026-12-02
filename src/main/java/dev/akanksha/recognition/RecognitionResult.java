package dev.akanksha.recognition;

import java.util.List;

/**
 * Structured result returned by the vision model.
 *
 * @param isProduct   whether the image shows a recognisable product
 * @param productName best guess of the product name / model
 * @param brand       brand if visible or identifiable, otherwise "Unknown"
 * @param category    product category, e.g. "Electronics > Headphones"
 * @param confidence  model's confidence from 0.0 to 1.0
 * @param description one or two sentence description of what is in the image
 * @param features    notable visible attributes (colour, material, size, text on label)
 * @param tags        short search keywords
 */
public record RecognitionResult(
        boolean isProduct,
        String productName,
        String brand,
        String category,
        double confidence,
        String description,
        List<String> features,
        List<String> tags) {
}
