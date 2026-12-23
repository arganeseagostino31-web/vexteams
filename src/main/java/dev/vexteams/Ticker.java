package dev.vexteams;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Scheduler, adozione bot nuovi, tetto 50, applicazione automatica del kit. */
public final class Ticker {
    private Ticker() {}
    private record Task(long at, Runnable r) {}
    private record Adopt(String team, Set<String> before, long until) {}
    private static final List<Task> TASKS = new CopyOnWriteArrayList<>();
    private static final List<Adopt> ADOPT = new CopyOnWriteArrayList<>();
    private static final Map<String, Set<String>> KITTED = new ConcurrentHashMap<>();

    public static void later(MinecraftServer s, int ticks, Runnable r) { TASKS.add(new Task(s.getTickCount() + ticks, r)); }
    public static void adoptNewBots(MinecraftServer s, String team, Set<String> before) {
        ADOPT.add(new Adopt(team, before, s.getTickCount() + 400));
    }
    public static void resetKitted(String team) { KITTED.remove(team.toLowerCase()); }

    public static int applyKitToTeam(MinecraftServer s, String team) {
        TeamStore.Entry e = TeamStore.byTeamName(team);
        if (e == null || e.kit.isEmpty()) return 0;
        ItemStack[] plan = KitPolicy.plan(e.kit, VexBridge.kitSize());
        if (plan == null) return 0;
        int n = 0;
        Set<String> done = KITTED.computeIfAbsent(team.toLowerCase(), k -> ConcurrentHashMap.newKeySet());
        for (String bot : VexBridge.teamBots(team)) {
            ServerPlayer b = VexBridge.bot(s, bot);
            if (b == null) continue;
            ItemStack[] copy = new ItemStack[plan.length];
            for (int i = 0; i < plan.length; i++) copy[i] = plan[i].copy();
            VexBridge.applyKit(b, copy);
            done.add(bot); n++;
        }
        return n;
    }

    public static void tick(MinecraftServer s) {
        long now = s.getTickCount();
        for (Task t : TASKS) if (now >= t.at) { TASKS.remove(t); try { t.r.run(); } catch (Exception e) { VexTeamsMod.LOG.error("task", e); } }
        Onboarding.tick(s);

        if (now % 10 == 0) for (Adopt a : ADOPT) {
            Set<String> fresh = new LinkedHashSet<>(VexBridge.allBots());
            fresh.removeAll(a.before);
            if (!fresh.isEmpty()) { VexBridge.addBots(a.team, fresh); a.before.addAll(fresh); }
            if (now > a.until) ADOPT.remove(a);
        }
        if (now % 40 != 0) return;
        for (TeamStore.Entry e : TeamStore.all()) {
            Set<String> bots = VexBridge.teamBots(e.name);
            boolean unlimited = e.ownerOp && Config.I.opsBypassCap;
            if (!unlimited && bots.size() > Config.I.maxTeamBots) {
                int extra = bots.size() - Config.I.maxTeamBots;
                Iterator<String> it = bots.iterator();
                String[] list = bots.toArray(new String[0]);
                for (int i = list.length - 1; i >= 0 && extra > 0; i--, extra--) VexBridge.despawn(s, list[i]);
                ServerPlayer o = s.getPlayerList().getPlayer(UUID.fromString(e.ownerUuid));
                if (o != null) Compat.msg(o, "§cIl tuo team puo' avere al massimo " + Config.I.maxTeamBots + " bot.");
            }
            if (Config.I.autoApplyTeamKit && !e.kit.isEmpty()) {
                Set<String> done = KITTED.computeIfAbsent(e.name.toLowerCase(), k -> ConcurrentHashMap.newKeySet());
                boolean fresh = false;
                for (String b : bots) if (!done.contains(b)) { fresh = true; break; }
                if (fresh) applyKitToTeam(s, e.name);
            }
        }
    }
}
