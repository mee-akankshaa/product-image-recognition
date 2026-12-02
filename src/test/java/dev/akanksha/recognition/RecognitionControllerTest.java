package dev.akanksha.recognition;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RecognitionController.class)
class RecognitionControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ImageRecognitionService service;

    private static MockMultipartFile image() {
        return new MockMultipartFile("image", "shoe.png", "image/png", ImageTypeTest.PNG);
    }

    @Test
    void returnsRecognitionResult() throws Exception {
        when(service.recognize(any())).thenReturn(new RecognitionResult(true, "Running shoe", "Unknown",
                "Footwear > Sneakers", 0.82, "A white running shoe.", List.of("white mesh upper"), List.of("shoe")));

        mvc.perform(multipart("/api/recognize").file(image()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.productName").value("Running shoe"))
                .andExpect(jsonPath("$.confidence").value(0.82))
                .andExpect(jsonPath("$.tags[0]").value("shoe"));
    }

    @Test
    void invalidImageIsBadRequest() throws Exception {
        when(service.recognize(any())).thenThrow(new InvalidImageException("Unsupported file."));

        mvc.perform(multipart("/api/recognize").file(image()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Unsupported file."));
    }

    @Test
    void missingFileIsBadRequest() throws Exception {
        mvc.perform(multipart("/api/recognize"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Please upload an image."));
    }

    @Test
    void modelFailureIsHiddenFromClient() throws Exception {
        when(service.recognize(any())).thenThrow(new IllegalStateException("401 invalid api key sk-xxx"));

        mvc.perform(multipart("/api/recognize").file(image()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("Could not analyse the image right now. Please try again."));
    }
}
