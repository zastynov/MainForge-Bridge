package dev.sh3lby.minegate;

import dev.sh3lby.minegate.monitoring.MonitoringEvent;
import net.minecraftforge.event.ServerChatEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraft.server.level.ServerPlayer;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class ForgeEventHandler {
    private final MineGateMod mod;
    private final java.util.concurrent.ConcurrentMap<UUID, String> onlinePlayers = new ConcurrentHashMap<>();

    public ForgeEventHandler(MineGateMod mod) {
        this.mod = mod;
        ServerChatEvent.BUS.addListener(this::onChat);
        PlayerEvent.PlayerLoggedInEvent.BUS.addListener(this::onJoin);
        TickEvent.ServerTickEvent.Post.BUS.addListener(this::onServerTick);
        LivingDeathEvent.BUS.addListener(this::onDeath);
        ServerStartedEvent.BUS.addListener(this::onServerStarted);
        ServerStoppingEvent.BUS.addListener(this::onServerStopping);
    }

    private void onChat(ServerChatEvent event) {
        mod.getMonitoring().enqueue(MonitoringEvent.playerChat(
                event.getPlayer().getUUID(), event.getPlayer().getGameProfile().name(), event.getMessage().getString()));
    }
    private void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            onlinePlayers.put(player.getUUID(), player.getGameProfile().name());
            mod.getMonitoring().enqueue(MonitoringEvent.playerJoin(player.getGameProfile().name()));
        }
    }
    private void onServerTick(TickEvent.ServerTickEvent.Post event) {
        if (event.server().getTickCount() % 20 != 0) return;
        Set<UUID> active = ConcurrentHashMap.newKeySet();
        for (ServerPlayer player : event.server().getPlayerList().getPlayers()) {
            active.add(player.getUUID());
            onlinePlayers.putIfAbsent(player.getUUID(), player.getGameProfile().name());
        }
        onlinePlayers.forEach((uuid, name) -> {
            if (!active.contains(uuid) && onlinePlayers.remove(uuid, name))
                mod.getMonitoring().enqueue(MonitoringEvent.playerQuit(name));
        });
    }
    private void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            mod.getMonitoring().enqueue(MonitoringEvent.playerDeath(player.getDisplayName().getString() + " погиб"));
    }
    private void onServerStarted(ServerStartedEvent event) {
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers())
            onlinePlayers.put(player.getUUID(), player.getGameProfile().name());
        mod.onServerStarted(event.getServer());
        mod.getMonitoring().enqueue(MonitoringEvent.serverStart());
    }
    private void onServerStopping(ServerStoppingEvent event) {
        mod.getMonitoring().enqueue(MonitoringEvent.serverStop());
        mod.shutdownServices();
    }
}
