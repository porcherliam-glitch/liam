package de.novaclient.fx;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

import de.novaclient.ui.render.Colors;

/** The little things that fly around. Every module with particles offers the same ones. */
public enum Sparkle {
	SPARKS("Funken"),
	HEARTS("Herzen"),
	FLAMES("Flammen"),
	SOULS("Seelen"),
	STARS("Sterne"),
	CRYSTALS("Kristalle"),
	SNOW("Schneeflocken"),
	BUBBLES("Blasen"),
	CUBES("Würfel"),
	PETALS("Kirschblüten"),
	BUTTERFLIES("Schmetterlinge"),
	BOLTS("Blitze"),
	NOTES("Musiknoten"),
	SKULLS("Totenköpfe"),
	FEATHERS("Federn"),
	LEAVES("Blätter"),
	COINS("Münzen"),
	MOONS("Monde"),
	RAINBOW("Regenbogen");

	private final String title;

	Sparkle(String title) {
		this.title = title;
	}

	public String title() {
		return title;
	}

	/** Names for a choice in the menu. @param more further choices at the end */
	public static String[] names(String... more) {
		return Stream.concat(Arrays.stream(values()).map(Sparkle::title), Arrays.stream(more)).toArray(String[]::new);
	}

	/** @return the sparkle with this name, or null */
	public static Sparkle of(String title) {
		for (Sparkle sparkle : values()) {
			if (sparkle.title.equals(title)) {
				return sparkle;
			}
		}
		return null;
	}

	public static Sparkle random() {
		return values()[ThreadLocalRandom.current().nextInt(values().length)];
	}

	/**
	 * Looks and movement of this thing.
	 *
	 * @param main the chosen color; hearts, flames and coins keep their own
	 * @param scale 1 is normal
	 */
	public Particles.Kind kind(int main, float scale) {
		int light = Colors.mix(main, 0xFFFFFFFF, 0.55F);
		ThreadLocalRandom random = ThreadLocalRandom.current();
		return switch (this) {
			case SPARKS -> new Particles.Kind(Shape.SPARK).life(22).gravity(0.008F).spin(0.2F).color(light, main).size(0.17F * scale, 0.45F);
			case HEARTS -> new Particles.Kind(Model3d.HEART_SMALL).life(28).gravity(-0.002F).drag(0.84F).color(0xFFFF4D78, 0xFFFF6F98).size(0.10F * scale, 0.45F);
			case FLAMES -> new Particles.Kind(Shape.FLAME).life(20).gravity(-0.008F).drag(0.86F).color(0xFFFFC04D, 0xFFFF3D1F).size(0.17F * scale, 0.45F);
			case SOULS -> new Particles.Kind(Model3d.GHOST_SMALL).life(34).gravity(-0.004F).drag(0.82F).color(main, main).size(0.13F * scale, 0.45F);
			case STARS -> new Particles.Kind(Model3d.STAR_SMALL).life(30).gravity(0.012F).spin(0.35F).color(0xFFFFD65A, 0xFFFFB13D).size(0.10F * scale, 0.45F);
			case CRYSTALS -> new Particles.Kind(Model3d.CRYSTAL).life(30).gravity(0.022F).spin(0.5F).color(main, main).size(0.10F * scale, 0.45F);
			case SNOW -> new Particles.Kind(Model3d.SNOWFLAKE_SMALL).life(38).gravity(0.004F).drag(0.86F).spin(0.15F).sway(0.008F).color(light, light).size(0.13F * scale, 0.45F);
			case BUBBLES -> new Particles.Kind(Model3d.BUBBLE_SMALL).life(36).gravity(-0.004F).drag(0.85F).sway(0.006F).color(main, light).size(0.10F * scale, 0.45F);
			case CUBES -> new Particles.Kind(Model3d.CUBE_SMALL).life(28).gravity(0.018F).spin(0.5F).color(main, light).size(0.065F * scale, 0.45F);
			case PETALS -> new Particles.Kind(Model3d.PETAL_SMALL).life(44).gravity(0.004F).drag(0.87F).spin(0.16F).sway(0.016F).color(0xFFFFA8C8, 0xFFFFD0E0).size(0.10F * scale, 0.45F);
			case BUTTERFLIES -> new Particles.Kind(Shape.BUTTERFLY).life(46).gravity(-0.0025F).drag(0.90F).sway(0.022F).glow(0.45F).color(Colors.mix(main, 0xFFFFFFFF, 0.25F), main).size(0.17F * scale, 0.35F);
			case BOLTS -> new Particles.Kind(Shape.BOLT).life(15).drag(0.80F).spin(0.05F).twinkle(0.6F).color(0xFFFFFFFF, main).size(0.20F * scale, 0.45F);
			case NOTES -> new Particles.Kind(Shape.NOTE).life(34).gravity(-0.003F).drag(0.87F).sway(0.014F).glow(0.45F).color(Colors.fromHsv(random.nextFloat(), 0.55F, 1, 1), Colors.fromHsv(random.nextFloat(), 0.55F, 1, 1)).size(0.17F * scale, 0.30F);
			case SKULLS -> new Particles.Kind(Shape.SKULL).life(32).gravity(-0.003F).drag(0.85F).glow(0.15F).color(0xFFF3F0FF, main).size(0.16F * scale, 0.35F);
			case FEATHERS -> new Particles.Kind(Shape.FEATHER).life(48).gravity(0.003F).drag(0.86F).spin(0.05F).sway(0.020F).glow(0.35F).color(0xFFFFFFFF, light).size(0.19F * scale, 0.35F);
			case LEAVES -> new Particles.Kind(Shape.LEAF).life(44).gravity(0.005F).drag(0.87F).spin(0.10F).sway(0.018F).glow(0.25F).color(0xFF7FD46A, 0xFFE0A33C).size(0.15F * scale, 0.45F);
			case COINS -> new Particles.Kind(Model3d.COIN).life(34).gravity(0.030F).spin(0.45F).color(main, main).size(0.075F * scale, 0.25F);
			case MOONS -> new Particles.Kind(Shape.MOON).life(34).glow(0.5F).gravity(-0.001F).drag(0.87F).spin(0.06F).color(0xFFFFF2C8, light).size(0.15F * scale, 0.40F);
			case RAINBOW -> new Particles.Kind(Shape.SPARK).life(26).gravity(0.008F).spin(0.2F).color(Colors.fromHsv(random.nextFloat(), 0.75F, 1, 1), Colors.fromHsv(random.nextFloat(), 0.75F, 1, 1)).size(0.17F * scale, 0.45F);
		};
	}

	/** Heavy things jump on the ground, light ones float. */
	public boolean isHeavy() {
		return this == STARS || this == CRYSTALS || this == CUBES || this == COINS || this == SPARKS || this == RAINBOW;
	}
}
