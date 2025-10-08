package xyz.tukhbatullin.sb_web_telegrambot.client;

import org.springframework.beans.factory.annotation.Value;

import java.io.File;

public abstract class OpenAiClient {
    @Value("${openai.api.key}")
    protected String apiKey;

    @Value("${openai.api.chat.url}")
    protected String chatApiUrl;

    @Value("${openai.api.chat.model}")
    protected String chatModel;

    @Value("${openai.api.chat.system_role}")
    protected String systemRole;

    @Value("${openai.api.transcription.url}")
    protected String transcriptionApiUrl;

    @Value("${openai.api.transcription.model}")
    protected String voiceModel;

    @Value("${openai.api.transcription.language}")
    protected String language;

    public abstract String promptModel(String prompt);

    public abstract String transcribe(File audio);
}