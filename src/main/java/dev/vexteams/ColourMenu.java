package dev.vexteams;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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

/** Scelta del colore del team (3 righe, 16 colori). */
public final class ColourMenu extends ChestMenu {
    static final String[] KEY = { "white", "yellow", "gold", "red", "dark_red", "light_purple", "dark_purple", "blue",
            "dark_blue", "aqua", "dark_aqua", "green", "dark_green", "gray", "dark_gray", "black" };
    static final String[] LABEL = { "Bianco", "Giallo", "Arancione", "Rosso", "Rosso scuro", "Rosa", "Viola", "Azzurro",
            "Blu", "Acqua", "Turchese", "Verde", "Verde scuro", "Grigio", "Grigio scuro", "Nero" };
    static final Item[] ICON = { Items.WHITE_WOOL, Items.YELLOW_WOOL, Items.ORANGE_WOOL, Items.RED_WOOL,
            Items.RED_TERRACOTTA, Items.PINK_WOOL, Items.PURPLE_WOOL, Items.LIGHT_BLUE_WOOL, Items.BLUE_WOOL,
            Items.CYAN_WOOL, Items.CYAN_TERRACOTTA, Items.LIME_WOOL, Items.GREEN_WOOL, Items.LIGHT_GRAY_WOOL,
            Items.GRAY_WOOL, Items.BLACK_WOOL };

    private final ServerPlayer owner;
    private boolean chosen;

    private ColourMenu(int id, Inventory inv, SimpleContainer box, ServerPlayer owner) {
        super(MenuType.GENERIC_9x3, id, inv, box, 3);
        this.owner = owner;
        for (int i = 0; i < 16; i++) {
            ItemStack st = new ItemStack(ICON[i]);
            st.set(DataComponents.CUSTOM_NAME, Component.literal("§f" + LABEL[i]).withStyle(s -> s.withItalic(false)));
            box.setItem(i < 8 ? 1 + i : 10 + (i - 8), st);
        }
    }

    public static void open(ServerPlayer p) {
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new ColourMenu(id, inv, new SimpleContainer(27), p),
                Component.literal("Scegli il colore del team")));
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        int i = -1;
        if (slot >= 1 && slot <= 8) i = slot - 1;
        else if (slot >= 10 && slot <= 17) i = 8 + (slot - 10);
        if (i < 0 || chosen) return;
        chosen = true;
        owner.closeContainer();
        Onboarding.colourChosen(owner, KEY[i]);
    }

    @Override public ItemStack quickMoveStack(Player p, int i) { return ItemStack.EMPTY; }
    @Override public boolean stillValid(Player p) { return true; }
}
