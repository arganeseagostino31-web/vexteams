package dev.vexteams;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;

/**
 * Tutte le chiamate Minecraft sensibili alla versione (1.21.11) sono qui.
 * Se la compilazione fallisce, il 90% delle correzioni va fatto in questo file.
 */
public final class Compat {
    private Compat() {}

    public static boolean isOp(ServerPlayer p) {
        MinecraftServer s = p.level().getServer();
        return s.getPlayerList().isOp(p.nameAndId());
    }

    /** Sorgente comando con permessi da gamemaster (livello 2). */
    public static CommandSourceStack elevate(CommandSourceStack s) {
        return s.withPermission(LevelBasedPermissionSet.GAMEMASTER);
    }

    public static void msg(ServerPlayer p, String text) { p.sendSystemMessage(Component.literal(text)); }
}
