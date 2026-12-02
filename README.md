# Product Lens: product image recognition with Spring AI

Upload a photo of a product and get back its name, brand, category, a confidence score, the visible features and search tags.
The backend is Java 21 and Spring Boot. It uses [Spring AI](https://spring.io/projects/spring-ai) to send the image to an OpenAI vision model and maps the reply straight into a Java record.

![Product Lens screenshot](docs/screenshot.png)
<sub>The UI showing a sample result.</sub>

## Features

- Upload by drag-and-drop or file picker, with an instant preview
- Structured output: Spring AI's `.entity(RecognitionResult.class)` turns the model's reply into a typed Java record
- Recognises when an image doesn't show a product, and says what it shows instead
- File type is checked from the file's leading bytes, not the client's `Content-Type` (JPEG, PNG, GIF and WEBP, up to 5 MB)
- Errors come back as RFC 9457 `ProblemDetail`. Provider errors and API keys are logged on the server only and never reach the client
- Responsive, dependency-free frontend served by the same Spring Boot app

## Tech stack

| Layer | Tech |
|---|---|
| Backend | Java 21, Spring Boot 4.2, Spring Web MVC |
| AI | Spring AI 2.1 `ChatClient` with OpenAI `gpt-4o-mini` (vision) |
| Frontend | HTML, CSS, vanilla JavaScript |
| Tests | JUnit 5, Mockito, MockMvc |

## How it works

```
Browser ──multipart/form-data──▶ POST /api/recognize
                                   │
                    RecognitionController
                                   │
                    ImageRecognitionService
                      1. validate image bytes (ImageType)
                      2. ChatClient.prompt()
                           .user(text + media(image))
                           .call()
                           .entity(RecognitionResult.class)
                                   │
                              OpenAI vision model
```

## Run locally

Prerequisites: JDK 21 and an [OpenAI API key](https://platform.openai.com/api-keys).

```bash
export OPENAI_API_KEY=sk-...
./mvnw spring-boot:run
```

Open http://localhost:8080.

To use a different vision model, set `OPENAI_MODEL`, for example `OPENAI_MODEL=gpt-4o`.

## API

`POST /api/recognize` takes a `multipart/form-data` request with one field, `image`.

```bash
curl -F image=@shoe.jpg http://localhost:8080/api/recognize
```

```json
{
  "isProduct": true,
  "productName": "Running shoe",
  "brand": "Unknown",
  "category": "Footwear > Sneakers",
  "confidence": 0.82,
  "description": "A white mesh running shoe with a thick foam sole.",
  "features": ["White mesh upper", "Thick foam midsole"],
  "tags": ["shoe", "running", "sneaker"]
}
```

| Status | When |
|---|---|
| 200 | Image analysed |
| 400 | No file, or the file isn't a supported image |
| 413 | File larger than 5 MB |
| 502 | The AI provider call failed |

## Tests

```bash
./mvnw test
```

The tests cover image type detection, input validation, and the API's responses for success and error cases. The model is mocked, so no API key is needed.

## Author

Akanksha Dubey ([@mee-akankshaa](https://github.com/mee-akankshaa))
