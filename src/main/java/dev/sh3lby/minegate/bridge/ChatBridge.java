package dev.sh3lby.minegate.bridge;

import dev.sh3lby.minegate.config.PluginConfig;
import dev.sh3lby.minegate.telegram.TelegramBotClient;
import dev.sh3lby.minegate.telegram.model.Message;
import dev.sh3lby.minegate.util.MessageFormatter;
import dev.sh3lby.minegate.util.NameResolver;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.logging.Logger;

public final class ChatBridge {
    private final MessageQueue queue;
    private final ReplyStorage replies;
    private final TelegramBotClient telegram;
    private final PluginConfig config;
    private final Logger logger;
    private final MessageFormatter formatter;
    private volatile MinecraftServer server;

    public ChatBridge(MessageQueue queue, ReplyStorage replies, TelegramBotClient telegram,
                      PluginConfig config, Logger logger) {
        this.queue = queue;
        this.replies = replies;
        this.telegram = telegram;
        this.config = config;
        this.logger = logger;
        this.formatter = new MessageFormatter(config.getFormats());
    }

    public void setServer(MinecraftServer server) { this.server = server; }

    public void sendMinecraftToTelegram(String player, String message) {
        if (!config.getBridge().isEnabled()) return;
        String formatted = MessageFormatter.truncate(formatter.formatMinecraftToTelegram(player, message),
                config.getBridge().getMaxMessageLength());
        String id = config.getReply().isEnabled() ? java.util.UUID.randomUUID().toString() : null;
        queue.enqueue(new MessageQueue.QueuedMessage(formatted, MessageQueue.MessageSource.MINECRAFT,
                null, id, config.getReply().isEnabled() ? player : null));
    }

    public void sendSystemToTelegram(String message) {
        if (config.getBridge().isEnabled()) queue.enqueue(new MessageQueue.QueuedMessage(
                formatter.formatSystemMessage(message), MessageQueue.MessageSource.SYSTEM));
    }

    public void processTelegramMessage(Message message) {
        if (!config.getBridge().isEnabled() || config.getBridge().isReadOnly()) return;
        if (message.getFrom() != null && Boolean.TRUE.equals(message.getFrom().getIsBot())) return;
        if (message.getChat() == null || !telegram.getChatId().equals(String.valueOf(message.getChat().getId()))) return;
        String text = message.getText();
        if (text == null || text.isBlank()) return;

        String name = NameResolver.resolveTelegramName(message.getFrom());
        Component output;
        Message replied = message.getReplyToMessage();
        ReplyStorage.ReplyMapping mapping = replied != null && config.getReply().isEnabled()
                ? replies.getByTelegramMessageId(replied.getMessageId()) : null;
        if (mapping != null && mapping.getPlayerName() != null) {
            String original = mapping.getOriginalText();
            String prefix = formatter.formatMinecraftToTelegram(mapping.getPlayerName(), "");
            if (original != null && original.startsWith(prefix)) original = original.substring(prefix.length());
            String indicator = formatter.formatReplyIndicator(mapping.getPlayerName());
            Component hover = Component.literal(mapping.getPlayerName() + ": " + (original == null ? "" : original));
            Component replyLabel = MessageFormatter.parseLegacy(indicator, config.getBridge().isEnableColorCodes())
                    .withStyle(style -> style.withItalic(true).withHoverEvent(new HoverEvent.ShowText(hover)));
            output = Component.literal("@" + name + " ").append(replyLabel)
                    .append(Component.literal(": ")).append(MessageFormatter.parseLegacy(text, config.getBridge().isEnableColorCodes()));
        } else {
            output = MessageFormatter.parseLegacy(formatter.formatTelegramToMinecraft(name, text),
                    config.getBridge().isEnableColorCodes());
        }

        MinecraftServer current = server;
        if (current == null) return;
        Component finalOutput = output;
        current.execute(() -> {
            for (ServerPlayer player : current.getPlayerList().getPlayers()) player.sendSystemMessage(finalOutput);
        });
    }

    public MessageQueue getMessageQueue() { return queue; }
}
