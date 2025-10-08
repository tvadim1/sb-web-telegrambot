package xyz.tukhbatullin.sb_web_telegrambot.telegram;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import xyz.tukhbatullin.sb_web_telegrambot.service.Command;

import java.util.List;

@Component
public class Bot extends TelegramLongPollingBot {
    private final List<Command> commands;
    private final String botUsername;

    public Bot(@Value("${bot.token}") String token,
               @Value("${bot.username}") String botUsername,
               List<Command> commands) {
        super(token);
        this.botUsername = botUsername;
        this.commands = commands;
    }

    @Override
    public void onUpdateReceived(Update update) {
//        if (update.hasMessage() && ("start".equals(update.getMessage().getText()))) {
//            SendMessage message = new SendMessage();
//            message.setChatId(update.getMessage().getChatId());
//            message.setText("Hello, "+ update.getMessage().getFrom().getFirstName()+ "!\n");
//
//            try {
//                this.execute(message);
//            } catch (TelegramApiException e) {
//                throw new RuntimeException(e);
//            }
//        }

        if (update.hasMessage()) {
            commands.stream()
                    .filter(s -> s.isApplicable(update))
                    .findFirst()
                    .ifPresent(command -> {
                        String answer = command.process(update, this);

                        SendMessage response = new SendMessage();
                        response.setChatId(update.getMessage().getChatId().toString());
                        response.setText(answer);

                        try {
                            this.execute(response);
                        } catch (TelegramApiException e) {
                            throw new IllegalStateException("...", e);
                        }
                    });
        }
    }

    @Override
    public String getBotUsername() {
        // Имя бота
        return botUsername;
    }
}