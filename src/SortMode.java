package snowrain.ui;

public enum SortMode {
	LEVEL, NAME, DISTANCE, HEALTH, CLASS;

	public SortMode next() {
		return values()[(ordinal() + 1) % values().length];
	}
}
