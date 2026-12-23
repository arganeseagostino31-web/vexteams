package dev.vexteams;

import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Flusso: nome (chat) -> colore (GUI) -> team su Vexbot -> schermata team -> GUI kit. */
public final class Onboarding {
    private Onboarding() {}
    enum Phase { NAME, COLOUR, SCREEN }
    static final class S { Phase phase = Phase.NAME; String name; long kitAt; }
    private static final Map<UUID, S> STATE = new ConcurrentHashMap<>();
    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9_]{3,16}$");

    public static void onJoin(ServerPlayer p, MinecraftServer s) {
        boolean op = Compat.isOp(p);
        TeamStore.Entry e = TeamStore.ofOwner(p.getUUID());
        if (e != null) { e.ownerOp = op; e.ownerName = p.getGameProfile().name(); TeamStore.put(e); return; }
        if (op && !Config.I.onboardingForOps) return;
        Ticker.later(s, Config.I.onboardingDelayTicks, () -> { if (!p.hasDisconnected()) start(p); });
    }

    public static void onLeave(ServerPlayer p) { STATE.remove(p.getUUID()); }

    public static void start(ServerPlayer p) {
        if (TeamStore.ofOwner(p.getUUID()) != null) return;
        STATE.put(p.getUUID(), new S());
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 80, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.literal("§6Crea il tuo team")));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("§eScrivi il nome in chat")));
        Compat.msg(p, "§6[Team] §fScrivi in chat il §enome del tuo team§f (3-16 caratteri: lettere, numeri, _).");
    }

    /** true = messaggio consumato (non va in chat pubblica). */
    public static boolean onChat(ServerPlayer p, String msg) {
        S st = STATE.get(p.getUUID());
        if (st == null || st.phase != Phase.NAME) return false;
        String name = msg.trim();
        MinecraftServer srv = p.level().getServer();
        srv.execute(() -> {
            if (!VALID.matcher(name).matches()) { Compat.msg(p, "§cNome non valido. Usa 3-16 caratteri: lettere, numeri, _."); return; }
            if (VexBridge.teamExists(name) || TeamStore.byTeamName(name) != null) { Compat.msg(p, "§cNome gia' in uso, scegline un altro."); return; }
            st.name = name; st.phase = Phase.COLOUR;
            ColourMenu.open(p);
        });
        return true;
    }

    public static void colourChosen(ServerPlayer p, String colour) {
        S st = STATE.get(p.getUUID());
        if (st == null || st.name == null) return;
        MinecraftServer srv = p.level().getServer();
        try {
            VexBridge.createTeam(st.name);
            VexBridge.setColour(st.name, colour);
            VexBridge.addPlayer(st.name, p.getGameProfile().name());
        } catch (Exception e) {
            VexTeamsMod.LOG.error("[VexTeams] creazione team fallita", e);
            Compat.msg(p, "§cErrore nella creazione del team. Avvisa un admin.");
            STATE.remove(p.getUUID());
            return;
        }
        TeamStore.Entry e = new TeamStore.Entry();
        e.name = st.name; e.colour = colour; e.ownerUuid = p.getUUID().toString();
        e.ownerName = p.getGameProfile().name(); e.ownerOp = Compat.isOp(p);
        TeamStore.put(e);
        Compat.msg(p, "§aTeam §f" + st.name + " §acreato su Vexbot!");
        // schermata team di Vexbot, con permessi elevati
        srv.getCommands().performPrefixedCommand(Compat.elevate(p.createCommandSourceStack()), Config.I.teamScreenCommand);
        st.phase = Phase.SCREEN;
        st.kitAt = srv.getTickCount() + Config.I.teamScreenDelayTicks;
    }

    static void tick(MinecraftServer s) {
        if (STATE.isEmpty()) return;
        long now = s.getTickCount();
        for (Map.Entry<UUID, S> en : STATE.entrySet()) {
            S st = en.getValue();
            if (st.phase != Phase.SCREEN || now < st.kitAt) continue;
            ServerPlayer p = s.getPlayerList().getPlayer(en.getKey());
            if (p == null) continue;
            if (p.containerMenu != p.inventoryMenu) continue; // un menu e' ancora aperto
            STATE.remove(en.getKey());
            KitMenu.open(p, st.name);
        }
    }
}
