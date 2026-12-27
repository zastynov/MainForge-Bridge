package dev.sh3lby.minegate.commands;

import dev.sh3lby.minegate.config.PluginConfig;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public final class CustomCommandManager {
    private final PluginConfig config;
    private final Logger logger;
    private volatile MinecraftServer server;

    public CustomCommandManager(PluginConfig config, Logger logger) {
        this.config = config;
        this.logger = logger;
    }
    public void setServer(MinecraftServer server) { this.server = server; }

    public List<String> executeCommand(String name, String[] args) {
        Map<String, PluginConfig.CustomCommandConfig> commands = config.getCustomCommands();
        PluginConfig.CustomCommandConfig setting = commands == null ? null : commands.get(name.toLowerCase());
        if (setting == null) return List.of("Команда не найдена в конфигурации");
        String command = setting.getCommand();
        if (setting.isNeedPlayer()) {
            if (args.length == 0) return List.of("Требуется указать имя игрока");
            String player = args[0].replaceAll("[^A-Za-z0-9_]{1,}", "");
            command = command.replace("%player%", player);
        }
        MinecraftServer current = server;
        if (current == null) return List.of("Сервер ещё не готов");
        String finalCommand = command.startsWith("/") ? command.substring(1) : command;
        CompletableFuture<Integer> result = new CompletableFuture<>();
        current.execute(() -> {
            try {
                int value = current.getCommands().performPrefixedCommand(current.createCommandSourceStack(), finalCommand);
                result.complete(value);
            } catch (Throwable error) {
                result.completeExceptionally(error);
            }
        });
        try {
            int value = result.get(6, TimeUnit.SECONDS);
            if (name.equalsIgnoreCase("online") || finalCommand.equalsIgnoreCase("list")) {
                List<String> names = new ArrayList<>();
                current.getPlayerList().getPlayers().forEach(player -> names.add(player.getGameProfile().name()));
                return List.of("Онлайн (" + names.size() + "): " + (names.isEmpty() ? "никого" : String.join(", ", names)));
            }
            return List.of("Команда выполнена. Код результата: " + value);
        } catch (Exception error) {
            logger.warning("MineGate command execution failed: " + error.getMessage());
            return List.of("Не удалось выполнить команду: " + error.getMessage());
        }
    }

    public String getHelpText() {
        Map<String, PluginConfig.CustomCommandConfig> commands = config.getCustomCommands();
        if (commands == null || commands.isEmpty()) return "Нет доступных команд";
        StringBuilder text = new StringBuilder("Доступные команды:\n");
        commands.forEach((name, setting) -> text.append('/').append(name)
                .append(setting.isNeedPlayer() ? " <player>" : "")
                .append(" — ").append(setting.getDescription() == null ? "" : setting.getDescription()).append('\n'));
        return text.toString().trim();
    }
    public boolean isCommandAvailable(String name) {
        return config.getCustomCommands() != null && config.getCustomCommands().containsKey(name.toLowerCase());
    }
}
