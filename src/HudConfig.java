package snowrain.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** All user settings, stored as config/ravenhud.json. Unknown or broken values fall back to defaults. */
public class HudConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("ravenhud.json");

	// Visibility and placement
	public boolean enabled = true;
	/** Top-left corner as a fraction of the screen size, so it survives resolution changes. */
	public double posX = 1.0;
	public double posY = 0.01;
	public float scale = 0.70f;
	/** Background opacity, 0-100. */
	public int backgroundOpacity = 70;
	public int maxRows = 21;
 public boolean nearbyOnly,teamOnly,compact;
 public int nearbyRange=64;
 public boolean showIcons=true;
 public boolean showGearAge=true;
 public boolean hideWithTab=true;
 public boolean autoFit=true;
 public int rosterVersion;
 public int refreshTicks=4;
 public transient boolean saveError;

	// Columns
	public boolean showClass = true;
	public boolean showLevel = true,tabLevels=true;
	public boolean showHp = true;
	public boolean showDist = true;
	public boolean showGear = true;

	// Filtering and sorting
	public SortMode sortMode = SortMode.LEVEL;
	public boolean showSelf = true;
	public boolean showTeammates = true;
	public boolean teammatesFirst = true;
	public boolean showEliminated = true;
	public boolean eliminatedLast = true;

	// Data sources
	/** Use vanilla scoreboard teams to decide who is a teammate. */
	public boolean teamDetection = true;
	/** Use the health the server sends for loaded player entities when no health objective exists. */
	public boolean entityHealth = true;
	/** Keep showing the last gear seen on a player after they move out of render distance. */
	public boolean keepLastSeenGear = true;
	public boolean rarityBackgrounds = true;
	/** Skip tab entries that are not real players (blank names, decorative filler lines). */
	public boolean hideFakeTabEntries = true;
	/** Equipment slots shown in the Gear column, in order: HEAD, CHEST, LEGS, FEET, MAINHAND, OFFHAND. */
	public List<String> gearSlots = new ArrayList<>(List.of("HEAD", "CHEST", "LEGS", "FEET", "MAINHAND", "OFFHAND"));

	/** Exact objective names to read level / health from. Empty = detect by keywords below. */
	public String levelObjective = "";
	public String healthObjective = "";
	public List<String> levelObjectiveKeywords = new ArrayList<>(List.of("level", "lvl", "lv"));
	public List<String> healthObjectiveKeywords = new ArrayList<>(List.of("health", "hp", "\u2764", "\u2665"));

	/** Regexes applied to a player's tab name, prefix and suffix (formatting removed). Group 1 = level. */
	public List<String> levelPatterns = new ArrayList<>(List.of(
			"(?i)\\b(?:lvl|lv|level)\\.?\\s*(\\d{1,4})\\b",
			"\\[(\\d{1,4})\\]",
			"\\((\\d{1,4})\\)",
			"(?i)\\b(\\d{1,4})\\s*(?:lvl|lv)\\b"));

	/** Regexes applied to chat messages. Group 1 = name of the eliminated player. */
	public List<String> eliminationPatterns = new ArrayList<>(List.of(
			"(?i)^(\\w{1,16}) (?:was|has been) eliminated\\b",
			"(?i)^ELIMINATED[:!]?\\s+(\\w{1,16})\\b"));

	public List<ClassDef> classes = defaultClasses();

	public static List<ClassDef> defaultClasses() {
		return new ArrayList<>(List.of(
				new ClassDef("Assassin", "#C07CF5", "assassin"),
				new ClassDef("Warrior", "#F0904A", "warrior"),
				new ClassDef("Hunter", "#5ADEA7", "hunter"),
				new ClassDef("Knight", "#7EC8F5", "knight"),
				new ClassDef("Sorcerer", "#9B8CFF", "sorcerer"),
				new ClassDef("Shaman", "#F2D04B", "shaman")));
	}

	/** Bumped on every save so parsers can rebuild their cached regexes. */
	public transient int revision;

	public static HudConfig load() {
		HudConfig cfg = null;
		if (Files.exists(FILE)) {
			try (Reader r = Files.newBufferedReader(FILE)) {
				cfg = GSON.fromJson(r, HudConfig.class);
			} catch (Exception e) {
				Roster.LOG.warn("RavenHUD: could not read {}, using defaults", FILE, e);
                try { Files.copy(FILE,FILE.resolveSibling("ravenhud-"+System.currentTimeMillis()+".bak")); }
                catch (java.io.IOException backup){Roster.LOG.warn("RavenHUD backup failed",backup);}
			}
		}
		if (cfg == null) cfg = new HudConfig();
		cfg.sanitize();

		return cfg;
	}

	public void save() {
		revision++;
		try {
			Files.createDirectories(FILE.getParent());
			Path tmp=Files.createTempFile(FILE.getParent(),"nic-roster-",".tmp");
			try (Writer w = Files.newBufferedWriter(tmp)) {
				GSON.toJson(this, w);
            }
            try {Files.move(tmp,FILE,java.nio.file.StandardCopyOption.ATOMIC_MOVE,java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
            catch(java.nio.file.AtomicMoveNotSupportedException unsupported){Files.move(tmp,FILE,java.nio.file.StandardCopyOption.REPLACE_EXISTING);}
            saveError=false;
		} catch (Exception e) {
			saveError=true;
            Roster.LOG.warn("RavenHUD: could not save {}", FILE, e);
		}
	}

	private void sanitize() {
		HudConfig d = new HudConfig();
		if (sortMode == null) sortMode = SortMode.LEVEL;
		if (gearSlots == null) gearSlots = d.gearSlots;
		if (levelPatterns == null) levelPatterns = d.levelPatterns;
		if (eliminationPatterns == null) eliminationPatterns = d.eliminationPatterns;
		if (levelObjectiveKeywords == null) levelObjectiveKeywords = d.levelObjectiveKeywords;
		if (healthObjectiveKeywords == null) healthObjectiveKeywords = d.healthObjectiveKeywords;
		if (levelObjective == null) levelObjective = "";
		if (healthObjective == null) healthObjective = "";
		if (classes == null || classes.isEmpty()) classes = defaultClasses();
		classes.removeIf(c -> c == null || c.name == null || c.name.isBlank());
		for (ClassDef c : classes) if (c.aliases == null) c.aliases = new ArrayList<>();
		if(classes.isEmpty())classes=defaultClasses();
        if(!Float.isFinite(scale))scale=d.scale;
        if(!Double.isFinite(posX))posX=d.posX;
        if(!Double.isFinite(posY))posY=d.posY;
        scale = Math.clamp(scale, 0.25f, 3f);
        nearbyRange=Math.clamp(nearbyRange,1,128);
        refreshTicks=Math.clamp(refreshTicks,2,20);
        var slots=new java.util.LinkedHashSet<String>();
        for(String slot:gearSlots)if(slot!=null){
            String key=slot.strip().toUpperCase(java.util.Locale.ROOT);
            if(d.gearSlots.contains(key))slots.add(key);
        }
        gearSlots=new ArrayList<>(slots);
		backgroundOpacity = Math.clamp(backgroundOpacity, 0, 100);
		if(rosterVersion==0&&maxRows==12)maxRows=21;
        rosterVersion=1;
        maxRows = Math.clamp(maxRows, 1, 21);
		posX = Math.clamp(posX, 0, 1);
		posY = Math.clamp(posY, 0, 1);
	}
}
