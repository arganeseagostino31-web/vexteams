package dev.vexteams;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/** /vexteams ... : comandi giocatore (setup, kit) e admin (op). */
public final class AdminCommands {
    private AdminCommands() {}

    private static boolean admin(CommandSourceStack s) {
        ServerPlayer p = s.getPlayer();
        return p == null || Compat.isOp(p);
    }
    private static int ok(CommandSourceStack s, String m) { s.sendSuccess(() -> Component.literal(m), false); return 1; }

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("vexteams")
            .then(Commands.literal("setup").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                if (TeamStore.ofOwner(p.getUUID()) != null) return ok(c.getSource(), "§cHai gia' un team.");
                Onboarding.start(p); return 1;
            }))
            .then(Commands.literal("kit").executes(c -> {
                ServerPlayer p = c.getSource().getPlayerOrException();
                TeamStore.Entry e = TeamStore.ofOwner(p.getUUID());
                if (e == null) return ok(c.getSource(), "§cCrea prima il tuo team (/vexteams setup).");
                KitMenu.open(p, e.name); return 1;
            }))
            .then(Commands.literal("reload").requires(AdminCommands::admin).executes(c -> {
                Config.load(); return ok(c.getSource(), "§aConfig ricaricata.");
            }))
            .then(Commands.literal("cap").requires(AdminCommands::admin)
                .then(Commands.argument("n", IntegerArgumentType.integer(1, 1000)).executes(c -> {
                    Config.I.maxTeamBots = IntegerArgumentType.getInteger(c, "n"); Config.save();
                    return ok(c.getSource(), "§aTetto bot per team (non-op): " + Config.I.maxTeamBots);
                })))
            .then(Commands.literal("reset").requires(AdminCommands::admin)
                .then(Commands.argument("team", StringArgumentType.word())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(TeamStore.all().stream().map(e -> e.name).toList(), b))
                    .executes(c -> {
                        TeamStore.Entry e = TeamStore.byTeamName(StringArgumentType.getString(c, "team"));
                        if (e == null) return ok(c.getSource(), "§cTeam sconosciuto.");
                        TeamStore.remove(java.util.UUID.fromString(e.ownerUuid));
                        try { VexBridge.deleteTeam(e.name); } catch (Exception ignored) {}
                        return ok(c.getSource(), "§aTeam " + e.name + " rimosso: il proprietario rifara' l'onboarding al prossimo ingresso.");
                    })))
            .then(Commands.literal("kitadmin").requires(AdminCommands::admin)
                .then(Commands.literal("info").executes(c -> {
                    Config.Kit k = Config.I.kit;
                    return ok(c.getSource(), "§6Kit: abilitato=" + k.enabled + " categorie=" + k.allowedCategories
                            + " vietati=" + k.bannedItems.size() + " whitelist=" + k.onlyItems.size() + " maxTotale=" + k.maxTotalItems);
                }))
                .then(Commands.literal("enabled").then(Commands.argument("v", com.mojang.brigadier.arguments.BoolArgumentType.bool()).executes(c -> {
                    Config.I.kit.enabled = com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "v"); Config.save();
                    return ok(c.getSource(), "§aScelta kit abilitata: " + Config.I.kit.enabled);
                })))
                .then(Commands.literal("category")
                    .then(Commands.argument("cat", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(java.util.Arrays.stream(KitPolicy.Cat.values()).map(Enum::name).toList(), b))
                        .then(Commands.literal("allow").executes(c -> cat(c.getSource(), StringArgumentType.getString(c, "cat"), true)))
                        .then(Commands.literal("deny").executes(c -> cat(c.getSource(), StringArgumentType.getString(c, "cat"), false)))))
                .then(Commands.literal("ban").then(Commands.argument("item", StringArgumentType.word())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(KitPolicy.index().keySet(), b))
                    .executes(c -> {
                        String id = StringArgumentType.getString(c, "item");
                        if (!Config.I.kit.bannedItems.contains(id)) Config.I.kit.bannedItems.add(id);
                        Config.save(); return ok(c.getSource(), "§aVietato: " + id);
                    })))
                .then(Commands.literal("unban").then(Commands.argument("item", StringArgumentType.word())
                    .suggests((c, b) -> SharedSuggestionProvider.suggest(Config.I.kit.bannedItems, b))
                    .executes(c -> {
                        Config.I.kit.bannedItems.remove(StringArgumentType.getString(c, "item"));
                        Config.save(); return ok(c.getSource(), "§aRimosso dai vietati.");
                    })))
                .then(Commands.literal("only")
                    .then(Commands.literal("add").then(Commands.argument("item", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(KitPolicy.index().keySet(), b))
                        .executes(c -> { Config.I.kit.onlyItems.add(StringArgumentType.getString(c, "item")); Config.save(); return ok(c.getSource(), "§aAggiunto alla whitelist."); })))
                    .then(Commands.literal("clear").executes(c -> { Config.I.kit.onlyItems.clear(); Config.save(); return ok(c.getSource(), "§aWhitelist svuotata (tutto cio' che non e' vietato e' permesso)."); })))
                .then(Commands.literal("maxitems").then(Commands.argument("n", IntegerArgumentType.integer(1, 100000)).executes(c -> {
                    Config.I.kit.maxTotalItems = IntegerArgumentType.getInteger(c, "n"); Config.save();
                    return ok(c.getSource(), "§aMax oggetti totali: " + Config.I.kit.maxTotalItems);
                })))));
    }

    private static int cat(CommandSourceStack s, String cat, boolean allow) {
        String c = cat.toUpperCase();
        try { KitPolicy.Cat.valueOf(c); } catch (IllegalArgumentException e) { return ok(s, "§cCategoria sconosciuta."); }
        if (allow) { if (!Config.I.kit.allowedCategories.contains(c)) Config.I.kit.allowedCategories.add(c); }
        else Config.I.kit.allowedCategories.remove(c);
        Config.save();
        return ok(s, "§aCategorie consentite: " + Config.I.kit.allowedCategories);
    }
}
