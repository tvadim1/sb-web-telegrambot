# Telegram Bot + OpenAI интервью

## Описание
Spring Boot приложение для теста Telegram Bot API и RestTemplate/WebClient синхронного запроса к https://api.openai.com

## Технологии
- Java 21
- Spring Boot 4.0.0-M3
- Gradle
- org.telegram:telegrambots:6.9.7.1

## Требования
- отсутствуют

## Запуск
```bash
git clone https://github.com/tvadim1/sb-web-telegrambot.git
cd sb-web-telegrambot
./gradlew bootRun -DTELEGRAM_BOT_TOKEN=ваш_токен -DTELEGRAM_BOT_USERNAME=имя_бота -DOPENAI_API_KEY=ваш_openai_ключ
```