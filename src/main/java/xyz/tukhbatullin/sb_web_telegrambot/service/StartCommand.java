package xyz.tukhbatullin.sb_web_telegrambot.service;


import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import xyz.tukhbatullin.sb_web_telegrambot.client.OpenAiClient;
import xyz.tukhbatullin.sb_web_telegrambot.repository.InterviewRepository;
import xyz.tukhbatullin.sb_web_telegrambot.repository.TopicRepository;
import xyz.tukhbatullin.sb_web_telegrambot.telegram.Bot;

@Component
public class StartCommand extends Command {

    private static final String START_INTERVIEW_PROMPT = """
            Сначала тепло поздоровайся с кандидатом и объясни, как будет проходить собеседование:
            1. Мы пройдем через 10 вопросов по Java для уровня Junior Developer
            2. Все вопросы будут касаться исключительно Java Core
            3. На вопросы можно отвечать голосовыми сообщениями, раскрывая тему настолько глубоко, как посчитаешь нужным
            4. После всех ответов ты получишь развернутую обратную связь с выделением твоих сильных сторон и областей,
            которым стоит уделить дополнительное внимание в подготовке
            
            При составлении вопросов руководствуйся указанными правилами. Учти, что кандидат может еще не быть знаком
            с веб-разработкой и сложными концепциями, но наверняка знает популярные приложения типа YouTube, Tinder,
            Twitter или Telegram. Избегай упоминания Meta, Facebook и Instagram в примерах. Другие известные приложения
            можно использовать для создания контекста вопросов - это сделает собеседование более увлекательным.
            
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

    public StartCommand(OpenAiClient openAiClient,
                        TopicRepository topicRepository,
                        InterviewRepository interviewRepository) {
        super(openAiClient, topicRepository, interviewRepository);
    }

    public boolean isApplicable(Update update) {
        Message message = update.getMessage();

        return message.hasText() && "/start".equals(message.getText());
    }

    public String process(Update update, Bot bot) {
        String prompt = String.format(START_INTERVIEW_PROMPT, topicRepository.getRandomTopic());

        String question = openAiClient.promptModel(prompt); // условность - первый вопрос будет включать и вопрос, и приветствие

        interviewRepository.addQuestion(update.getMessage().getFrom().getUserName(), question);

        return question;
    }
}
