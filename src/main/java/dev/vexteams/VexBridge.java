package dev.vexteams;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;

/** Accesso a Vexbot via reflection (nessuna dipendenza di compilazione). */
public final class VexBridge {
    private VexBridge() {}
    private static Class<?> TM, KM, API;
    private static Method tmGet, tmGetOrCreate, tmExists, tmAddPlayer, tmAddBots, tmRemoveBots, tmDelete, teamBots;
    private static Method kmApply, apiListBots, apiDespawn, apiTracked;
    private static Field kmKitSize;
    private static boolean ready;

    private static synchronized void init() {
        if (ready) return;
        try {
            TM = Class.forName("vexbot.team.TeamManager");
            KM = Class.forName("vexbot.kit.KitManager");
            API = Class.forName("vexbot.api.VexBotApi");
            tmGet = TM.getMethod("get", String.class);
            tmGetOrCreate = TM.getMethod("getOrCreate", String.class);
            tmExists = TM.getMethod("exists", String.class);
            tmAddPlayer = TM.getMethod("addPlayerToTeam", String.class, String.class);
            tmAddBots = TM.getMethod("addBotsToTeam", String.class, Collection.class);
            tmRemoveBots = TM.getMethod("removeBotsFromTeam", String.class, Collection.class);
            tmDelete = TM.getMethod("delete", String.class);
            kmApply = KM.getMethod("apply", ServerPlayer.class, ItemStack[].class);
            try { kmKitSize = KM.getDeclaredField("KIT_SIZE"); kmKitSize.setAccessible(true); } catch (Exception ignored) {}
            apiListBots = API.getMethod("listBots");
            apiDespawn = API.getMethod("despawnBot", MinecraftServer.class, String.class);
            apiTracked = API.getMethod("resolveTrackedBotPlayer", MinecraftServer.class, String.class);
            ready = true;
        } catch (Exception e) { throw new IllegalStateException("Vexbot non compatibile: " + e, e); }
    }

    @SuppressWarnings("unchecked")
    private static <T> T call(Method m, Object target, Object... a) {
        init();
        try { return (T) m.invoke(target, a); }
        catch (Exception e) { throw new IllegalStateException("Vexbot call " + m.getName() + ": " + e, e); }
    }

    public static boolean teamExists(String n) { init(); return call(tmExists, null, n); }
    public static void createTeam(String n) { init(); call(tmGetOrCreate, null, n); }
    public static void deleteTeam(String n) { init(); call(tmDelete, null, n); }
    public static void addPlayer(String team, String player) { init(); call(tmAddPlayer, null, team, player); }
    public static void addBots(String team, Collection<String> bots) { init(); call(tmAddBots, null, team, bots); }

    /** Nomi dei bot del team (copia). */
    @SuppressWarnings("unchecked")
    public static Set<String> teamBots(String team) {
        init();
        Object t = call(tmGet, null, team);
        if (t == null) return new LinkedHashSet<>();
        try {
            Method m = t.getClass().getMethod("getBotNames");
            return new LinkedHashSet<>((Set<String>) m.invoke(t));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    /** Colore del nametag (campo public volatile String nameTagColour di BotTeam). */
    public static void setColour(String team, String colour) {
        init();
        Object t = call(tmGet, null, team);
        if (t == null) return;
        try { t.getClass().getField("nameTagColour").set(t, colour); }
        catch (Exception e) { VexTeamsMod.LOG.warn("[VexTeams] impossibile impostare il colore: {}", e.toString()); }
    }

    public static List<String> allBots() { init(); List<String> l = call(apiListBots, null); return new ArrayList<>(l); }
    public static boolean despawn(MinecraftServer s, String bot) { init(); return call(apiDespawn, null, s, bot); }
    public static ServerPlayer bot(MinecraftServer s, String name) { init(); return call(apiTracked, null, s, name); }

    public static int kitSize() {
        init();
        try { if (kmKitSize != null) return kmKitSize.getInt(null); } catch (Exception ignored) {}
        return 41;
    }
    public static void applyKit(ServerPlayer bot, ItemStack[] stacks) { init(); call(kmApply, null, bot, stacks); }
}
