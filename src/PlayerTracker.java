package snowrain.ui;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Builds the player list from data the server already sends to every client: the tab list, scoreboard teams
 * and objectives, and player entities within render distance. Nothing is guessed: missing data stays null.
 */
public class PlayerTracker {
	private static final Pattern VALID_NAME = Pattern.compile("^[A-Za-z0-9_]{1,16}$");

	private final HudConfig cfg;
	final TextParser parser = new TextParser();
	private final Map<UUID, TrackedPlayer> players = new LinkedHashMap<>();
	private final Set<String> eliminatedByChat = new HashSet<>();
	private ClientLevel lastLevel;
	private List<TrackedPlayer> sorted = List.of();
	private int aliveCount;
    private List<EquipmentSlot> slots=List.of();
    private List<String> slotNames=List.of();
    private final Map<String,Pattern> keywords=new java.util.HashMap<>();
    private boolean warned;
    public void clear(){
        players.clear();eliminatedByChat.clear();sorted=List.of();lastLevel=null;aliveCount=0;
    }
    private void refreshSlots(){
        if(slotNames.equals(cfg.gearSlots))return;
        slotNames=List.copyOf(cfg.gearSlots);
        slots=slotNames.stream().map(EquipmentSlot::valueOf).toList();
        for(var p:players.values())p.gear=new ItemStack[0];
    }

	public PlayerTracker(HudConfig cfg) {
		this.cfg = cfg;
	}

	public List<TrackedPlayer> visiblePlayers() {
		return sorted;
	}

	public int aliveCount() {
		return aliveCount;
	}

	public boolean isEmpty() {
		return players.isEmpty();
	}

	public void onChat(Component message) {
		try {
			String text = ChatFormatting.stripFormatting(message.getString());
			if (text == null) return;
			String name = parser.findElimination(cfg, text.trim());
			if (name != null) eliminatedByChat.add(name);
		} catch (RuntimeException ignored) {
			// A strange message must never break the HUD.
		}
	}

	public void tick(Minecraft mc) {
		ClientPacketListener conn = mc.getConnection();
		if (conn == null || mc.level == null || mc.player == null) {
			players.clear();
			eliminatedByChat.clear();
			sorted = List.of();
			aliveCount = 0;
			lastLevel = null;
			return;
		}
		if (mc.level != lastLevel) {
			// New world or game: elimination messages from the previous one no longer apply.
			clear();lastLevel = mc.level;
			eliminatedByChat.clear();
		}

		refreshSlots();
		Scoreboard board = mc.level.getScoreboard();
		Objective levelObj = findObjective(board, cfg.levelObjective, cfg.levelObjectiveKeywords);
		Objective healthObj = findObjective(board, cfg.healthObjective, cfg.healthObjectiveKeywords);
		if (healthObj == levelObj) healthObj = null;

		PlayerInfo selfInfo = conn.getPlayerInfo(mc.player.getUUID());
		PlayerTeam selfTeam = selfInfo != null ? selfInfo.getTeam() : mc.player.getTeam();

		Set<UUID> seen = new HashSet<>();
		for (PlayerInfo info : conn.getListedOnlinePlayers()) {
			try {
				update(mc, info, board, levelObj, healthObj, selfTeam, seen);
			} catch (RuntimeException ignored) {
				if(!warned){warned=true;Roster.LOG.warn("Skipped an invalid player entry",ignored);}
			}
		}
		// Players no longer in the tab list have left.
		players.keySet().retainAll(seen);
		rebuildView();
	}

	private void update(Minecraft mc, PlayerInfo info, Scoreboard board, Objective levelObj, Objective healthObj,
			PlayerTeam selfTeam, Set<UUID> seen) {
		UUID id = info.getProfile().id();
		String name = info.getProfile().name();
		if (id == null || name == null) return;
		boolean isSelf = id.equals(mc.player.getUUID());
		if (cfg.hideFakeTabEntries && !isSelf && (!VALID_NAME.matcher(name).matches() || id.version() == 2)) return;

		seen.add(id);
		TrackedPlayer p = players.computeIfAbsent(id, u -> new TrackedPlayer(u, name));
		p.name = name;
		p.self = isSelf;

		PlayerTeam team = info.getTeam();
		p.teammate = !isSelf && cfg.teamDetection && selfTeam != null && team != null
				&& selfTeam.getName().equals(team.getName());

		// Text the server shows for this player, with the name itself removed.
		StringBuilder text = new StringBuilder();
		Component tabName = info.getTabListDisplayName();
		if (tabName != null) text.append(tabName.getString()).append(' ');
		if (team != null) {
			text.append(team.getPlayerPrefix().getString()).append(' ');
			text.append(team.getPlayerSuffix().getString());
		}
		String clean = TextParser.withoutName(ChatFormatting.stripFormatting(text.toString()), name);

		var cls = parser.findClass(cfg, clean);
		p.playerClass = cls;

		Integer level = scoreOf(board, levelObj, name);
		if (level == null) level = parser.findLevel(cfg, clean);
		p.level = remember(id,level);

		Player entity = mc.level.getPlayerByUUID(id);
		boolean loaded = entity != null && !entity.isRemoved();

		Integer hp = scoreOf(board, healthObj, name);
		if (hp == null && loaded && cfg.entityHealth) {
			float h = entity.getHealth() + entity.getAbsorptionAmount();
			if (h > 0) hp = (int) Math.ceil(h);
		}
		p.health = hp;

		p.distance = loaded && !isSelf ? mc.player.distanceTo(entity) : null;

		boolean spectator = info.getGameMode() == GameType.SPECTATOR;
		p.eliminated = spectator || eliminatedByChat.contains(name.toLowerCase(Locale.ROOT));

		if(cfg.showGear)updateGear(p, loaded ? entity : null);
        else if(p.gear.length!=0){p.gear=new ItemStack[0];p.gearTiers=new GearTier[0];}
	}

