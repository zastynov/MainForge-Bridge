package dev.sh3lby.minegate;

import dev.sh3lby.minegate.bridge.ChatBridge;
import dev.sh3lby.minegate.bridge.MessageQueue;
import dev.sh3lby.minegate.bridge.ReplyStorage;
import dev.sh3lby.minegate.commands.CustomCommandManager;
import dev.sh3lby.minegate.config.ConfigManager;
import dev.sh3lby.minegate.config.PluginConfig;
import dev.sh3lby.minegate.monitoring.MonitoringEvent;
import dev.sh3lby.minegate.monitoring.MonitoringService;
import dev.sh3lby.minegate.telegram.TelegramBotClient;
import dev.sh3lby.minegate.telegram.TelegramOutboundService;
import dev.sh3lby.minegate.telegram.TelegramPollingService;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;

import java.util.logging.Logger;

@Mod(MineGateMod.MOD_ID)
public final class MineGateMod {
    public static final String MOD_ID = "minegate";
    private final Logger logger = Logger.getLogger("MineGate");
    private ConfigManager configManager;
    private TelegramBotClient telegram;
    private TelegramOutboundService outbound;
    private TelegramPollingService polling;
    private MessageQueue queue;
    private ReplyStorage replies;
    private ChatBridge bridge;
    private MonitoringService monitoring;
    private CustomCommandManager commands;
    private volatile boolean shutdown;

    public MineGateMod() {
        try {
            configManager = new ConfigManager(FMLPaths.CONFIGDIR.get().resolve("minegate"), logger);
            configManager.load();
            PluginConfig config = configManager.getConfig();
            queue = new MessageQueue(logger);
            replies = new ReplyStorage(config.getReply().getMaxAgeSeconds(), logger);
            telegram = new TelegramBotClient(config, logger);
            bridge = new ChatBridge(queue, replies, telegram, config, logger);
            outbound = new TelegramOutboundService(queue, replies, telegram, logger);
            monitoring = new MonitoringService(bridge, config, logger);
            commands = new CustomCommandManager(config, logger);
            polling = new TelegramPollingService(telegram, bridge, commands, config, logger);
            MinecraftForge.EVENT_BUS.register(new ForgeEventHandler(this));
            logger.info("MineGate Forge initialized; configuration: config/minegate/config.yml");
        } catch (Exception exception) {
            logger.severe("MineGate failed to initialize: " + exception.getMessage());
            throw new RuntimeException(exception);
        }
    }

    public void onServerStarted(MinecraftServer server) {
        bridge.setServer(server);
        commands.setServer(server);
        polling.setServer(server);
        PluginConfig config = configManager.getConfig();
        if (!config.getTelegram().getToken().isBlank()
                && !config.getTelegram().getChatId().isBlank()
                && !config.getTelegram().getToken().equals("<BOT_TOKEN>")
                && !config.getTelegram().getChatId().equals("<CHAT_ID>")) {
            outbound.start();
            monitoring.start();
            polling.start();
            logger.info("MineGate Telegram bridge started");
        } else {
            logger.warning("MineGate is installed but Telegram is not configured. Set telegram.token and telegram.chat-id.");
        }
    }
    public MonitoringService getMonitoring() { return monitoring; }

    public synchronized void shutdownServices() {
        if (shutdown) return;
        shutdown = true;
        if (polling != null) polling.stop();
        if (monitoring != null) monitoring.stop(1500L);
        if (outbound != null) outbound.stop(1500L);
        if (replies != null) replies.shutdown();
    }
}
