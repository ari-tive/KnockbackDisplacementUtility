package com.akd;

/** Which way the view turns when the flick starts. */
public enum FlickDirection {
	RIGHT,
	LEFT,
	RANDOM;

	/** +1 turns right (clockwise seen from above), -1 turns left. */
	public int pickSign() {
		return switch (this) {
			case RIGHT -> 1;
			case LEFT -> -1;
			case RANDOM -> Math.random() < 0.5D ? -1 : 1;
		};
	}
}
