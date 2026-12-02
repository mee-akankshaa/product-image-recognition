# Product Lens: product image recognition with Spring AI

Upload a photo of a product and Product Lens tells you what it is: the product name, brand, category, the features it can see, search tags and a confidence score.

**Live demo: https://product-lens-dxzt.onrender.com** (free hosting, so the first visit after a quiet spell can take about a minute to wake up)

[![Deploy to Render](https://render.com/images/deploy-to-render-button.svg)](https://render.com/deploy?repo=https://github.com/mee-akankshaa/product-image-recognition)

The backend is Java 21 and Spring Boot. [Spring AI](https://spring.io/projects/spring-ai) sends the image to a vision model and maps the reply straight into a typed Java record. You pick the AI provider with one setting: **Google Gemini** (the default, with a free API key), **Ollama** (runs on your own machine, no key needed) or **OpenAI**.

![Product Lens identifying a pair of Superga sneakers](docs/screenshots/04-result-sneaker.png)

<sub>A real result from Google Gemini (`gemini-3.5-flash-lite`), returned in about 2 seconds. The model read the brand from the logo on the shoe.</sub>

---

## Contents

- [What it can do](#what-it-can-do)
- [Screenshots](#screenshots)
- [Tech stack and why](#tech-stack-and-why)
- [How it works](#how-it-works)
- [Project structure](#project-structure)
- [Run it locally](#run-it-locally)
- [Deploy to Render](#deploy-to-render-free)
- [Keeping the API key safe](#keeping-the-api-key-safe)
- [API](#api)
- [Challenges and how I solved them](#challenges-and-how-i-solved-them)
- [Real results and limitations](#real-results-and-limitations)
- [What could be added next](#what-could-be-added-next)
- [Tests](#tests)
- [Credits](#credits)

## What it can do

- **Identify a product from a photo:** returns its name, brand, category path (for example `Shoes > Sneakers`), a short description, up to 6 visible features and up to 8 search tags
- **Read brands from logos and labels**, and fall back to a descriptive name such as "White Mug" when no brand is visible
- **Flag photos with no product**, such as a landscape: the model is told to set `isProduct` to false and describe what it sees instead
- **Switch AI providers without changing code:** Gemini, Ollama or OpenAI, picked with `AI_PROVIDER`
- **Take any photo:** drag and drop or browse, with a preview. Large phone photos are resized in the browser before upload. A 4800×3600 PNG went out as a 432 KB JPEG.
- **Validate safely:** the server checks the file's real type from its first bytes, not from the name or `Content-Type`, and never shows the user provider errors or API keys
- **Work on any screen:** the layout adapts to desktop and mobile

## Screenshots

| Start | Image selected |
|---|---|
| ![Empty upload screen](docs/screenshots/01-home.png) | ![Photo selected, ready to analyse](docs/screenshots/02-selected.png) |

| Analysing | Result |
|---|---|
| ![Spinner while the model works](docs/screenshots/03-analysing.png) | ![Result card for the sneakers](docs/screenshots/04-result-sneaker.png) |

| Two products in one photo | Unsupported file |
|---|---|
| ![Mug and smart speaker result](docs/screenshots/05-result-echo.png) | ![Clear error for a PDF upload](docs/screenshots/07-error.png) |

| Same photo on the local Ollama model (`gemma3:4b`) |
|---|
| ![Ollama result for the sneakers](docs/screenshots/08-ollama-sneaker.png) |

<details>
<summary>Mobile view</summary>

<img src="docs/screenshots/06-mobile.png" alt="Product Lens on a phone-sized screen" width="320">

</details>

All screenshots are of the running app with real model output. The header shows which provider and model answered.

## Tech stack and why

| Technology | What it does here | Why I chose it |
|---|---|---|
| **Java 21** | Language and runtime | Current LTS release. Records make the AI response type a single line of code. |
| **Spring Boot 4.2** | Web server, config, dependency injection | The standard way to build Java web apps. Auto-configuration means almost no setup code. |
| **Spring AI 2.1** | Talks to the AI model | One `ChatClient` API for every provider, so switching between Gemini, Ollama and OpenAI is a config change, not a rewrite. It can attach images to a prompt (`.media(...)`) and turn the reply into a Java object (`.entity(...)`). |
| **Google Gemini** (`gemini-3.5-flash-lite`) | Default vision model | Fast, strong at reading images, and has a free API key from Google AI Studio |
| **Ollama** (`gemma3:4b`) | Local vision model | Free, needs no key and keeps images on your own machine. Gemma 3 4B is one of the smallest models that can actually see images. |
| **OpenAI** (`gpt-4o-mini`) | Optional third provider | Widely used. Shows that the provider layer really is swappable. |
| **Jackson `@JsonPropertyDescription`** | Describes each output field to the model | Spring AI builds a JSON schema from the record, and these descriptions go into it. This is how the model knows that a category should look like `Shoes > Sneakers`. |
| **HTML, CSS and plain JavaScript** | Frontend | No build step or framework for one screen. Spring Boot serves it, so the whole app deploys as one JAR. |
| **RFC 9457 `ProblemDetail`** | Error responses | Built into Spring. Gives every error a consistent JSON shape that the frontend can show directly. |
| **JUnit 5, Mockito, MockMvc** | Tests | Spring Boot's standard test stack. Mocking the model means tests run without a key or network. |
| **Maven** | Build | Spring's default build tool. The Maven wrapper (`mvnw`) means you don't need to install Maven yourself. |
| **Docker** | Packages the app, and runs Ollama | One image that runs the same way locally and on a host. A multi-stage build keeps the final image to a JRE only. |
| **Render** | Hosting | Free plan, builds straight from the `Dockerfile` and redeploys on every push. Secrets are kept out of the repo. |

## How it works

### Request flow

```mermaid
sequenceDiagram
    actor User
    participant UI as Browser (app.js)
    participant C as RecognitionController
    participant S as ImageRecognitionService
    participant AI as Spring AI ChatClient
    participant M as Vision model<br/>(Gemini / Ollama / OpenAI)

    User->>UI: Drop or pick a photo
    UI->>UI: Check type, resize if large, show preview
    User->>UI: Click "Analyse image"
    UI->>C: POST /api/recognize (multipart)
    C->>S: recognize(bytes)
    S->>S: Detect real image type from first bytes
    alt Not a JPEG/PNG/GIF/WEBP
        S-->>UI: 400 ProblemDetail
    end
    S->>AI: system prompt + text + image + JSON schema
    AI->>M: Provider-specific API call
    M-->>AI: JSON text
    AI-->>S: RecognitionResult (typed record)
    S-->>C: RecognitionResult
    C-->>UI: 200 JSON
    UI->>User: Result card
```

### The core of it

The whole AI call is one chain in [`ImageRecognitionService`](src/main/java/dev/akanksha/recognition/ImageRecognitionService.java):

```java
return chatClient.prompt()
        .user(u -> u.text("Identify the product in this image.")
                .media(type.mimeType(), new ByteArrayResource(image)))
        .call()
        .entity(RecognitionResult.class);
```

- `.media(...)` attaches the image to the user message.
- `.entity(RecognitionResult.class)` makes Spring AI build a JSON schema from the record (including each field's `@JsonPropertyDescription`), add it to the prompt, and parse the model's reply back into the record.
- A system prompt sets the rules: describe only what is visible, don't invent model numbers, and pick the clearest product when there are several.

### Switching providers

All three provider starters are on the classpath. Spring AI's `spring.ai.model.chat` property decides which one becomes the `ChatModel`:

```properties
spring.ai.model.chat=${AI_PROVIDER:google-genai}   # or ollama, openai
```

Nothing else in the code knows or cares which provider is active.

## Project structure

```
src/main/java/dev/akanksha/recognition/
├── ProductImageRecognitionApplication.java   Spring Boot entry point
├── RecognitionController.java                POST /api/recognize
├── ModelInfoController.java                  GET /api/info (active provider and model)
├── ImageRecognitionService.java              Validation + the Spring AI call
├── RecognitionResult.java                    Typed result, with field descriptions for the model
├── ImageType.java                            Detects JPEG/PNG/GIF/WEBP from file bytes
├── InvalidImageException.java
└── ApiExceptionHandler.java                  Turns errors into safe ProblemDetail responses
src/main/resources/
├── application.properties                    Provider switch, models, upload limits
└── static/                                   index.html, styles.css, app.js
src/test/java/...                             Unit, web and startup tests
docs/screenshots/                             README images
```

## Run it locally

You need **JDK 21** and one of the three providers.

### Option 1: Google Gemini (default)

Get a free API key from [Google AI Studio](https://aistudio.google.com/apikey). You only need a Google account.

```bash
export GEMINI_API_KEY=your-key
./mvnw spring-boot:run
```

### Option 2: Ollama (local, no API key)

Start Ollama, for example with Docker:

```bash
docker run -d --name ollama -p 11434:11434 -v ollama:/root/.ollama ollama/ollama
```

Run the app with the Ollama provider. On first start it downloads the model (about 3 GB).

```bash
AI_PROVIDER=ollama ./mvnw spring-boot:run
```

### Option 3: OpenAI

```bash
export OPENAI_API_KEY=sk-...
AI_PROVIDER=openai ./mvnw spring-boot:run
```

Open http://localhost:8080.

### Settings

| Variable | Default | Purpose |
|---|---|---|
| `AI_PROVIDER` | `google-genai` | `google-genai`, `ollama` or `openai` |
| `GEMINI_API_KEY` | none | Needed for Gemini |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` | Gemini model |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Where Ollama runs |
| `OLLAMA_MODEL` | `gemma3:4b` | Any Ollama vision model, for example `qwen2.5vl:3b` |
| `OPENAI_API_KEY` | none | Needed for OpenAI |
| `OPENAI_MODEL` | `gpt-4o-mini` | OpenAI model |

### With Docker

```bash
docker build -t product-lens .
docker run -p 8080:8080 -e GEMINI_API_KEY=your-key product-lens
```

The image runs as a non-root user and stays within 512 MB of memory (about 210 MB in use).

## Deploy to Render (free)

The live demo runs on Render's free plan. The repo includes a [`render.yaml`](render.yaml) blueprint and a [`Dockerfile`](Dockerfile). The quickest way is the **Deploy to Render** button at the top of this page.

1. Create a free Gemini API key at [Google AI Studio](https://aistudio.google.com/apikey).
2. Sign in to [Render](https://render.com) with GitHub.
3. Choose **New → Blueprint**, select this repository and click **Apply**.
4. When Render asks for `GEMINI_API_KEY`, paste the key. It is stored in Render and never committed.

Render builds the Docker image and deploys it. It redeploys automatically on every push to `main`.

Notes:

- The app needs the key to start. Without one, startup fails with an error about creating `googleGenAiClient`.
- On the free plan the service sleeps after 15 minutes without traffic, so the first request after that takes about a minute.
- Ollama isn't used on Render, because the model needs more memory and CPU than the free plan has.

## Keeping the API key safe

The repo is public, so no API key is ever written into it:

- **Keys come only from environment variables:** `application.properties` contains only `${GEMINI_API_KEY:}` and `${OPENAI_API_KEY:}`. On Render the key is entered in the dashboard (`sync: false` in [`render.yaml`](render.yaml)), so it is never committed.
- **Nothing key-related reaches the browser:** `GET /api/info` returns only the provider and model name. Provider errors (which can quote the key, for example `Incorrect API key provided: sk-…`) are logged on the server, and the client gets a generic 502 message. A test checks this.
- **Checked before publishing:** the full git history and the files on GitHub were scanned for the key itself and for common key patterns (`AIza…`, `sk-…`, tokens). Nothing was found.
- **If a key is ever exposed** (pasted into a chat, a screenshot or a commit), delete it in Google AI Studio, create a new one, and update it in Render under *Environment*.

## API

### `POST /api/recognize`

Send a `multipart/form-data` request with one field, `image`.

```bash
curl -F image=@superga.jpg http://localhost:8080/api/recognize
```

This is the real response from Gemini for the sneaker photo above:

```json
{
  "isProduct": true,
  "productName": "Superga 2750 Cotu Classic Navy Sneakers",
  "brand": "Superga",
  "category": "Clothing & Accessories > Shoes > Athletic Shoes > Sneakers & Athletic Shoes",
  "confidence": 0.95,
  "description": "A pair of dark navy blue canvas low-top sneakers with white rubber soles and silver eyelets, placed on a grey carpet.",
  "features": ["Navy blue canvas upper", "White rubber sole", "Silver metal eyelets", "Lace-up closure", "Superga brand logo on the side tag and insole"],
  "tags": ["superga", "sneakers", "canvas shoes", "navy blue", "low top", "footwear", "casual shoes"]
}
```

| Status | When |
|---|---|
| 200 | Image analysed |
| 400 | No file sent, or the file isn't a JPEG, PNG, GIF or WEBP |
| 413 | File over 5 MB |
| 502 | The AI provider call failed. The cause is logged on the server, and the client gets a generic message. |

### `GET /api/info`

```json
{ "provider": "Google Gemini", "model": "gemini-3.5-flash-lite" }
```

## Challenges and how I solved them

| # | Challenge | What happened | How I solved it |
|---|---|---|---|
| 1 | **No paid API key** | The first version used OpenAI only, and there was no key to test it with. | Added Gemini (free key) and Ollama (no key) as providers behind Spring AI's `spring.ai.model.chat` switch. The code stayed the same. |
| 2 | **Three AI starters broke startup** | With every starter on the classpath, Spring AI also auto-created embedding and "decision" models. Ollama's tried to contact the server on startup, so the app crashed even when Gemini was selected. | Set the unused model types to `none` (`spring.ai.model.embedding=none`, `spring.ai.model.decision=none`, …). Added a startup test for each provider so this can't come back unnoticed. |
| 3 | **Very new framework versions** | Spring Boot 4.2 and Spring AI 2.1 were newer than most examples and docs. Spring Initializr also wrote `4.2.0.RELEASE` into the POM, a version Maven Central doesn't have. | Fixed the version to `4.2.0`. Checked the real API (`ChatClient`, `.media()`, `.entity()`) and property names against the library JARs instead of trusting older tutorials. |
| 4 | **Vague model output** | Early results had flat categories such as `mug`, and the product name "Unknown" whenever no brand was visible. | Added a `@JsonPropertyDescription` to every record field, with format examples, so the rules travel inside the JSON schema. Categories became `Home & Kitchen > Drinkware > Mugs` and names became "White Mug". I kept the examples different from my test photos so the results weren't biased. |
| 5 | **Two products in one photo** | For a mug next to a smart speaker, the model didn't know which item to describe. | The system prompt now says to pick the clear subject, or else the most identifiable item, and to mention the others in the description. |
| 6 | **Slow on CPU** | The local model takes about 36 s per image on a CPU, and about 80 s for the first image while it loads. | The UI shows a "this can take a minute" hint when the provider is local. Large photos are resized in the browser to at most 1600 px, so uploads stay small. |
| 7 | **Phone photos over the upload limit** | Modern phone photos are often over 5 MB. | The browser resizes them to JPEG before upload, so a 4800×3600 PNG became 432 KB. |
| 8 | **Untrusted uploads** | The client's `Content-Type` header can claim anything. | [`ImageType`](src/main/java/dev/akanksha/recognition/ImageType.java) checks the file's leading bytes. Anything else is rejected before it reaches the model. |
| 9 | **Leaking provider errors** | A bad key produced `401: Incorrect API key provided: …` from the provider. | `ApiExceptionHandler` logs the real error on the server and returns a generic 502 message. A test checks that the client only ever gets that generic message. |
| 10 | **Default model retired** | The first default, `gemini-2.5-flash`, returned "no longer available to new users" with a fresh key, and the larger 3.x Flash models returned "high demand" errors. | Listed the models the key can use, tested each one, and switched the default to `gemini-3.5-flash-lite`. `GEMINI_MODEL` changes it without a rebuild. |
| 11 | **UI showed every state at once** | The CSS `display: flex` on the state panels overrode the HTML `hidden` attribute, so the spinner, error and result all showed together. | Added a global `[hidden] { display: none !important; }` rule. I found this from a screenshot during browser testing. |

## Real results and limitations

I tested the same photos with Google Gemini and with a small local model on a CPU-only machine:

| Photo | Gemini `gemini-3.5-flash-lite` | Ollama `gemma3:4b` (CPU) |
|---|---|---|
| Superga canvas sneakers | "Superga 2750 Cotu Classic Navy Sneakers", brand Superga, one pair, silver eyelets. **Correct**, though the exact model name "2750" is a guess from the shoe's shape. | "Superga Sneakers", brand Superga. Brand **correct**, but it said "two pairs" and "silver laces". |
| Mug next to an Amazon Echo Dot | "Amazon Echo Dot", `Electronics > Audio > Smart Speakers`, mug mentioned in the description. **Correct.** | "White Mug". In one run it guessed "Nike" for the mug's logo and "Echo Dot (4th Gen)" for the speaker, and neither can be confirmed from the photo. |
| Time per image | **About 2–3 s** | About 36 s (80 s for the first image while the model loads) |
| A PDF file | Rejected with a clear message | Same |

OpenAI is covered by a startup test, and it reached the live API with a placeholder key. It hasn't been run with a real key.

What this shows:

- **Model size matters.** Gemini picked the right subject and read the details correctly. The 4B local model gets the product type right but sometimes invents brands, generations or counts.
- **Confidence is not calibrated.** Both models report 90–95% even when parts of the answer are guesses. Treat it as a rough signal, not a probability.
- **Results vary between runs** even at temperature 0.2.
- **Local models trade speed and accuracy for privacy and zero cost.** They are fine for offline demos, and a cloud model is the better choice for real use.

## What could be added next

- **Product search links:** use the tags to search a store's catalogue or Google Shopping
- **Several products per photo:** return a list instead of one product, with a bounding box drawn around each
- **History:** save past results in a database (PostgreSQL with Spring Data) and show them in a gallery
- **Catalogue matching (RAG):** store a shop's own products as embeddings with Spring AI's `VectorStore`, then match a photo to an exact SKU and price
- **Streaming:** stream the description as the model writes it, so the UI isn't stuck on a spinner
- **Camera capture** on mobile, using `capture="environment"`
- **CI:** a GitHub Actions workflow to run the tests on every pull request
- **Rate limiting** with Bucket4j, so a public demo can't use up the API quota

## Tests

```bash
./mvnw test
```

11 tests, and no API key or network needed:

- **`ImageTypeTest`:** detects JPEG, PNG, GIF and WEBP from their bytes, and rejects PDFs, WAV files and empty files
- **`ImageRecognitionServiceTest`:** empty or non-image uploads are rejected before the model is called
- **`RecognitionControllerTest`:** success response, 400 for bad and missing files, and a 502 that doesn't leak the provider error
- **`ProductImageRecognitionApplicationTests`:** the app starts with each provider, and the switch picks the right `ChatModel`

## Credits

Photos used for testing and the screenshots, from Wikimedia Commons:

- [Blue Superga shoes](https://commons.wikimedia.org/wiki/File:Blue_Superga_shoes.jpg) by ConverseChucks, [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/)
- [Amazon Echo Dot with normal coffee mug as size comparison](https://commons.wikimedia.org/wiki/File:Amazon_Echo_Dot_(virtual_digital_assistant)_with_normal_coffee_mug_as_size_comparison.jpg) by Pittigrilli, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)

## Author

**Akanksha Dubey** · [@mee-akankshaa](https://github.com/mee-akankshaa)
