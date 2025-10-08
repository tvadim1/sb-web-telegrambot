package xyz.tukhbatullin.sb_web_telegrambot.service;

import lombok.RequiredArgsConstructor;
import org.telegram.telegrambots.meta.api.objects.Update;
import xyz.tukhbatullin.sb_web_telegrambot.client.OpenAiClient;
import xyz.tukhbatullin.sb_web_telegrambot.repository.InterviewRepository;
import xyz.tukhbatullin.sb_web_telegrambot.repository.TopicRepository;
import xyz.tukhbatullin.sb_web_telegrambot.telegram.Bot;

@RequiredArgsConstructor
public abstract class Command {
    protected final OpenAiClient openAiClient;
    protected final TopicRepository topicRepository;
    protected final InterviewRepository interviewRepository;

    public abstract boolean isApplicable(Update update);

    public abstract String process(Update update, Bot bot);
}

