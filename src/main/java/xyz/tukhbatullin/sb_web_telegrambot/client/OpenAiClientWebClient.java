package xyz.tukhbatullin.sb_web_telegrambot.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import xyz.tukhbatullin.sb_web_telegrambot.client.dto.GptRequest;
import xyz.tukhbatullin.sb_web_telegrambot.client.dto.GptResponse;
import xyz.tukhbatullin.sb_web_telegrambot.client.dto.GptResponseTranscription;

import java.io.File;
import java.util.List;

// https://habr.com/ru/companies/otus/articles/541404/
@Component
@Primary
@RequiredArgsConstructor
public class OpenAiClientWebClient extends OpenAiClient {
    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public String promptModel(String prompt) {
        try {
            GptRequest body = GptRequest.builder()
                    .model(chatModel)
                    .messages(List.of(
                            GptRequest.Message.builder()
                                    .role("system")
                                    .content(systemRole)
                                    .build(),
                            GptRequest.Message.builder()
                                    .role("user")
                                    .content(prompt)
                                    .build()
                    ))
                    .build();

            String responseBody = webClient.post()
                    .uri(chatApiUrl)

                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)

                    // Для простых объектов - JSON сериализация
                    .bodyValue(body)

                    // План запроса составлен
                    .retrieve()

                    //.onStatus() - отложенный план обработки ошибок составлен, который
                    // Не выполняется сразу при создании, а активируется только при подписке (block()/subscribe())
                    .onStatus(status -> !status.is2xxSuccessful(), // Ошибка обработается только при вызове подписки subscribe()/block() в отличие от CompletableFuture
                            response -> { // Надо Mono<Throwable> получить, который потом в конец будет прокинут
                                Mono<String> badBodyMono = response.bodyToMono(String.class); // Читаю тело ответа, нам нельзя блокировать методом block()

                                return badBodyMono.flatMap(errorBody -> Mono.error(new RuntimeException("GPT API response is not 2xx: " + response.statusCode() + ", body: " + errorBody)));
                            }
                    )

                    // План чтения тела
                    // 0..1 элементов
                    // .bodyToFlux(String.class) 0..N элементов
                    // .toEntity(String.class); -> Mono<ResponseEntity<String>> с метаинформацией headers, status code...
                    .bodyToMono(String.class)
                    // Mono ленив как и Stream, только при подписке на Моnо все планы выполняются

                    .defaultIfEmpty("{}")

                    // Распаковка Mono в String.class (либо ResponseEntity<String> в случае .toEntity(String.class))
                    .block(); // Подписывается (subsсribe()) и блокирует поток до получения результата. block() т.к не реактивное приложение
                    // null если ответ пустой, читать можно только 1 раз

            /*
            Успешный запрос:
            HTTP 200 OK - ResponseSpec - bodyToMono(String) - Mono<String> - block() - String
            Ошибочный запрос:
            HTTP 404 Not Found - ResponseSpec - onStatus() - Mono<RuntimeException> - block() - Бросает исключение
             */

            GptResponse gptResponse = objectMapper.readValue(responseBody, GptResponse.class);

            return gptResponse.getChoices().get(0).getMessage().getContent();

        } catch (JsonProcessingException e) {
            throw new IllegalStateException("GPT response deserialization failed", e);
        } catch (Exception e) {
            // Тут ловлю исключение от созданного мной Mono<Throwable> в случае !onStatus
            throw new RuntimeException("Failed to get response from GPT API", e);
        }
    }

    public String transcribe(File audio) {
        try {
            // Используется multipart form data, т.к. JSON не может содержать бинарные данные
            MultipartBodyBuilder bodyBuilder = new MultipartBodyBuilder();
            bodyBuilder.part("file", new FileSystemResource(audio))
                    .filename(audio.getName())
                    .contentType(MediaType.APPLICATION_OCTET_STREAM); // Контроль типа - необязательно
            bodyBuilder.part("model", voiceModel)
                    .contentType(MediaType.TEXT_PLAIN); // Необязательно
            bodyBuilder.part("language", language);
            MultiValueMap<String, HttpEntity<?>> build = bodyBuilder.build();

            String responseBody = webClient.post()
                    .uri(transcriptionApiUrl)

                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.MULTIPART_FORM_DATA)

                    // Для multipart/form-data запросов нужен body, вместо bodyValue
                    .body(BodyInserters.fromMultipartData(build))

                    .retrieve()

                    .onStatus(status -> !status.is2xxSuccessful(),
                            response -> {
                                Mono<String> mono = response.bodyToMono(String.class);

                                return mono.flatMap(errorBody -> Mono.error(new RuntimeException("Whisper API response is not 2xx: " + response.statusCode() + ", body: " + errorBody)));
                            })

                    .bodyToMono(String.class)
                    .block();

            GptResponseTranscription transcription = objectMapper.readValue(
                    responseBody, GptResponseTranscription.class);

            return transcription.text();

        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Whisper response deserialization failed", e);
        } catch (Exception e) {
            throw new RuntimeException("whisper-1 API call failed", e);
        }
    }
}
