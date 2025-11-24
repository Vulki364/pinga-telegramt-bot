package com.example.pingabot;

import BotsMethods.SendImage;
import org.slf4j.Logger;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Component
public class UpdateConsumer implements LongPollingSingleThreadUpdateConsumer {

    private final TelegramClient telegramClient;
    private Logger logger;

    SendImage sendImage;

    static class UpdateConsumerService {

    }

    public UpdateConsumer() {
        this.telegramClient = new OkHttpTelegramClient(
                "8318635476:AAFZMp2xAJ2Ov5fYpxiCTCsLWTIVpceGURY"
        );
    }

    @Override
    public void consume(Update update) {
        if (update.hasMessage()) {
            String messageText = update.getMessage().getText();
            Long chatId = update.getMessage().getChatId();

            if (messageText.equals("/start")) {
                try {
                    sendMainMenu(chatId);
                } catch (TelegramApiException e) {
                    throw new RuntimeException(e);
                }
            } else if (messageText.contains(" ") && messageText.split(" ").length == 3) {
                processCurrencyConversion(chatId, messageText);
            } else {
                SendMessage sendMessage = SendMessage.builder()
                        .text("Я МОЯ ТВОЯ НЕ ПОНИМАТЬ!\n Нажеми на --> /start <--")
                        .chatId(chatId)
                        .build();
                try {
                    telegramClient.execute(sendMessage);
                } catch (TelegramApiException e) {
                    throw new RuntimeException(e);
                }
            }
        } else if (update.hasCallbackQuery()) {
            handleCallbackQuery(update.getCallbackQuery());
        }
    }

    private void handleCallbackQuery(CallbackQuery callbackQuery) {
        var data = callbackQuery.getData();
        var chatId = callbackQuery.getFrom().getId();
        var user = callbackQuery.getFrom(); // Получаем объект User
        switch (data) {
            case "my_name" -> sendMyName(chatId, user); // Передаем объект User
            case "long_process" -> sendImage.sendImage(chatId);
            case "currency_converter" -> sendConversionGuide(chatId);
            case "random_fact" -> sendRandomFact(chatId);
            default -> sendMessage(chatId, "Моя не понимать что твоя мне командавать");
        }
    }

    private void sendMessage(Long chatId, String messageText) {
        SendMessage sendMessage = SendMessage.builder()
                .text(messageText)
                .chatId(chatId)
                .build();
        try {
            telegramClient.execute(sendMessage);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    private void sendMyName(Long chatId, User user) {
        var text = "Глубочайшим почтением приветствую Вас\n\n " +
                "Ваше благородное имя, что сияет ярче звезд на небосклоне и" +
                "\n Ваш прославленный ID, что гремит в веках(который теперь мне также известен): @%s".formatted(user.getFirstName() + " " + user.getId(), user.getUserName());
        sendMessage(chatId, text);
    }

    private void sendMainMenu(Long chatId) throws TelegramApiException {
        SendMessage sendMessage = SendMessage.builder()
                .text("Ваше величество, выберите действие")
                .chatId(chatId)
                .build();

        var button1 = InlineKeyboardButton.builder()
                .text("Как меня звать \uD83D\uDC51")
                .callbackData("my_name")
                .build();

        var button3 = InlineKeyboardButton.builder()
                .text("Очень долгая операция \uD83D\uDC31 ")
                .callbackData("long_process")
                .build();

        var button4 = InlineKeyboardButton.builder()
                .text("Конвертер валют \uD83D\uDCB0 (в разработке!)")
                .callbackData("currency_converter")
                .build();

        var factButton = InlineKeyboardButton.builder()
                .text("Случайный цитата Дж. Стетхема \uD83E\uDDB2")
                .callbackData("random_fact")
                .build();

        List<InlineKeyboardRow> keyboardRows = List.of(
                new InlineKeyboardRow(button1),
                new InlineKeyboardRow(button3),
                new InlineKeyboardRow(button4),
                new InlineKeyboardRow(factButton)
        );

        InlineKeyboardMarkup markup = new InlineKeyboardMarkup(keyboardRows);
        sendMessage.setReplyMarkup(markup);
        telegramClient.execute(sendMessage);
    }

    private void sendConversionGuide(Long chatId) {
        SendMessage sendMessage = SendMessage.builder()
                .text("Отправьте сумму и валюту в формате: `сумма_валюта_исходная_валюта_целевая`\nНапример: `100 USD EUR`.")
                .parseMode("Markdown") // Включаем разметку Markdown
                .chatId(chatId)
                .build();
        try {
            telegramClient.execute(sendMessage);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }

    private void processCurrencyConversion(Long chatId, String message) {
        String[] parts = message.trim().split(" ");
        double amount = Double.parseDouble(parts[0]);
        String sourceCurrency = parts[1].toUpperCase();
        String targetCurrency = parts[2].toUpperCase();

        try {
            double rate = getExchangeRate(sourceCurrency, targetCurrency);
            double result = amount * rate;
            SendMessage sendMessage = SendMessage.builder()
                    .text("%s %s = %.2f %s".formatted(amount, sourceCurrency, result, targetCurrency))
                    .chatId(chatId)
                    .build();
            telegramClient.execute(sendMessage);
        } catch (IOException e) {
            sendMessage(chatId, "Что-то пошло не так при получении курса.");
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }


    private double getExchangeRate(String sourceCurrency, String targetCurrency) throws IOException {
        RestTemplate restTemplate = new RestTemplate();
        String apiUrl = "https://api.exchangerate.host/latest?base=%s&symbols=%s";
        String formattedUrl = String.format(apiUrl, sourceCurrency, targetCurrency);

        RateResponse response = restTemplate.getForObject(formattedUrl, RateResponse.class);
        if (response != null && response.rates() != null) {
            return response.rates().getOrDefault(targetCurrency, 0.0);
        }
        return 0.0;
    }

    // Вспомогательный класс для десериализации JSON-ответа
    record RateResponse(Map<String, Double> rates) {
    }

    ;


    private void sendRandomFact(Long chatId) {
        FactRepository factRepo = new FactRepository(); // создание экземпляра репозитория
        String randomFact = factRepo.getRandomFact(); // получаем случайный факт

        SendMessage factMessage = SendMessage.builder()
                .text("\uD83D\uDC46 Цитата: " + randomFact)
                .chatId(chatId)
                .build();
        try {
            telegramClient.execute(factMessage);
        } catch (TelegramApiException e) {
            throw new RuntimeException(e);
        }
    }
}