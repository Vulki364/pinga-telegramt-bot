package BotsMethods;

import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendPhoto;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;

public class SendImage {

    private final TelegramClient telegramClient;

    public SendImage(TelegramClient telegramClient) {
        this.telegramClient = telegramClient;
    }

    public void sendImage(Long chatId) {
        sendMessage(chatId, "Ваше Величество, с величайшим рвением и преданностью доложу: изображение уже в пути, и вскоре его лучи озарят Ваш взор!");
        new Thread(() -> {
            var imageURL = "https://avatars.mds.yandex.net/i?id=d0506b679d034092621a7cca017c1dab_l-5220681-images-thumbs&n=13";
            try {
                URL url = new URL(imageURL);
                var inputStream = url.openStream();

                SendPhoto sendPhoto = SendPhoto.builder()
                        .chatId(chatId)
                        .photo(new InputFile(inputStream, "random.jpg"))
                        .caption("Ваше Величество, вот оно — изображение, что Вы желали увидеть, пусть оно станет источником вдохновения и удовольствия!")
                        .build();

                telegramClient.execute(sendPhoto);

            } catch (MalformedURLException e) {
                throw new RuntimeException(e);
            } catch (IOException e) {
                throw new RuntimeException(e);
            } catch (TelegramApiException e) {
                throw new RuntimeException(e);
            }
        }).start();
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

}
