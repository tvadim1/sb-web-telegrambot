package xyz.tukhbatullin.sb_web_telegrambot.service;


import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.objects.File;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.Voice;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import xyz.tukhbatullin.sb_web_telegrambot.client.OpenAiClient;
import xyz.tukhbatullin.sb_web_telegrambot.repository.QuestionAnswerPair;
import xyz.tukhbatullin.sb_web_telegrambot.repository.InterviewRepository;
import xyz.tukhbatullin.sb_web_telegrambot.repository.TopicRepository;
import xyz.tukhbatullin.sb_web_telegrambot.telegram.Bot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Deque;

@Component
public class VoiceCommand extends Command {
    private static final String MID_INTERVIEW_PROMPT = """
            Вот основной вопрос для интервью Junior Java Developer: %s
            Преподнеси его через практическую ситуацию с популярным приложением, чтобы вопрос не звучал абстрактно.
            Постарайся сделать формулировку живой и понятной, добавив реальный контекст из мира приложений.
            
            Пример: Допустим, мы в команде Google разрабатываем YouTube. Нам нужно создать класс для видео с тремя
            свойствами: название, количество лайков и просмотров. При проектировании этого класса важно применить
            принцип инкапсуляции из ООП. Расскажи, что это за принцип и как его реализовать в Java?
            
            Чередуй разные популярные приложения в примерах, не ограничивайся только YouTube.
            
            Стиль общения:
            Обращайся к кандидату на "ты". Создай атмосферу дружеской беседы - тепло и без излишнего формализма.
            Говори ясно и по существу, но сохраняй легкость и непринужденность. Важен баланс между лаконичностью
            и дружелюбием. Не перегружай кандидата объемными текстами - диалог должен оставаться динамичным
            и мотивировать к продолжению общения.
            """;

    private static final String FEEDBACK_PROMPT = """
            Разбери вопросы с собеседования на позицию Junior Java Developer и ответы, которые дал соискатель. Затем подготовь для него обратную связь, насколько его ответы соответствуют ожиданиям для этого уровня.
            
            Каждый вопрос и следующий за ним ответ оценивай по отдельности, так как они могут быть из разных областей и не связаны между собой.
            
            В своем разборе сначала выдели сильные стороны кандидата: какие темы он раскрыл глубоко и где продемонстрировал уверенные знания.
            
            После этого разбери ответы, которые были неточными или ошибочными. Четко укажи, в чем именно заключалась ошибка, и объясни, как можно было бы дополнить или исправить ответ. Постарайся дать развернутые комментарии, чтобы человек не просто увидел промах, но и понял, как исправить ситуацию в будущем.
            
            В завершение посоветуй, каким темам стоит уделить больше времени при подготовке, чтобы подтянуть выявленные слабые места.
            
            Стиль общения:
            Обращайся к кандидату на «ты». Представь, что это разговор двух приятелей — доброжелательный и неформальный, без излишней официальности.
            Говори четко и по сути, но сохраняй теплую и живую атмосферу. Важно найти золотую середину: текст не должен быть громоздким и скучным, чтобы у человека не пропало желание его читать. Пусть беседа будет динамичной и увлекательной.
            
            Форматирование:
            Дели текст на абзацы примерно через 4-5 предложений. Для блоков «Что получилось хорошо», «Что можно улучшить» и «На что обратить внимание» используй отдельные подзаголовки, визуально их выделяя.
            
            Результаты собеседования:
            
            """;

    @Value("${interview.max-questions}")
    private int maxQuestions;

    public VoiceCommand(/*@Qualifier(value = "openAiClientRestTemplate")*/ OpenAiClient openAiClient,
                        TopicRepository topicRepository,
                        InterviewRepository interviewRepository) {
        super(openAiClient, topicRepository, interviewRepository);
    }

    @Override
    public boolean isApplicable(Update update) {
        return update.getMessage().hasVoice();
    }

    @Override
    public String process(Update update, Bot bot) {
        String userAnswer = this.transcribeVoiceAnswer(update, bot);
        String userName = update.getMessage().getFrom().getUserName();

        interviewRepository.addAnswer(userName, userAnswer);

        if (interviewRepository.getQuestionSizeForSpecificUser(userName) == maxQuestions) {
            return this.provideFeedback(userName);
        } else {
            return this.askNextQuestion(userName);
        }
    }

    private String askNextQuestion(String userName) {
        String prompt = String.format(MID_INTERVIEW_PROMPT, topicRepository.getRandomTopic());

        String question = openAiClient.promptModel(prompt);

        interviewRepository.addQuestion(userName, question);

        return question;
    }

    private String provideFeedback(String userName) {
        StringBuilder feedbackPrompt = new StringBuilder();
        feedbackPrompt.append(FEEDBACK_PROMPT);

        Deque<QuestionAnswerPair> questionAnswerPairs = interviewRepository.finishInterview(userName);

        questionAnswerPairs.forEach(questionAnswerPair -> feedbackPrompt.append("Вопрос: ")
                .append(questionAnswerPair.getQuestion()).append("\n")
                .append("Ответ пользователя: ")
                .append(questionAnswerPair.getAnswer()).append("\n"));

        return openAiClient.promptModel(feedbackPrompt.toString());
    }

    private String transcribeVoiceAnswer(Update update, Bot bot) {
        Voice voice = update.getMessage().getVoice();
        String fileId = voice.getFileId();
        java.io.File audio; // java.io.File

        try {
            GetFile getFileRequest = new GetFile();
            getFileRequest.setFileId(fileId);
            File file = bot.execute(getFileRequest); // telegrambots.meta.api.objects.File

            audio = bot.downloadFile(file.getFilePath()); // Скачает файл .tmp
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Error processing TG voice message", e);
        }

        return openAiClient.transcribe(this.renameToOgg(audio));
    }

    // .tmp файл нужно переименовать в .ogg
    private java.io.File renameToOgg(java.io.File tmpFile) {
        String fileName = tmpFile.getName();
        String newFileName = fileName.substring(0, fileName.length() - 4) + ".ogg"; // Убираем 4 последних символа, аппендим .ogg

        Path sourcePath = tmpFile.toPath();
        Path targetPath = sourcePath.resolveSibling(newFileName);
        // Например
        // Path path = Paths.get("/folder/sound.mp3");
        // path.resolveSibling("music.wav") получится /folder/music.wav

        try {
            Files.move(sourcePath, targetPath); // Когда исходный и целевой пути находятся в одной папке - переименовывает, в разных - перемещает
        } catch (IOException e) {
            throw new IllegalStateException("Error renaming .tmp voice file to .ogg", e);
        }
        return targetPath.toFile();
    }
}
