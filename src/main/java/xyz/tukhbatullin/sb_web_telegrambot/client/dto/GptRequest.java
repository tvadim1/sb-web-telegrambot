package xyz.tukhbatullin.sb_web_telegrambot.client.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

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
@Data
@Builder
public class GptRequest {
    private String model;
    private List<Message> messages;

    @Data
    @Builder
    public static class Message {
        private String role;
        private String content;
    }
}