package by.park.vacancy.support;

import by.park.vacancy.notify.TelegramClient;

import java.util.ArrayList;
import java.util.List;

/**
 * Test double that records outbound Telegram payloads.
 */
public final class RecordingTelegramClient implements TelegramClient {

    private final List<String> sent = new ArrayList<>();
    private boolean succeed = true;

    public void failNext() {
        this.succeed = false;
    }

    @Override
    public boolean sendHtml(String text) {
        sent.add(text);
        return succeed;
    }

    public List<String> sent() {
        return List.copyOf(sent);
    }
}
