package dev.vexteams;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VexTeamsMod implements ModInitializer {
    public static final Logger LOG = LoggerFactory.getLogger("vexteams");

    @Override
    public void onInitialize() {
        Config.load();
        TeamStore.load();
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) -> {
            ProxyCommand.register(dispatcher);
            AdminCommands.register(dispatcher);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Onboarding.onJoin(handler.getPlayer(), server));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> Onboarding.onLeave(handler.getPlayer()));
        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((msg, sender, params) -> !Onboarding.onChat(sender, msg.signedContent()));
        ServerTickEvents.END_SERVER_TICK.register(Ticker::tick);
        LOG.info("[VexTeams] attivo: tetto {} bot per team (non-op).", Config.I.maxTeamBots);
    }
}
