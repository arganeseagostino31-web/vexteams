package dev.vexteams;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** config/vexteams.json */
public final class Config {
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("vexteams.json"); }
    public static Config I = new Config();

    /** Massimo di bot per team per i NON-op. */
    public int maxTeamBots = 50;
    public boolean opsBypassCap = true;
    /** Se true anche gli op devono scegliere nome/colore al primo ingresso. */
    public boolean onboardingForOps = true;
    public int onboardingDelayTicks = 60;
    /** Attesa minima prima di aprire la GUI kit dopo la schermata team di Vexbot. */
    public int teamScreenDelayTicks = 120;
    /** Comando eseguito (con permessi elevati) per aprire la schermata team di Vexbot. */
    public String teamScreenCommand = "vexbot team";
    /** Applica il kit del team ai bot nuovi che entrano nel team. */
    public boolean autoApplyTeamKit = true;

    /**
     * Prime parole di /vexbot NON disponibili ai non-op (privilege escalation / grief globale).
     * Svuota la lista per concedere davvero TUTTO.
     */
    public List<String> nonOpDeniedRoots = new ArrayList<>(Arrays.asList(
            "when", "null", "raid", "settings", "movement", "ffa",
            "namepool", "names", "spawnarea", "kit", "paneltest"));

    public Kit kit = new Kit();

    public static final class Kit {
        public boolean enabled = true;
        /** TOOLS, WEAPONS, ARMOR, FOOD, BLOCKS, OTHER */
        public List<String> allowedCategories = new ArrayList<>(
                Arrays.asList("TOOLS", "WEAPONS", "ARMOR", "FOOD", "BLOCKS", "OTHER"));
        /** id esatti o con '*' iniziale/finale (es. "*_spawn_egg"). */
        public List<String> bannedItems = new ArrayList<>(Arrays.asList(
                "minecraft:bedrock", "minecraft:barrier", "minecraft:command_block",
                "minecraft:chain_command_block", "minecraft:repeating_command_block",
                "minecraft:command_block_minecart", "minecraft:structure_block",
                "minecraft:structure_void", "minecraft:jigsaw", "minecraft:debug_stick",
                "minecraft:light", "minecraft:spawner", "minecraft:trial_spawner",
                "minecraft:vault", "minecraft:reinforced_deepslate",
                "minecraft:end_portal_frame", "minecraft:test_block",
                "minecraft:test_instance_block", "*_spawn_egg"));
        /** Se non vuota funziona da whitelist: solo questi item. */
        public List<String> onlyItems = new ArrayList<>();
        public int maxTotalItems = 2304;
        public boolean opsBypass = true;
    }

    public static void load() {
        try {
            if (Files.exists(file())) I = GSON.fromJson(Files.readString(file()), Config.class);
            if (I == null) I = new Config();
        } catch (Exception e) { VexTeamsMod.LOG.error("[VexTeams] config illeggibile, uso default", e); I = new Config(); }
        save();
    }
    public static void save() {
        try { Files.writeString(file(), GSON.toJson(I)); } catch (Exception e) { VexTeamsMod.LOG.error("[VexTeams] save config", e); }
    }
}
