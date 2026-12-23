package dev.vexteams;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

import java.util.*;

/** Regole admin sui kit + pianificazione degli slot. */
public final class KitPolicy {
    private KitPolicy() {}

    public enum Cat { TOOLS, WEAPONS, ARMOR, FOOD, BLOCKS, OTHER }

    private static Map<String, Item> INDEX;
    public static synchronized Map<String, Item> index() {
        if (INDEX == null) {
            TreeMap<String, Item> m = new TreeMap<>();
            for (Item it : BuiltInRegistries.ITEM) {
                if (it == Items.AIR) continue;
                m.put(BuiltInRegistries.ITEM.getKey(it).toString(), it);
            }
            INDEX = m;
        }
        return INDEX;
    }

    public static Cat category(String id, Item it) {
        String p = id.substring(id.indexOf(':') + 1);
        if (p.endsWith("_sword") || p.equals("bow") || p.equals("crossbow") || p.equals("trident")
                || p.equals("mace") || p.endsWith("_spear") || p.equals("arrow") || p.endsWith("_arrow")
                || p.equals("shield") || p.equals("wind_charge") || p.equals("fire_charge")) return Cat.WEAPONS;
        if (p.endsWith("_axe") || p.endsWith("_pickaxe") || p.endsWith("_shovel") || p.endsWith("_hoe")
                || p.equals("shears") || p.equals("flint_and_steel") || p.equals("fishing_rod")
                || p.endsWith("_bucket") || p.equals("bucket") || p.equals("spyglass")) return Cat.TOOLS;
        Equippable eq = it.components().get(DataComponents.EQUIPPABLE);
        if (eq != null && eq.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) return Cat.ARMOR;
        if (it.components().has(DataComponents.WEAPON)) return Cat.WEAPONS;
        if (it.components().has(DataComponents.TOOL)) return Cat.TOOLS;
        if (it.components().has(DataComponents.FOOD)) return Cat.FOOD;
        if (it instanceof BlockItem) return Cat.BLOCKS;
        return Cat.OTHER;
    }

    private static boolean match(String pat, String id) {
        if (pat.startsWith("*")) return id.endsWith(pat.substring(1));
        if (pat.endsWith("*")) return id.startsWith(pat.substring(0, pat.length() - 1));
        return id.equals(pat);
    }

    public static boolean allowed(String id, Item it, boolean bypass) {
        Config.Kit k = Config.I.kit;
        if (bypass && k.opsBypass) return true;
        for (String b : k.bannedItems) if (match(b, id)) return false;
        if (!k.onlyItems.isEmpty()) {
            boolean ok = false;
            for (String o : k.onlyItems) if (match(o, id)) { ok = true; break; }
            if (!ok) return false;
        }
        return k.allowedCategories.contains(category(id, it).name());
    }

    /** Distribuisce i pick negli slot (0-35 inventario, 36-39 armatura, 40 offhand). null = non entra. */
    public static ItemStack[] plan(Map<String, Integer> picks, int size) {
        ItemStack[] out = new ItemStack[size];
        Arrays.fill(out, ItemStack.EMPTY);
        int next = 0;
        for (Map.Entry<String, Integer> e : picks.entrySet()) {
            Item it = index().get(e.getKey());
            if (it == null) continue;
            int left = e.getValue();
            int max = Math.max(1, new ItemStack(it).getMaxStackSize());
            while (left > 0) {
                int n = Math.min(max, left);
                left -= n;
                ItemStack st = new ItemStack(it, n);
                int slot = -1;
                Equippable eq = st.get(DataComponents.EQUIPPABLE);
                if (eq != null && eq.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                    int a = switch (eq.slot()) { case FEET -> 36; case LEGS -> 37; case CHEST -> 38; case HEAD -> 39; default -> -1; };
                    if (a >= 0 && a < size && out[a].isEmpty()) slot = a;
                }
                if (slot < 0) {
                    while (next < 36 && !out[next].isEmpty()) next++;
                    if (next < 36) slot = next++;
                    else if (size > 40 && out[40].isEmpty()) slot = 40;
                    else return null;
                }
                out[slot] = st;
            }
        }
        return out;
    }

    /** null = ok, altrimenti messaggio d'errore. */
    public static String check(Map<String, Integer> picks, boolean bypass) {
        if (!Config.I.kit.enabled && !bypass) return "La scelta del kit e' disabilitata dagli admin.";
        long total = 0;
        for (Map.Entry<String, Integer> e : picks.entrySet()) {
            Item it = index().get(e.getKey());
            if (it == null || !allowed(e.getKey(), it, bypass)) return "Item non consentito: " + e.getKey();
            total += e.getValue();
        }
        if (!(bypass && Config.I.kit.opsBypass) && total > Config.I.kit.maxTotalItems)
            return "Troppi oggetti (max " + Config.I.kit.maxTotalItems + ").";
        if (plan(picks, VexBridge.kitSize()) == null) return "Il kit non entra nell'inventario.";
        return null;
    }
}
