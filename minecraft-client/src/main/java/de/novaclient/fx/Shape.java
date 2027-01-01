package de.novaclient.fx;

/** Flat shapes of light; real objects are {@link Model3d}. The order is the number used in {@code fx.fsh}. */
public enum Shape {
	/** A plain color. */
	SOLID,
	/** Soft ball of light; param = how white the middle is. */
	GLOW,
	/** Soft ring; param = radius from 0 to 1, aux = thickness. */
	RING,
	/** Sparkle with four rays. */
	SPARK,
	SMOKE,
	/** A letter; local is the place in the font texture. */
	TEXT,
	/** Rounded rectangle; see {@link WorldCanvas#plate}. */
	PLATE,
	/** Glowing band: local x runs along it, local y across. */
	RIBBON,
	/** Turning magic circle. */
	RUNE,
	/** Column of light, fading towards the top. */
	BEAM,
	/** Ring with a blurred inner side; param = radius. */
	SHOCKWAVE,
	/** Four corners around a target. */
	BRACKETS
}
