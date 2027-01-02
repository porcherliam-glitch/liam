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
	BRACKETS,
	/** Cut through the air; param = how far it is from 0 to 1, aux = 0 light, 1 fire, 2 lightning, 3 ice, 4 shadow. */
	SLASH,
	/** Flames of energy around a body; aux = 0 energy, 1 fire, 2 lightning, 3 shadow. */
	AURA,
	/** Glowing cracks in the ground; param = how far they have grown from 0 to 1. */
	CRACKS,
	/** What a blade leaves in the air: local y runs from the grip (-1) to the tip (1). */
	SWEEP,
	/** Piece of a ring; param = radius, aux = thickness, phase = share of the circle around the x axis. */
	ARC,
	/** A filled circle; param = how soft its edge is. */
	DISC,
	HEART,
	/** Petal of a cherry tree. */
	PETAL,
	SNOW,
	/** Star with five points. */
	STAR,
	/** Ring with six edges; param = radius, aux = thickness. */
	HEX,
	/** Music. */
	NOTE,
	/** Soap bubble; phase moves the colors. */
	BUBBLE,
	/** A single flame; phase moves it. */
	FLAME,
	MOON,
	/** param = how much it is filled. */
	TRIANGLE,
	/** Lightning as a sign. */
	BOLT,
	LEAF,
	/** phase moves the wings. */
	BUTTERFLY,
	FEATHER,
	SKULL
}
