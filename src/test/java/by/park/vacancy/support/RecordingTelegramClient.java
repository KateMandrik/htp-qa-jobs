package by.park.vacancy.support;

import by.park.vacancy.notify.TelegramClient;

import java.util.ArrayList;
import java.util.List;

/**
 * Test double that records outbound Telegram payloads.
 */
public final class RecordingTelegramClient implements TelegramClient {

    private final List<String> sent = new ArrayList<>();
    private final List<String> edited = new ArrayList<>();
    private boolean succeed = true;
    private long nextId = 100L;

    public void failNext() {
        this.succeed = false;
    }

    @Override
    public long sendHtml(String text) {
        sent.add(text);
        if (!succeed) {
            throw new IllegalStateException("Telegram send failed");
        }
        return nextId++;
    }

    @Override
    public void editHtml(long messageId, String text) {
        edited.add(text);
        if (!succeed) {
            throw new IllegalStateException("Telegram edit failed");
        }
    }

    public List<String> sent() {
        return List.copyOf(sent);
    }

    public List<String> edited() {
        return List.copyOf(edited);
    }
}
