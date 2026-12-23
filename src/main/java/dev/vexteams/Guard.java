package dev.vexteams;

import java.util.*;

/** Valida e riscrive un comando /vexbot di un non-op: tutto resta dentro il suo team. */
public final class Guard {
    private Guard() {}
    public record Result(String error, List<String> tokens, int spawnCount) {}

    private static final Set<String> TEAM_GLOBAL = Set.of("create", "delete", "deleteall", "list");

    public static Result check(String team, boolean owner, List<String> t) {
        if (t.isEmpty()) return new Result("Uso: /vexbot <comando>", t, 0);
        String root = t.get(0).toLowerCase();
        if (Config.I.nonOpDeniedRoots.stream().anyMatch(d -> d.equalsIgnoreCase(root)))
            return new Result("Il comando '" + root + "' e' riservato agli admin.", t, 0);

        Set<String> own = new HashSet<>();
        for (String b : VexBridge.teamBots(team)) own.add(b.toLowerCase());
        Set<String> foreign = new HashSet<>();
        for (String b : VexBridge.allBots()) if (!own.contains(b.toLowerCase())) foreign.add(b.toLowerCase());

        List<String> out = new ArrayList<>(t);
        if (root.equals("team")) {
            if (t.size() == 1) { out.add(team); return new Result(null, out, 0); }
            String sub = t.get(1).toLowerCase();
            if (TEAM_GLOBAL.contains(sub)) return new Result("Puoi gestire solo il tuo team (" + team + ").", t, 0);
            if (!t.get(1).equalsIgnoreCase(team)) return new Result("Puoi gestire solo il tuo team (" + team + ").", t, 0);
            if (t.size() > 2 && t.get(2).equalsIgnoreCase("members"))
                for (int i = 3; i < t.size(); i++)
                    if (foreign.contains(t.get(i).toLowerCase())) return new Result("Il bot '" + t.get(i) + "' non e' nel tuo team.", t, 0);
            return new Result(null, out, 0);
        }
        for (int i = 1; i < t.size(); i++) {
            String x = t.get(i).toLowerCase();
            if (x.equals("all") || x.equals("*") || x.startsWith("@"))
                return new Result("Selettori globali non consentiti: usa 'team " + team + " ...' o nomi dei tuoi bot.", t, 0);
            if (foreign.contains(x)) return new Result("Il bot '" + t.get(i) + "' non e' nel tuo team.", t, 0);
        }
        int add = 0;
        if (root.equals("spawn")) add = 1;
        else if (root.equals("massspawn") || root.equals("mass_spawn")) {
            add = 1;
            for (int i = 1; i < t.size(); i++) { try { add = Integer.parseInt(t.get(i)); break; } catch (NumberFormatException ignored) {} }
        }
        return new Result(null, out, add);
    }
}