	private void updateGear(TrackedPlayer p, Player entity) {
		p.cachedGear=entity==null&&cfg.keepLastSeenGear;
		if (p.gear.length != slots.size()) {
			p.gear = new ItemStack[slots.size()];
			p.gearTiers = new GearTier[slots.size()];
			java.util.Arrays.fill(p.gear, ItemStack.EMPTY);
		}
		if (entity == null) {
			if (!cfg.keepLastSeenGear) {
				java.util.Arrays.fill(p.gear, ItemStack.EMPTY);
				java.util.Arrays.fill(p.gearTiers, null);
			}
			return;
		}
		for (int i = 0; i < slots.size(); i++) {
			ItemStack stack = entity.getItemBySlot(slots.get(i));
			if (!ItemStack.matches(stack, p.gear[i])) {
				p.gear[i] = stack.copy();
				p.gearTiers[i] = GearReader.tierOf(stack);
			}
		}
	}

	private Pattern keywordsCache(String key){
        return keywords.computeIfAbsent(key,k->Pattern.compile("(?<![a-z])"+Pattern.quote(k)+"(?![a-z])"));
    }

    final Map<UUID,Integer> levels=new java.util.HashMap<>();
    private Integer remember(UUID id,Integer value){
        if(value!=null&&value>0)levels.put(id,value);
        return levels.get(id);
    }
    void capture(Minecraft mc){
        var conn=mc.getConnection();
        if(conn==null||mc.level==null)return;
        var board=mc.level.getScoreboard();
        var objective=findObjective(board,cfg.levelObjective,cfg.levelObjectiveKeywords);
        for(var info:conn.getListedOnlinePlayers()){
            String name=info.getProfile().name();
            Integer n=scoreOf(board,objective,name);
            var team=info.getTeam();
            String text=info.getTabListDisplayName()==null?"":info.getTabListDisplayName().getString();
            if(team!=null)text+=" "+team.getPlayerPrefix().getString()+" "+team.getPlayerSuffix().getString();
            if(n==null)n=parser.findLevel(cfg,TextParser.withoutName(ChatFormatting.stripFormatting(text),name));
            remember(info.getProfile().id(),n);
        }
    }
    private Objective findObjective(Scoreboard board, String exactName, List<String> keywords) {
		if (exactName != null && !exactName.isBlank()) return board.getObjective(exactName);
		for (DisplaySlot slot : new DisplaySlot[] {DisplaySlot.LIST, DisplaySlot.BELOW_NAME}) {
			Objective o = board.getDisplayObjective(slot);
			if (o == null) continue;
			String label = (o.getName() + " " + o.getDisplayName().getString()).toLowerCase(Locale.ROOT);
			for (String k : keywords) {
				if (k == null || k.isBlank()) continue;
				String key = k.toLowerCase(Locale.ROOT);
				boolean wordLike = key.chars().allMatch(Character::isLetter);
				boolean hit = wordLike
						? keywordsCache(key).matcher(label).find()
						: label.contains(key);
				if (hit) return o;
			}
		}
		return null;
	}

	private static Integer scoreOf(Scoreboard board, Objective obj, String name) {
		if (obj == null) return null;
		ReadOnlyScoreInfo info = board.getPlayerScoreInfo(ScoreHolder.forNameOnly(name), obj);
		return info == null ? null : info.value();
	}

	private void rebuildView() {
		int alive = 0;
		List<TrackedPlayer> list = new ArrayList<>();
		for (TrackedPlayer p : players.values()) {
			if (!p.eliminated) alive++;
			if(!included(p))continue;
			
			
			list.add(p);
		}
		list.sort(comparator());
		aliveCount = alive;
		sorted = list.size() > cfg.maxRows ? List.copyOf(list.subList(0, cfg.maxRows)) : List.copyOf(list);
	}

	public boolean included(TrackedPlayer p){
        if(p.eliminated&&!cfg.showEliminated)return false;
        if(p.self)return cfg.showSelf;
        if(cfg.nearbyOnly&&(p.distance==null||p.distance>cfg.nearbyRange))return false;
        if(cfg.teamOnly)return p.teammate;
        return !p.teammate||cfg.showTeammates;
    }
    public Comparator<TrackedPlayer> comparator() {
		Comparator<TrackedPlayer> byName = Comparator.comparing(p -> p.name.toLowerCase(Locale.ROOT));
		Comparator<TrackedPlayer> main = switch (cfg.sortMode) {
			case LEVEL -> Comparator.comparing((TrackedPlayer p) -> p.level, Comparator.nullsLast(Comparator.reverseOrder()));
			case DISTANCE -> Comparator.comparing((TrackedPlayer p) -> p.distance, Comparator.nullsLast(Comparator.naturalOrder()));
			case HEALTH -> Comparator.comparing((TrackedPlayer p)->p.health,Comparator.nullsLast(Comparator.naturalOrder()));
            case CLASS -> Comparator.comparing((TrackedPlayer p)->p.playerClass==null?null:p.playerClass.name,Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case NAME -> byName;
		};
		Comparator<TrackedPlayer> c = Comparator.comparingInt(p -> 0);
		if (cfg.eliminatedLast) c = c.thenComparing(p -> p.eliminated);
		if (cfg.teammatesFirst) c = c.thenComparing(p -> !(p.self || p.teammate)).thenComparing(p -> !p.self);
		if (cfg.sortMode == SortMode.DISTANCE && !cfg.teammatesFirst) c = c.thenComparing(p -> !p.self);
		return c.thenComparing(main).thenComparing(byName);
	}
}
