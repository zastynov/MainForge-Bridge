package dev.sh3lby.minegate.util;

import dev.sh3lby.minegate.config.PluginConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

public final class MessageFormatter {
    private final PluginConfig.MessageFormatsConfig formats;
    public MessageFormatter(PluginConfig.MessageFormatsConfig formats) { this.formats = formats; }

    public String formatMinecraftToTelegram(String player, String message) {
        return formats.getMinecraftToTelegram().replace("{player}", escapeHtml(stripColorCodes(player)))
                .replace("{message}", escapeHtml(stripColorCodes(message)));
    }
    public String formatSystemMessage(String message) { return formats.getSystemMessage().replace("{message}", escapeHtml(message)); }
    public String formatTelegramToMinecraft(String name, String message) {
        return formats.getTelegramToMinecraft().replace("{name}", name).replace("{message}", message);
    }
    public String formatReplyIndicator(String player) { return formats.getReplyIndicator().replace("{player}", player); }
    public String formatReply(String name, String indicator, String message) {
        return formats.getReplyFormat().replace("{telegramName}", name).replace("{replyIndicator}", indicator).replace("{message}", message);
    }
    public static String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
    public static String truncate(String text, int max) {
        if (text == null) return "";
        if (max < 4 || text.length() <= max) return text;
        return text.substring(0, max - 3) + "...";
    }
    public static Component parseLegacy(String text, boolean enabled) {
        if (text == null) return Component.empty();
        if (!enabled) return Component.literal(text);
        Component result = Component.empty();
        StringBuilder part = new StringBuilder();
        ChatFormatting active = null;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if ((ch == '&' || ch == '\u00a7') && i + 1 < text.length()) {
                ChatFormatting next = ChatFormatting.getByCode(text.charAt(i + 1));
                if (next != null) {
                    if (!part.isEmpty()) {
                        Component piece = Component.literal(part.toString());
                        result = result.append(active == null ? piece : piece.withStyle(active));
                        part.setLength(0);
                    }
                    active = next == ChatFormatting.RESET ? null : next;
                    i++;
                    continue;
                }
            }
            part.append(ch);
        }
        if (!part.isEmpty()) {
            Component piece = Component.literal(part.toString());
            result = result.append(active == null ? piece : piece.withStyle(active));
        }
        return result;
    }

    public static String stripColorCodes(String text) {
        if (text == null) return "";
        return text.replaceAll("(?i)&x(&[0-9a-f]){6}", "").replaceAll("(?i)§[0-9A-FK-ORX]", "")
                .replaceAll("(?i)&[0-9A-FK-OR]", "");
    }
}
