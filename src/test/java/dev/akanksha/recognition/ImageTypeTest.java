package dev.akanksha.recognition;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ImageTypeTest {

    static byte[] bytes(int... values) {
        byte[] b = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            b[i] = (byte) values[i];
        }
        return b;
    }

    static final byte[] PNG = bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0);

    @Test
    void detectsSupportedFormats() {
        assertThat(ImageType.detect(bytes(0xFF, 0xD8, 0xFF, 0xE0))).contains(ImageType.JPEG);
        assertThat(ImageType.detect(PNG)).contains(ImageType.PNG);
        assertThat(ImageType.detect(bytes('G', 'I', 'F', '8', '9', 'a'))).contains(ImageType.GIF);
        assertThat(ImageType.detect(bytes('R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P')))
                .contains(ImageType.WEBP);
    }

    @Test
    void rejectsOtherFiles() {
        assertThat(ImageType.detect("%PDF-1.7".getBytes())).isEmpty();
        assertThat(ImageType.detect(bytes('R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'A', 'V', 'E'))).isEmpty();
        assertThat(ImageType.detect(new byte[0])).isEmpty();
    }
}
