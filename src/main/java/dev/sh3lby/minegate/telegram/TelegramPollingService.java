package dev.sh3lby.minegate.telegram;

import dev.sh3lby.minegate.bridge.ChatBridge;
import dev.sh3lby.minegate.commands.CustomCommandManager;
import dev.sh3lby.minegate.config.PluginConfig;
import dev.sh3lby.minegate.telegram.model.GetUpdatesResponse;
import dev.sh3lby.minegate.telegram.model.Message;
import dev.sh3lby.minegate.telegram.model.Update;
import net.minecraft.server.MinecraftServer;

import java.util.List;
import java.util.logging.Logger;

public final class TelegramPollingService {
    private final TelegramBotClient telegram;
    private final ChatBridge bridge;
    private final CustomCommandManager commands;
    private final PluginConfig config;
    private final Logger logger;
    private volatile MinecraftServer server;
    private volatile boolean running;
    private Thread thread;
    private Long lastUpdateId;

    public TelegramPollingService(TelegramBotClient telegram, ChatBridge bridge,
                                  CustomCommandManager commands, PluginConfig config, Logger logger) {
        this.telegram = telegram;
        this.bridge = bridge;
        this.commands = commands;
        this.config = config;
        this.logger = logger;
    }
    public void setServer(MinecraftServer server) { this.server = server; }
    public void start() {
        if (running) return;
        running = true;
        thread = new Thread(this::loop, "MineGate-TelegramPolling");
        thread.setDaemon(true);
        thread.start();
    }
    public void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
            try { thread.join(5000); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        }
    }
    private void loop() {
        int errors = 0;
        telegram.deleteWebhook();
        while (running) {
            try {
                GetUpdatesResponse response = telegram.getUpdates(lastUpdateId == null ? null : lastUpdateId + 1,
                        config.getTelegram().getPollTimeoutSeconds());
                if (response == null || !Boolean.TRUE.equals(response.getOk())) {
                    if (++errors >= 5) { Thread.sleep(30000); errors = 0; }
                    else Thread.sleep(5000);
                    continue;
                }
                errors = 0;
                List<Update> updates = response.getResult();
                if (updates == null) continue;
                for (Update update : updates) {
                    if (update.getUpdateId() != null) lastUpdateId = update.getUpdateId();
                    Message message = update.getMessage() != null ? update.getMessage() : update.getEditedMessage();
                    if (message == null || message.getChat() == null || message.getText() == null) continue;
                    if (!telegram.getChatId().equals(String.valueOf(message.getChat().getId()))) continue;
                    if (message.getText().startsWith("/")) handleCommand(message);
                    else {
                        MinecraftServer current = server;
                        if (current != null) current.execute(() -> bridge.processTelegramMessage(message));
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                logger.warning("MineGate Telegram polling error: " + e.getMessage());
                try { Thread.sleep(5000); } catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); break; }
            }
        }
    }
    private void handleCommand(Message message) {
        String[] parts = message.getText().substring(1).split("\\s+", 2);
        String name = parts[0].split("@")[0].toLowerCase();
        String[] args = parts.length > 1 ? parts[1].split("\\s+") : new String[0];
        if (name.equals("help")) {
            telegram.sendMessage(commands.getHelpText(), message.getMessageId());
            return;
        }
        if (!commands.isCommandAvailable(name)) return;
        List<String> result = commands.executeCommand(name, args);
        telegram.sendMessage(String.join("\n", result), message.getMessageId());
    }
}
