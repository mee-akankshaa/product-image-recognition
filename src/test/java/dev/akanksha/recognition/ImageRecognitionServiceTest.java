package dev.akanksha.recognition;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

class ImageRecognitionServiceTest {

    private ChatClient chatClient;
    private ImageRecognitionService service;

    @BeforeEach
    void setUp() {
        chatClient = mock(ChatClient.class);
        ChatClient.Builder builder = mock(ChatClient.Builder.class);
        when(builder.defaultSystem(anyString())).thenReturn(builder);
        when(builder.build()).thenReturn(chatClient);
        service = new ImageRecognitionService(builder);
    }

    @Test
    void rejectsEmptyUploadWithoutCallingModel() {
        assertThatThrownBy(() -> service.recognize(new byte[0]))
                .isInstanceOf(InvalidImageException.class);
        verifyNoInteractions(chatClient);
    }

    @Test
    void rejectsNonImageWithoutCallingModel() {
        assertThatThrownBy(() -> service.recognize("not an image".getBytes()))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("Unsupported file");
        verifyNoInteractions(chatClient);
    }
}
