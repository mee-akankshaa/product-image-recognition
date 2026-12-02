package dev.akanksha.recognition;

/** Thrown when the uploaded file is missing or isn't a supported image. */
public class InvalidImageException extends RuntimeException {

    public InvalidImageException(String message) {
        super(message);
    }
}
