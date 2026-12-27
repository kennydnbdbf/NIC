package snowrain.ui;

import java.util.ArrayList;
import java.util.List;

/** One playable class: display name, text color (RGB hex) and extra words that identify it in server text. */
public class ClassDef {
	public String name;
	public String color;
	public List<String> aliases = new ArrayList<>();

	public ClassDef() {}

	public ClassDef(String name, String color, String... aliases) {
		this.name = name;
		this.color = color;
		this.aliases = new ArrayList<>(List.of(aliases));
	}

	public int argb() {
		try {
			return 0xFF000000 | Integer.parseInt(color.replace("#", ""), 16);
		} catch (RuntimeException e) {
			return 0xFFFFFFFF;
		}
	}
}
