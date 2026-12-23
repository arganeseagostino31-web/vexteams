package dev.vexteams;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.*;

/** GUI 6 righe: categorie in alto, 36 item per pagina, barra comandi in basso. */
public final class KitMenu extends ChestMenu {
    private static final KitPolicy.Cat[] CATS = KitPolicy.Cat.values();
    private static final Item[] CAT_ICON = { Items.IRON_PICKAXE, Items.IRON_SWORD, Items.IRON_CHESTPLATE,
            Items.COOKED_BEEF, Items.GRASS_BLOCK, Items.ENDER_PEARL };
    private static final String[] CAT_NAME = { "Utensili", "Armi", "Armature", "Cibo", "Blocchi", "Altro" };

    private final ServerPlayer owner;
    private final String team;
    private final boolean bypass;
    private final Container box;
    private final Map<String, Integer> picks;
    private int cat = 0, page = 0;
    private List<String> ids = new ArrayList<>();

    private KitMenu(int syncId, Inventory inv, Container box, ServerPlayer owner, String team) {
        super(MenuType.GENERIC_9x6, syncId, inv, box, 6);
        this.box = box; this.owner = owner; this.team = team;
        this.bypass = Compat.isOp(owner);
        TeamStore.Entry e = TeamStore.byTeamName(team);
        this.picks = new LinkedHashMap<>(e != null ? e.kit : Map.of());
        refilter(); render();
    }

    public static void open(ServerPlayer p, String team) {
        if (!Config.I.kit.enabled && !Compat.isOp(p)) { Compat.msg(p, "§cLa scelta del kit e' disabilitata dagli admin."); return; }
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new KitMenu(id, inv, new SimpleContainer(54), p, team),
                Component.literal("Kit del team " + team)));
    }

    private void refilter() {
        ids = new ArrayList<>();
        for (Map.Entry<String, Item> e : KitPolicy.index().entrySet())
            if (KitPolicy.category(e.getKey(), e.getValue()) == CATS[cat] && KitPolicy.allowed(e.getKey(), e.getValue(), bypass))
                ids.add(e.getKey());
        page = Math.min(page, Math.max(0, (ids.size() - 1) / 36));
    }

    private static Component plain(String s) { return Component.literal(s).withStyle(x -> x.withItalic(false)); }
    private static ItemStack named(ItemStack st, String name, String... lore) {
        st.set(DataComponents.CUSTOM_NAME, plain(name));
        if (lore.length > 0) st.set(DataComponents.LORE, new ItemLore(Arrays.stream(lore).map(KitMenu::plain).toList()));
        return st;
    }

    private void render() {
        box.clearContent();
        for (int i = 0; i < CATS.length; i++) {
            ItemStack st = named(new ItemStack(CAT_ICON[i]), (i == cat ? "§a▶ " : "§f") + CAT_NAME[i]);
            box.setItem(i, st);
        }
        int base = page * 36;
        for (int i = 0; i < 36 && base + i < ids.size(); i++) {
            String id = ids.get(base + i);
            ItemStack st = new ItemStack(KitPolicy.index().get(id));
            int have = picks.getOrDefault(id, 0);
            st.set(DataComponents.LORE, new ItemLore(List.of(
                    plain("§7Nel kit: §f" + have),
                    plain("§eClick sx: +1  §7|  Shift+sx: +stack"),
                    plain("§eClick dx: -1  §7|  Shift+dx: rimuovi"))));
            box.setItem(9 + i, st);
        }
        int total = picks.values().stream().mapToInt(Integer::intValue).sum();
        int pages = Math.max(1, (ids.size() + 35) / 36);
        box.setItem(45, named(new ItemStack(Items.ARROW), "§ePagina precedente"));
        box.setItem(46, named(new ItemStack(Items.PAPER), "§fPagina " + (page + 1) + "/" + pages));
        box.setItem(47, named(new ItemStack(Items.ARROW), "§ePagina successiva"));
        box.setItem(49, named(new ItemStack(Items.CHEST), "§bKit attuale",
                "§7Tipi diversi: §f" + picks.size(), "§7Oggetti totali: §f" + total + "§7/" + Config.I.kit.maxTotalItems));
        box.setItem(51, named(new ItemStack(Items.BARRIER), "§cSvuota kit"));
        box.setItem(53, named(new ItemStack(Items.EMERALD), "§aConferma kit"));
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (slot < 0 || slot >= 54) return;
        boolean shift = type == ClickType.QUICK_MOVE;
        if (slot < CATS.length) { cat = slot; page = 0; refilter(); }
        else if (slot >= 9 && slot <= 44) {
            int idx = page * 36 + (slot - 9);
            if (idx < ids.size()) edit(ids.get(idx), button, shift);
        }
        else if (slot == 45 && page > 0) page--;
        else if (slot == 47 && (page + 1) * 36 < ids.size()) page++;
        else if (slot == 51) picks.clear();
        else if (slot == 53) { confirm(); return; }
        render(); broadcastChanges();
    }

    private void edit(String id, int button, boolean shift) {
        Item it = KitPolicy.index().get(id);
        int cur = picks.getOrDefault(id, 0);
        int stack = Math.max(1, new ItemStack(it).getMaxStackSize());
        int next = button == 0 ? cur + (shift ? stack : 1) : (shift ? 0 : cur - 1);
        next = Math.max(0, next);
        Map<String, Integer> test = new LinkedHashMap<>(picks);
        if (next == 0) test.remove(id); else test.put(id, next);
        String err = KitPolicy.check(test, bypass);
        if (err != null && next > cur) { owner.displayClientMessage(Component.literal("§c" + err), true); return; }
        picks.clear(); picks.putAll(test);
    }

    private void confirm() {
        String err = KitPolicy.check(picks, bypass);
        if (err != null) { owner.displayClientMessage(Component.literal("§c" + err), true); return; }
        TeamStore.Entry e = TeamStore.byTeamName(team);
        if (e != null) { e.kit = new LinkedHashMap<>(picks); TeamStore.put(e); }
        Ticker.resetKitted(team);
        int n = Ticker.applyKitToTeam(owner.level().getServer(), team);
        owner.closeContainer();
        Compat.msg(owner, "§aKit salvato per il team §f" + team + "§a. Applicato a " + n + " bot.");
    }

    @Override public ItemStack quickMoveStack(Player p, int i) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player p) { return true; }
}
