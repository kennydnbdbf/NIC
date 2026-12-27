package dev.targethealth.client.boss;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** Remembered miniboss places, one list for both dungeons, saved as readable JSON. */
final class BossSpots {
    static final String RUINS = "Outer Ruins", CRYPT = "Raven's Crypt";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    static final class Spot {
        String map, name;
        double x, y, z;
        boolean portal;
        boolean named; // false while the name is only a guess from the portal's look
        transient boolean seen; // found again in the current match
        transient boolean fixed; // built in, see Bosses
    }

    private final Path file;
    final List<Spot> all = new ArrayList<>();

    BossSpots(Path file) throws IOException {
        this.file = file;
        load();
        // Older sightings of a built-in place are the same marker
        all.removeIf(s -> fixedAt(s.map, s.name, s.portal, s.x, s.z) != null);
        for (Bosses.Place p : Bosses.FIXED) {
            Spot s = new Spot();
            s.map = p.map(); s.name = p.name(); s.x = p.x(); s.y = p.y(); s.z = p.z(); s.portal = p.portal();
            s.named = s.fixed = true;
            all.add(s);
        }
    }

    private static Bosses.Place fixedAt(String map, String name, boolean portal, double x, double z) {
        for (Bosses.Place p : Bosses.FIXED) if (Bosses.covers(p, map, name, portal, x, z)) return p;
        return null;
    }

    private void load() throws IOException {
        if (!Files.exists(file)) return;
        try {
            List<Spot> saved = GSON.fromJson(Files.readString(file), new TypeToken<List<Spot>>() { }.getType());
            if (saved != null) for (Spot s : saved) if (s != null && s.map != null && s.name != null && !s.name.equals("Oculus")) all.add(s); // it wanders, older versions saved every sighting
        } catch (com.google.gson.JsonParseException | IOException e) {
            Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    List<Spot> on(String map) {
        return all.stream().filter(s -> s.map.equals(map)).toList();
    }

    /** Adds a place, or refreshes the one already there. Returns true if something worth saving changed. */
    boolean record(String map, String name, boolean portal, boolean named, double x, double y, double z) {
        Bosses.Place place = fixedAt(map, name, portal, x, z);
        if (place != null) {
            for (Spot o : all) if (o.fixed && o.map.equals(map) && o.name.equals(place.name()) && o.x == place.x() && o.z == place.z()) o.seen = true;
            return false;
        }
        Spot s = null;
        for (Spot o : all) {
            boolean same = o.map.equals(map) && o.portal == portal && (portal || o.name.equals(name));
            if (same && Math.hypot(o.x - x, o.z - z) <= (portal ? 8 : 24)) { s = o; break; }
        }
        if (s != null) {
            s.seen = true;
            if (!named || (s.named && s.name.equals(name))) return false;
            s.name = name;
            s.named = true;
            return true;
        }
        s = new Spot();
        s.map = map; s.name = name; s.portal = portal; s.named = named;
        s.x = Math.round(x * 10) / 10.0; s.y = Math.round(y * 10) / 10.0; s.z = Math.round(z * 10) / 10.0;
        s.seen = true;
        all.add(s);
        return true;
    }

    Spot nearest(String map, double x, double z, double range) {
        Spot best = null;
        for (Spot s : on(map)) {
            if (s.fixed) continue;
            double d = Math.hypot(s.x - x, s.z - z);
            if (d <= range) { best = s; range = d; }
        }
        return best;
    }

    void newMatch() {
        for (Spot s : all) s.seen = false;
    }

    void save() throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, GSON.toJson(all.stream().filter(s -> !s.fixed).toList()));
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Which dungeon a minimap tile glyph belongs to; "" for hub or tutorial tiles, null if it is not a tile. */
    static String mapOf(char c) {
        if (c >= '\uE110' && c <= '\uE115') return CRYPT;
        if (c >= '\uF25D' && c <= '\uF262') return RUINS;
        if (c >= '\uE120' && c <= '\uE12B') return "";
        return null;
    }

    /** Marker name for a Ravengard item model, or null if it is not a miniboss. */
    static String nameOf(String model) {
        if (model.startsWith("item/gameplay/portals/miniboss/")) {
            if (model.endsWith("goblin")) return "Goblin boss portal";
            if (model.endsWith("wraith")) return "Wraith boss portal";
            if (model.endsWith("fire")) return "Fire boss portal";
            return "Boss portal";
        }
        if (!model.startsWith("entity/")) return null;
        return switch (model.split("/", 3)[1]) {
            case "hobgoblin" -> "Hobgoblin";
            case "killer_plant" -> "Killer Plant";
            case "bandit_axe", "bandit_mage", "bandit_shield" -> "Bandits";
            case "goblin_larry" -> "Larry";
            case "guardian" -> "Guardian";
            case "iron_core" -> "Iron Core";
            case "priest" -> "Priest";
            case "jailer" -> "Jailer";
            case "book_keeper" -> "Bookkeeper";
            case "goblin_demon" -> "Goblin Demon";
            default -> null;
        };
    }

    // The server's map shader draws one block as one map pixel with world 0,0 in the middle.

    /** GUI position on the full (Tab) map. */
    static double[] onFullMap(double x, double z, int guiW, int guiH) {
        double scale = fullMapScale(guiW, guiH);
        return new double[] {guiW / 2 + x * scale, guiH / 2 + z * scale};
    }

    static double fullMapScale(int guiW, int guiH) {
        return Math.min(guiW, guiH) / 540.0;
    }

    /** GUI position on the corner minimap; third value is 1 when the spot is off it and pinned to the edge. */
    static double[] onMinimap(double x, double z, double selfX, double selfZ, int guiW) {
        double dx = x - selfX, dz = z - selfZ, half = 63;
        double over = Math.max(Math.abs(dx), Math.abs(dz)) / half;
        if (over > 1) { dx /= over; dz /= over; }
        return new double[] {guiW - 84 + dx, 84 + dz, over > 1 ? 1 : 0};
    }
}
