package dev.sh3lby.minegate.config;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

public final class ConfigManager {
    private final Path configPath;
    private final Logger logger;
    private PluginConfig config;

    public ConfigManager(Path configDirectory, Logger logger) {
        this.configPath = configDirectory.resolve("config.yml");
        this.logger = logger;
    }

    public void load() {
        try {
            Files.createDirectories(configPath.getParent());
            if (Files.notExists(configPath)) {
                try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.yml")) {
                    if (input == null) throw new IllegalStateException("Default config.yml is missing from the mod jar");
                    Files.copy(input, configPath);
                }
            }
            Map<String, Object> root;
            try (Reader reader = Files.newBufferedReader(configPath)) {
                Object loaded = new Yaml().load(reader);
                root = loaded instanceof Map<?, ?> map ? castMap(map) : Map.of();
            }
            config = parse(root);
            if (config.getTelegram().getToken().isBlank() || config.getTelegram().getChatId().isBlank()) {
                logger.warning("MineGate: set telegram.token and telegram.chat-id in config.yml");
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Could not load " + configPath, exception);
        }
    }

    public PluginConfig getConfig() { return config; }

    private PluginConfig parse(Map<String, Object> root) {
        PluginConfig result = new PluginConfig();
        Map<String, Object> telegram = section(root, "telegram");
        PluginConfig.TelegramConfig tg = new PluginConfig.TelegramConfig();
        tg.setToken(string(telegram, "token", ""));
        tg.setChatId(string(telegram, "chat-id", ""));
        tg.setPollTimeoutSeconds(integer(telegram, "poll-timeout-seconds", 20));
        result.setTelegram(tg);

        Map<String, Object> bridge = section(root, "bridge");
        PluginConfig.BridgeConfig br = new PluginConfig.BridgeConfig();
        br.setEnabled(bool(bridge, "enabled", true));
        br.setReadOnly(bool(bridge, "read-only", false));
        br.setCooldownMs(longValue(bridge, "cooldown-ms", 1000));
        br.setMaxMessageLength(integer(bridge, "max-message-length", 220));
        br.setEnableColorCodes(bool(bridge, "enable-color-codes", true));
        result.setBridge(br);

        Map<String, Object> reply = section(root, "reply");
        PluginConfig.ReplyConfig rp = new PluginConfig.ReplyConfig();
        rp.setEnabled(bool(reply, "enabled", true));
        rp.setMaxAgeSeconds(longValue(reply, "max-age-seconds", 3600));
        result.setReply(rp);

        Map<String, Object> events = section(root, "events");
        PluginConfig.EventsConfig ev = new PluginConfig.EventsConfig();
        ev.setJoin(bool(events, "join", true));
        ev.setQuit(bool(events, "quit", true));
        ev.setDeath(bool(events, "death", true));
        ev.setServer(bool(events, "server", true));
        result.setEvents(ev);

        Map<String, Object> formats = section(root, "formats");
        PluginConfig.MessageFormatsConfig fm = new PluginConfig.MessageFormatsConfig();
        fm.setMinecraftToTelegram(string(formats, "minecraft-to-telegram", "⛏ {player}: {message}"));
        fm.setTelegramToMinecraft(string(formats, "telegram-to-minecraft", "[TG] {name}: {message}"));
        fm.setSystemMessage(string(formats, "system-message", "⚙ {message}"));
        fm.setReplyIndicator(string(formats, "reply-indicator", "[в ответ {player}]"));
        fm.setReplyFormat(string(formats, "reply-format", "@{telegramName} {replyIndicator}: {message}"));
        result.setFormats(fm);

        Map<String, PluginConfig.CustomCommandConfig> commands = new HashMap<>();
        for (Map.Entry<String, Object> entry : section(root, "custom-commands").entrySet()) {
            if (!(entry.getValue() instanceof Map<?, ?> raw)) continue;
            Map<String, Object> command = castMap(raw);
            PluginConfig.CustomCommandConfig cc = new PluginConfig.CustomCommandConfig();
            cc.setNeedPlayer(bool(command, "need-player", false));
            cc.setCommand(string(command, "command", ""));
            cc.setDescription(string(command, "description", ""));
            cc.setMaxOutputLines(integer(command, "max-output-lines", 15));
            commands.put(entry.getKey().toLowerCase(), cc);
        }
        result.setCustomCommands(commands);
        return result;
    }

    private static Map<String, Object> section(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value instanceof Map<?, ?> nested ? castMap(nested) : Map.of();
    }
    private static Map<String, Object> castMap(Map<?, ?> map) {
        Map<String, Object> result = new HashMap<>();
        map.forEach((key, value) -> result.put(String.valueOf(key), value));
        return result;
    }
    private static String string(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key); return value == null ? fallback : String.valueOf(value);
    }
    private static boolean bool(Map<String, Object> map, String key, boolean fallback) {
        Object value = map.get(key); return value instanceof Boolean b ? b : value == null ? fallback : Boolean.parseBoolean(String.valueOf(value));
    }
    private static int integer(Map<String, Object> map, String key, int fallback) {
        Object value = map.get(key); return value instanceof Number n ? n.intValue() : fallback;
    }
    private static long longValue(Map<String, Object> map, String key, long fallback) {
        Object value = map.get(key); return value instanceof Number n ? n.longValue() : fallback;
    }
}
