package de.novaclient.feature.cosmetic;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Sparkle;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class WingsModule extends Module implements WorldEffect {
	/** @param own color that fits this wing even without the theme, 0 for none */
	private record Wing(Model3d left, Model3d right, float size, float height, boolean glowing, int own) {
	}

	private static final Wing FEATHERS = new Wing(Model3d.FEATHER_WING, Model3d.FEATHER_WING_RIGHT, 0.86F, 1.05F, false, 0);
	private static final Wing DRAGON = new Wing(Model3d.DRAGON_WING, Model3d.DRAGON_WING_RIGHT, 0.78F, 1.12F, false, 0);
	private static final Wing[] WINGS = {FEATHERS, DRAGON, new Wing(Model3d.FEATHER_WING, Model3d.FEATHER_WING_RIGHT, 0.86F, 1.05F, true, 0),
			new Wing(Model3d.DRAGON_WING, Model3d.DRAGON_WING_RIGHT, 0.78F, 1.12F, true, 0), new Wing(Model3d.CRYSTAL_WING, Model3d.CRYSTAL_WING_RIGHT, 0.84F, 1.05F, false, 0),
			new Wing(Model3d.BUTTERFLY_WING, Model3d.BUTTERFLY_WING_RIGHT, 0.74F, 1.02F, false, 0), new Wing(Model3d.BLADE_WING, Model3d.BLADE_WING_RIGHT, 0.84F, 1.05F, false, 0),
			new Wing(Model3d.FEATHER_WING, Model3d.FEATHER_WING_RIGHT, 0.90F, 1.05F, true, 0xFFFF7A1E), new Wing(Model3d.DRAGON_WING, Model3d.DRAGON_WING_RIGHT, 0.82F, 1.12F, false, 0xFF2A1838)};

	private final ModeSetting type = mode("type", "Art", "Engel", "Drache", "Energie", "Energie-Drache", "Kristall", "Schmetterling", "Klingen", "Phönix", "Schatten");
	private final NumberSetting size = number("size", "Größe (%)", 100, 50, 180, 5);
	private final NumberSetting speed = number("speed", "Flügelschlag (%)", 100, 20, 300, 10);
	private final NumberSetting open = number("open", "Wie weit offen (%)", 100, 40, 160, 5);
	private final NumberSetting height = number("height", "Höhe", 0, -10, 10, 1);
	private final ModeSetting sparkle = mode("sparkle", "Teilchen fallen herab", Stream.concat(Stream.of("Passend zu den Flügeln", "Keine"), Arrays.stream(Sparkle.names())).toArray(String[]::new));
	private final BoolSetting friends = bool("friends", "Auch bei Freunden", false);
	private final ThemedColor color = themedColor();
	private final Matrix4f wing = new Matrix4f();
	private final Map<Integer, float[]> beats = new HashMap<>();

	public WingsModule() {
		super("wings", "Wings", Category.COSMETICS, "Neun Flügelpaare auf deinem Rücken: Engel, Drache, Kristall, Schmetterling, Klingen, Phönix und mehr (Außenansicht).");
	}

	private int tint() {
		int own = WINGS[type.index()].own;
		return own == 0 ? color.argb() : type.index() == 8 ? Colors.mix(own, color.argb(), 0.30F) : own;
	}

	@Override
	public void onTick(Minecraft client) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		Sparkle kind = switch (sparkle.index()) {
			case 0 -> switch (type.index()) {
				case 0 -> Sparkle.FEATHERS;
				case 4 -> Sparkle.CRYSTALS;
				case 5 -> Sparkle.BUTTERFLIES;
				case 7 -> Sparkle.FLAMES;
				case 1, 6 -> null;
				default -> Sparkle.SPARKS;
			};
			case 1 -> null;
			default -> Sparkle.of(sparkle.get());
		};
		if (kind == null) {
			return;
		}
		for (Player player : Body.wearers(client, friends.on())) {
			if (random.nextInt(kind == Sparkle.FLAMES ? 2 : 6) > 0) {
				continue;
			}
			double yaw = Math.toRadians(player.yBodyRot);
			double side = (0.3 + random.nextDouble() * 0.9) * (random.nextBoolean() ? 1 : -1);
			double x = player.getX() + Math.cos(yaw) * side + Math.sin(yaw) * 0.35;
			double z = player.getZ() + Math.sin(yaw) * side - Math.cos(yaw) * 0.35;
			kind.kind(tint(), 0.6F).drag(0.94F).light(Math.max(0.6F, Body.light(client, player.getEyePosition()))).add(x, player.getY() + 0.9 + random.nextDouble() * 0.7, z, 0, kind == Sparkle.FLAMES ? 0.01 : -0.014, 0);
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		List<Player> wearers = Body.wearers(client, friends.on());
		if (beats.size() > wearers.size() + 20) {
			beats.clear();
		}
		for (Player player : wearers) {
			wear(canvas, client, player, partialTick);
		}
	}

	private void wear(WorldCanvas canvas, Minecraft client, Player player, float partialTick) {
		Wing pair = WINGS[type.index()];
		// Phase of the stroke, and how much the player is in the air
		float[] state = beats.computeIfAbsent(player.getId(), id -> new float[2]);
		float seconds = AnimationManager.delta();
		state[1] += ((player.onGround() ? 0 : 1) - state[1]) * (1 - (float) Math.exp(-seconds * 5));
		float inAir = state[1];
		boolean butterfly = pair.left == Model3d.BUTTERFLY_WING;
		state[0] += seconds * (2.2F + (butterfly ? 12 : 7) * inAir) * speed.asFloat() / 100;
		float beat = state[0];
		// Calm breathing on the ground, strong strokes in the air
		float stroke = Mth.sin(beat) * (0.13F + (butterfly ? 0.62F : 0.38F) * inAir);
		float wide = (0.55F - 0.25F * inAir) * (2 - open.asFloat() / 100) + stroke;
		float lift = 0.10F * inAir + 0.05F * Mth.sin(beat - 0.9F) * (1 + 2 * inAir);
		float scale = pair.size * size.asFloat() / 100;
		float light = Body.light(client, player.getEyePosition(partialTick));
		float time = AnimationManager.time();
		int tint = tint();
		Matrix4f torso = Body.torso(canvas, player, partialTick);
		for (int side = -1; side <= 1; side += 2) {
			// The model spreads towards +x and is seen from +z, which is behind the player after this turn.
			wing.set(torso).translate(side * 0.07F, pair.height + height.asFloat() / 40, -0.155F).rotateY(Mth.PI).rotateY(side * wide).rotateZ(-side * lift).scale(scale);
			canvas.draw(side < 0 ? pair.left : pair.right, wing, tint, time, light, pair.glowing);
		}
		if (type.index() == 7) {
			Vec3 back = player.getPosition(partialTick).add(0, 1.15, 0);
			canvas.glow(back.x, back.y, back.z, 1.5F * scale, Colors.fade(tint, 0.35F));
		}
		canvas.endModel();
	}
}
