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
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import xyz.tukhbatullin.sb_web_telegrambot.client.dto.GptRequest;
import xyz.tukhbatullin.sb_web_telegrambot.client.dto.GptResponse;
import xyz.tukhbatullin.sb_web_telegrambot.client.dto.GptResponseTranscription;

import java.io.File;
import java.util.List;

@Component
//@Primary
@RequiredArgsConstructor
public class OpenAiClientRestTemplate extends OpenAiClient {
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

//    https://platform.openai.com/docs/api-reference/chat/create

//    curl https://api.openai.com/v1/chat/completions \
//            -H "Content-Type: application/json" \
//            -H "Authorization: Bearer $OPENAI_API_KEY" \
//            -d '{
//            "model":"gpt-5",
//            "messages":[
//                {
//                    "role":"developer",
//                    "content":"You are a helpful assistant."
//                },
//                {
//                    "role":"user",
//                    "content":"Hello!"
//                }
//                ]
//            }'
    public String promptModel(String prompt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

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

        HttpEntity<GptRequest> request = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(chatApiUrl, request, String.class);

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("gpt-5 API response is not 2xx: " + response.getStatusCode());
        }

        GptResponse responseBody;
        try {
            responseBody = objectMapper.readValue(response.getBody(), GptResponse.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("gpt-5 deserialisation fail", e);
        }

        return responseBody.getChoices().get(0).getMessage().getContent();
    }

/*
        {
            "id":"chatcmpl-B9MBs8CjcvOU2jLn4n570S5qMJKcT",
            "object":"chat.completion",
            "created":1741569952,
            "model":"gpt-4.1-2025-04-14",
            "choices": [
                {
                "index":0,
                "message":{
                        "role":"assistant",
                        "content":"Hello! How can I assist you today?",
                        "refusal":null,
                        "annotations": []
                    },
                "logprobs":null,
                "finish_reason":"stop"
                }
            ],
            "usage":{
                "prompt_tokens":19,
                "completion_tokens":10,
                "total_tokens":29,
                "prompt_tokens_details":{
                    "cached_tokens":0,
                    "audio_tokens":0
                },
                "completion_tokens_details":{
                    "reasoning_tokens":0,
                    "audio_tokens":0,
                    "accepted_prediction_tokens":0,
                    "rejected_prediction_tokens":0
                }
            },
            "service_tier":"default"
        }
*/


    //https://platform.openai.com/docs/api-reference/audio/createTranscription требует multipart/for-data
    //
    //curl -X POST "https://api.openai.com/v1/audio/transcriptions" \
    //  -H "Authorization: Bearer $OPENAI_API_KEY" \
    //  -H "Content-Type: multipart/form-data" \
    //  -F file="@/path/to/audio/file" \
    //  -F model="whisper-1" \
    //  -F language="ru" \           ... <- опционально
    //  -F response_format="json"    ... <- опционально
    public String transcribe(File audio) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + apiKey);
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        // Для HTTP multipart запросов важен порядок полей, поэтому нужно исп. LinkedMultiValueMap
        // Используется multipart/form data, т.к. JSON не может содержать бинарные данные
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new FileSystemResource(audio)); // Spring понимает только Resource и принимает в виде binary файла, который достали из File
        body.add("model", voiceModel);
        body.add("language", language);

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.postForEntity(transcriptionApiUrl, requestEntity, String.class);

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("wisper-1 API response is not 2xx: " + response.getStatusCode());
        }

        GptResponseTranscription gptResponseTranscription;
        try {
            gptResponseTranscription = objectMapper.readValue(response.getBody(), GptResponseTranscription.class);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("whisper-1 deserialisation fail", e);
        }

        return gptResponseTranscription.text();
    }
}

//{
//        "text":"Пример ответа",
//        "usage":{
//            "type":"tokens",
//            "input_tokens":14,
//            "input_token_details":{
//                "text_tokens":0,
//                "audio_tokens":14
//            },
//            "output_tokens":45,
//            "total_tokens":59
//        }
//}