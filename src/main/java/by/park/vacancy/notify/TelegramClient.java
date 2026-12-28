package by.park.vacancy.notify;

public interface TelegramClient {

    long sendHtml(String text);

    void editHtml(long messageId, String text);
}
