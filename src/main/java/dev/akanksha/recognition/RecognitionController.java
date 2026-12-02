package dev.akanksha.recognition;

import java.io.IOException;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api")
public class RecognitionController {

    private final ImageRecognitionService service;

    public RecognitionController(ImageRecognitionService service) {
        this.service = service;
    }

    @PostMapping(path = "/recognize", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public RecognitionResult recognize(@RequestParam("image") MultipartFile image) throws IOException {
        return service.recognize(image.getBytes());
    }
}
