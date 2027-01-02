package de.novaclient.feature.cosmetic;

import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Stream;

import de.novaclient.fx.Body;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Shape;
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
import de.novaclient.ui.theme.ThemeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Something to wear on the head. */
public final class ChinaHatModule extends Module implements WorldEffect {
	/** @param size compared with the head, lift in half head widths */
	private record Hat(Model3d model, float size, float lift) {
	}

	private static final Hat[] HATS = {new Hat(Model3d.STRAW_HAT, 1.06F, 0), new Hat(Model3d.CROWN, 1.02F, -0.08F), new Hat(Model3d.HALO, 1.06F, 0), new Hat(Model3d.HORNS, 1.06F, -0.40F),
			new Hat(Model3d.CAT_EARS, 1.06F, 0), new Hat(Model3d.WIZARD_HAT, 1.05F, 0), new Hat(null, 1, 0), new Hat(Model3d.SANTA_HAT, 1.05F, 0.04F), new Hat(Model3d.TOP_HAT, 1.02F, 0),
			new Hat(Model3d.BUNNY_EARS, 1.05F, 0), new Hat(Model3d.HEADPHONES, 1.05F, 0), new Hat(Model3d.VIKING_HELMET, 1.08F, 0.60F), new Hat(Model3d.MUSHROOM_HAT, 1.05F, 0.10F),
			new Hat(Model3d.FLOWER_CROWN, 1.24F, 0.02F)};
	/** Half the width of the head in blocks; the models are built for a head of size 1. */
	private static final float HEAD = 0.25F;
	private static final float TOP = 0.47F;
	private static final int EDGES = 48;

	private final ModeSetting type = mode("type", "Hut", "Strohhut", "Krone", "Heiligenschein", "Hörner", "Katzenohren", "Zauberhut", "Lichthut (China Hat)", "Nikolausmütze", "Zylinder", "Hasenohren", "Kopfhörer",
			"Wikingerhelm", "Pilzhut", "Blumenkranz");
	private final NumberSetting size = number("scale", "Größe (%)", 100, 60, 180, 5);
	private final NumberSetting height = number("height", "Höhe", 0, -5, 15, 1);
	private final NumberSetting tilt = number("tilt", "Schief aufgesetzt (Grad)", 0, -25, 25, 1);
	private final NumberSetting spin = number("spin", "Dreht sich (%)", 0, 0, 200, 10);
	private final ModeSetting sparkle = mode("sparkle", "Teilchen rieseln herab", Stream.concat(Stream.of("Keine"), Arrays.stream(Sparkle.names())).toArray(String[]::new));
	private final BoolSetting friends = bool("friends", "Auch bei Freunden", false);
	private final ThemedColor color = themedColor();
	private float turn;

	public ChinaHatModule() {
		super("china_hat", "China Hat", Category.COSMETICS, "14 Hüte in 3D: Krone, Lichthut, Nikolausmütze, Zylinder, Hasenohren, Kopfhörer, Wikingerhelm und mehr (Außenansicht).");
	}

	@Override
	public void onTick(Minecraft client) {
		Sparkle kind = Sparkle.of(sparkle.get());
		if (kind == null) {
			return;
		}
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (Player player : Body.wearers(client, friends.on())) {
			if (random.nextInt(4) == 0) {
				double angle = random.nextDouble() * Math.PI * 2;
				Vec3 eye = player.getEyePosition();
				kind.kind(color.argb(), 0.42F).gravity(0.0015F).drag(0.94F).life(34).add(eye.x + Math.cos(angle) * 0.42, eye.y + 0.35, eye.z + Math.sin(angle) * 0.42, 0, -0.012, 0);
			}
		}
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		turn += AnimationManager.delta() * spin.asFloat() / 100 * 3;
		for (Player player : Body.wearers(client, friends.on())) {
			wear(canvas, client, player, partialTick);
		}
	}

	private void wear(WorldCanvas canvas, Minecraft client, Player player, float partialTick) {
		float time = AnimationManager.time();
		float light = Body.light(client, player.getEyePosition(partialTick));
		Hat hat = HATS[type.index()];
		float scale = HEAD * size.asFloat() / 100 * hat.size;
		Matrix4f head = Body.head(canvas, player, partialTick).translate(0, TOP + height.asFloat() / 50 + hat.lift * HEAD, 0).rotateZ((float) Math.toRadians(tilt.get())).rotateY(turn);
		int tint = color.argb();
		if (hat.model == null) {
			lightHat(canvas, head, size.asFloat() / 100, time);
			canvas.endModel();
			return;
		}
		if (hat.model == Model3d.HALO) {
			head.translate(0, 0.30F + 0.025F * Mth.sin(time * 1.8F), -0.02F).rotateX(0.34F).rotateY(time * 0.45F);
			light = 1;
			if (color.followsTheme().on()) {
				tint = Colors.mix(tint, 0xFFFFD27A, 0.35F);
			}
		}
		canvas.draw(hat.model, head.scale(scale), tint, time, light, false);
		canvas.endModel();
	}

	/** The classic one: a cone of colored light with a bright edge. */
	private void lightHat(WorldCanvas canvas, Matrix4f head, float scale, float time) {
		float radius = 0.66F * scale;
		float high = 0.30F * scale;
		Vector3f top = new Vector3f(0, high + 0.02F, 0);
		for (int i = 0; i < EDGES; i++) {
			float a = Mth.TWO_PI * i / EDGES;
			float b = Mth.TWO_PI * (i + 1) / EDGES;
			int from = color.followsTheme().on() ? ThemeManager.accentWave(a * 2 + time) : color.own().argb();
			int to = color.followsTheme().on() ? ThemeManager.accentWave(b * 2 + time) : color.own().argb();
			Vector3f lowA = new Vector3f(Mth.cos(a) * radius, 0, Mth.sin(a) * radius);
			Vector3f lowB = new Vector3f(Mth.cos(b) * radius, 0, Mth.sin(b) * radius);
			canvas.face(Shape.SOLID, top, lowA, lowB, top, Colors.fade(Colors.mix(from, 0xFFFFFFFF, 0.5F), 0.75F), Colors.fade(from, 0.42F), Colors.fade(to, 0.42F), Colors.fade(Colors.mix(to, 0xFFFFFFFF, 0.5F), 0.75F), 0.35F, 0);
			canvas.face(Shape.RIBBON, new Vector3f(lowA).mul(0.965F), new Vector3f(lowA).mul(1.035F), new Vector3f(lowB).mul(1.035F), new Vector3f(lowB).mul(0.965F), from, from, to, to, 0.9F, 0);
		}
	}
}
