package dev.akanksha.recognition;

import java.util.Optional;

import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;

/**
 * Supported image formats, detected from the file's leading bytes rather than
 * the client-supplied Content-Type, which can't be trusted.
 */
enum ImageType {

    JPEG(MimeTypeUtils.IMAGE_JPEG),
    PNG(MimeTypeUtils.IMAGE_PNG),
    GIF(MimeTypeUtils.IMAGE_GIF),
    WEBP(MimeType.valueOf("image/webp"));

    private final MimeType mimeType;

    ImageType(MimeType mimeType) {
        this.mimeType = mimeType;
    }

    MimeType mimeType() {
        return mimeType;
    }

    static Optional<ImageType> detect(byte[] b) {
        if (startsWith(b, 0xFF, 0xD8, 0xFF)) {
            return Optional.of(JPEG);
        }
        if (startsWith(b, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return Optional.of(PNG);
        }
        if (startsWith(b, 'G', 'I', 'F', '8')) {
            return Optional.of(GIF);
        }
        if (b.length >= 12 && startsWith(b, 'R', 'I', 'F', 'F')
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    private static boolean startsWith(byte[] data, int... prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if ((data[i] & 0xFF) != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
