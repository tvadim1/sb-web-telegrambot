package xyz.tukhbatullin.sb_web_telegrambot.telegram;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Configuration
public class TelegramConfig {

    @Bean
    public TelegramBotsApi getTelegramBotsApi(Bot bot) throws TelegramApiException {
        TelegramBotsApi telegramBotsApi = new TelegramBotsApi(DefaultBotSession.class);
        telegramBotsApi.registerBot(bot);

        //1. SpringBoot автоматом регистрирует бин
        //2. Метод registerBot регистрирует обработку при помощи класса Bot
        //3. Метод registerBot также сразу запускает TG bot сессию

        return telegramBotsApi;
    }
}
