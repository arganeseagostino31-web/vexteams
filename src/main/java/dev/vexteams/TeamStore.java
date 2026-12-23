package dev.vexteams;

import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Persistenza dei team creati dai giocatori: config/vexteams-teams.json */
public final class TeamStore {
    public static final class Entry {
        public String name;
        public String ownerUuid;
        public String ownerName;
        public boolean ownerOp;
        public String colour;
        public Map<String, Integer> kit = new LinkedHashMap<>();
    }
    private static Map<String, Entry> BY_OWNER = new LinkedHashMap<>();

    static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("vexteams-teams.json"); }

    public static synchronized void load() {
        try {
            if (Files.exists(file())) {
                Map<String, Entry> m = Config.GSON.fromJson(Files.readString(file()),
                        new TypeToken<LinkedHashMap<String, Entry>>() {}.getType());
                if (m != null) BY_OWNER = m;
            }
        } catch (Exception e) { VexTeamsMod.LOG.error("[VexTeams] teams illeggibili", e); }
    }
    public static synchronized void save() {
        try { Files.writeString(file(), Config.GSON.toJson(BY_OWNER)); } catch (Exception e) { VexTeamsMod.LOG.error("[VexTeams] save teams", e); }
    }
    public static synchronized Entry ofOwner(UUID u) { return BY_OWNER.get(u.toString()); }
    public static synchronized Entry byTeamName(String n) {
        for (Entry e : BY_OWNER.values()) if (e.name.equalsIgnoreCase(n)) return e;
        return null;
    }
    public static synchronized List<Entry> all() { return new ArrayList<>(BY_OWNER.values()); }
    public static synchronized void put(Entry e) { BY_OWNER.put(e.ownerUuid, e); save(); }
    public static synchronized void remove(UUID u) { BY_OWNER.remove(u.toString()); save(); }
}
