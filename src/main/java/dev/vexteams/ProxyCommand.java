package dev.vexteams;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.*;

/**
 * /vt <comando vexbot...>  (alias /vteam). Anche "/vexbot ..." dei non-op viene riscritto qui dal mixin.
 * Il comando viene validato (Guard) ed eseguito con permessi elevati SOLO se resta nel team del giocatore.
 */
public final class ProxyCommand {
    private ProxyCommand() {}
    public static final ThreadLocal<Boolean> INSIDE = ThreadLocal.withInitial(() -> false);

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        for (String lit : new String[] { "vt", "vteam" }) {
            d.register(Commands.literal(lit)
                    .then(Commands.argument("cmd", StringArgumentType.greedyString())
                            .suggests((ctx, b) -> suggest(ctx.getSource(), b.getRemaining(), b))
                            .executes(ctx -> run(ctx.getSource(), StringArgumentType.getString(ctx, "cmd")))));
        }
    }

    private static int run(CommandSourceStack src, String raw) throws CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        MinecraftServer s = src.getServer();
        boolean op = Compat.isOp(p);
        if (op) { exec(s, src, "vexbot " + raw); return 1; } // op: nessuna restrizione

        TeamStore.Entry e = TeamStore.ofOwner(p.getUUID());
        if (e == null) { Compat.msg(p, "§cDevi prima creare il tuo team (/vexteams setup)."); return 0; }

        List<String> tokens = new ArrayList<>(Arrays.asList(raw.trim().split("\\s+")));
        Guard.Result r = Guard.check(e.name, true, tokens);
        if (r.error() != null) { Compat.msg(p, "§c" + r.error()); return 0; }

        Set<String> before = new LinkedHashSet<>(VexBridge.allBots());
        if (r.spawnCount() > 0) {
            int cur = VexBridge.teamBots(e.name).size();
            if (cur + r.spawnCount() > Config.I.maxTeamBots) {
                Compat.msg(p, "§cLimite team: " + cur + "/" + Config.I.maxTeamBots + " bot. Non puoi aggiungerne " + r.spawnCount() + ".");
                return 0;
            }
        }
        exec(s, src, "vexbot " + String.join(" ", r.tokens()));
        if (r.spawnCount() > 0) Ticker.adoptNewBots(s, e.name, before);
        return 1;
    }

    static void exec(MinecraftServer s, CommandSourceStack src, String cmd) {
        INSIDE.set(true);
        try { s.getCommands().performPrefixedCommand(Compat.elevate(src), cmd); }
        finally { INSIDE.set(false); }
    }

    private static java.util.concurrent.CompletableFuture<Suggestions> suggest(CommandSourceStack src,
            String partial, com.mojang.brigadier.suggestion.SuggestionsBuilder b) {
        try {
            ServerPlayer p = src.getPlayerOrException();
            CommandDispatcher<CommandSourceStack> d = src.getServer().getCommands().getDispatcher();
            String full = "vexbot " + partial;
            ParseResults<CommandSourceStack> pr = d.parse(full, Compat.elevate(src));
            return d.getCompletionSuggestions(pr).thenApply(sug -> {
                var nb = b.createOffset(b.getStart());
                for (var x : sug.getList()) {
                    String applied = x.apply(full);
                    if (applied.startsWith("vexbot ")) nb.suggest(applied.substring(7));
                }
                return nb.build();
            });
        } catch (Exception e) { return b.buildFuture(); }
    }
}
