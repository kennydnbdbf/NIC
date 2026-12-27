package snowrain.ui;


import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Reads class and level out of the text the server already shows (tab name, team prefix/suffix).
 * Bad regexes in the config are skipped with a warning instead of crashing.
 */
public class TextParser {
	private int builtRevision = -1;
	private final List<Pattern> levelPatterns = new ArrayList<>();
	private final List<Pattern> eliminationPatterns = new ArrayList<>();
	private final List<Pattern> classPatterns = new ArrayList<>();
	private final List<ClassDef> classOrder = new ArrayList<>();

	private void rebuild(HudConfig cfg) {
		if (builtRevision == cfg.revision) return;
		builtRevision = cfg.revision;
		compileAll(cfg.levelPatterns, levelPatterns);
		compileAll(cfg.eliminationPatterns, eliminationPatterns);
		classPatterns.clear();
		classOrder.clear();
		for (ClassDef c : cfg.classes) {
			List<String> words = new ArrayList<>(c.aliases);
			words.add(c.name);
			StringBuilder alt = new StringBuilder();
			for (String w : words) {
				if (w == null || w.isBlank()) continue;
				if (!alt.isEmpty()) alt.append('|');
				alt.append(Pattern.quote(w.trim()));
			}
			if (alt.isEmpty()) continue;
			classPatterns.add(Pattern.compile("(?iu)(?<![\\p{L}\\d_])(?:" + alt + ")(?![\\p{L}\\d_])"));
			classOrder.add(c);
		}
	}

	private static void compileAll(List<String> src, List<Pattern> out) {
		out.clear();
		for (String s : src) {
			if(s==null||s.isBlank())continue;
			try {
				out.add(Pattern.compile(s));
			} catch (PatternSyntaxException e) {
				Roster.LOG.warn("RavenHUD: ignoring invalid pattern '{}': {}", s, e.getDescription());
			}
		}
	}

	/** Removes the player's own name so names like "KnightRider" or "Bob42" are not misread. */
	public static String withoutName(String text, String name) {
		if (text == null) return "";
		if (name == null || name.isEmpty()) return text;
		int idx=text.toLowerCase(Locale.ROOT).indexOf(name.toLowerCase(Locale.ROOT));
        if(idx<0)return text;
        return text.substring(0,idx)+" "+text.substring(idx+name.length());
	}

	public ClassDef findClass(HudConfig cfg, String text) {
		rebuild(cfg);
		if (text.isBlank()) return null;
        for(int i=0;i<text.length();i++){
            String badge=switch(text.charAt(i)){
                case '\ue200','\ue225'->"Assassin";
                case '\ue210','\ue226'->"Knight";
                case '\ue221','\ue227'->"Hunter";
                case '\ue21e','\ue228'->"Warrior";
                case '\uf23d','\ue229'->"Sorcerer";
                case '\uf27a','\ue22a'->"Shaman";
                default->null;
            };
            if(badge!=null)for(var cls:classOrder)if(badge.equalsIgnoreCase(cls.name))return cls;
        }
		for (int i = 0; i < classPatterns.size(); i++) {
			if (classPatterns.get(i).matcher(text).find()) return classOrder.get(i);
		}
		return null;
	}

	public Integer findLevel(HudConfig cfg, String text) {
		rebuild(cfg);
		if (text.isBlank()) return null;
		for (Pattern p : levelPatterns) {
			Matcher m = p.matcher(text);
			if (m.find() && m.groupCount() >= 1 && m.group(1) != null) {
				try {
					return Integer.parseInt(m.group(1));
				} catch (NumberFormatException ignored) {
				}
			}
		}
		return null;
	}

	/** Returns the eliminated player's name if the chat line matches an elimination pattern. */
	public String findElimination(HudConfig cfg, String chat) {
		rebuild(cfg);
		for (Pattern p : eliminationPatterns) {
			Matcher m = p.matcher(chat);
			if (m.find() && m.groupCount() >= 1 && m.group(1) != null) return m.group(1).toLowerCase(Locale.ROOT);
		}
		return null;
	}
}
