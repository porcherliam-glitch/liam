package de.novaclient.feature.render;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.textures.GpuTextureView;
import de.novaclient.Modules;
import de.novaclient.fx.Shape;
import de.novaclient.fx.Silhouettes;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ColorSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import de.novaclient.ui.theme.ThemeManager;
import de.novaclient.util.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Creatures shine through walls. The game draws their silhouettes as for the glowing effect, only you see it. */
public final class EspModule extends Module implements WorldEffect {
	private final BoolSetting players = bool("players", "Spieler", true);
	private final BoolSetting monsters = bool("monsters", "Monster", true);
	private final BoolSetting animals = bool("animals", "Tiere", false);
	private final NumberSetting range = number("range", "Reichweite (Blöcke)", 128, 8, 256, 8);
	private final BoolSetting invisible = bool("invisible", "Unsichtbare", true);
	private final ModeSetting paint = mode("paint", "Farbe nach", "Art (Spieler, Monster ...)", "Leben", "Entfernung", "Team");
	private final BoolSetting hurt = bool("hurt", "Rot aufblitzen bei Schaden", true);
	private final BoolSetting seen = bool("seen", "Andere Farbe, wenn nichts dazwischen ist", false);
	private final ColorSetting seenColor = color("seen_color", "Farbe, wenn du ihn treffen kannst", 0xFF4DFF88, false);
	private final ModeSetting style = mode("style", "Aussehen", "Leuchten", "Farbe", "Hologramm", "Nebel", "Glas", "Farbverlauf", "Sternenhimmel", "Feuer", "Regenbogen", "Wellen", "Einfacher Umriss");
	private final NumberSetting edge = number("edge", "Rand", 1.5, 0, 6, 0.5);
	private final NumberSetting light = number("light", "Leuchten (%)", 100, 0, 200, 10);
	private final NumberSetting fill = number("fill", "Füllung (%)", 45, 0, 100, 5);
	private final ColorSetting playerColor = color("player_color", "Farbe Spieler", 0xFFFF3355, false);
	private final ColorSetting friendColor = color("friend_color", "Farbe Freunde", 0xFF55FF55, false);
	private final ColorSetting monsterColor = color("monster_color", "Farbe Monster", 0xFFFF8833, false);
	private final ColorSetting animalColor = color("animal_color", "Farbe Tiere", 0xFFFFEE55, false);

	private final ModeSetting extra;
	private final BoolSetting only;
	private final NumberSetting line;
	private final BoolSetting bar;
	private final BoolSetting look;
	/** Who could be hit right now; asked a few times per second. */
	private final Map<Integer, Boolean> inSight = new HashMap<>();

	public EspModule() {
		super("esp", "ESP", Category.RENDER, "Spieler und Mobs leuchten durch Wände (PlayerESP, Chams, Glow), auf Wunsch mit Box oder Skelett.");
		heading("Box und Skelett");
		extra = mode("extra", "Dazu", "Nichts", "3D-Box", "Ecken", "Skelett", "2D-Rahmen", "Ring am Boden", "Box und Skelett");
		only = bool("only", "Nur das, ohne Leuchten", false);
		line = number("line", "Dicke der Linien (Bildpunkte)", 2, 1, 8, 0.5);
		bar = bool("bar", "Balken für das Leben", false);
		look = bool("look", "Blickrichtung zeigen", false);
		seenColor.showIf(seen::on);
		only.showIf(() -> extra.index() > 0);
		line.showIf(() -> extra.index() > 0 || look.on());
	}

	@Override
	public void onTick(Minecraft client) {
		if (!seen.on() || client.player.tickCount % 3 != 0) {
			return;
		}
		inSight.clear();
		for (Entity entity : client.level.entitiesForRendering()) {
			if (shows(entity) && entity != client.player) {
				inSight.put(entity.getId(), client.player.hasLineOfSight(entity));
			}
		}
	}

	/** True if the game must draw the silhouette of this creature. */
	public boolean glows(Entity entity) {
		return shows(entity) && !(extra.index() > 0 && only.on() && entity != Minecraft.getInstance().player);
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		if (extra.index() == 0 && !bar.on() && !look.on()) {
			return;
		}
		canvas.throughWalls(true);
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity == client.player || !shows(entity) || !(entity instanceof LivingEntity living) || !living.isAlive()) {
				continue;
			}
			Vec3 feet = living.getPosition(partialTick);
			float width = canvas.pixels(feet, line.asFloat());
			int argb = 0xFF000000 | color(living);
			AABB box = living.getDimensions(living.getPose()).makeBoundingBox(feet).inflate(0.06);
			switch (extra.index()) {
				case 1 -> canvas.box(box, argb, 0.06F, width * 0.6F);
				case 2 -> corners(canvas, box, argb, width);
				case 3 -> skeleton(canvas, living, feet, partialTick, argb, width);
				case 4 -> frame(canvas, box, argb, width);
				case 5 -> {
					float around = living.getBbWidth() * 1.05F;
					float turn = AnimationManager.time() * 1.5F;
					canvas.ground(Shape.RING, feet.x, feet.y + 0.05, feet.z, around, 0, argb, 0.9F, 0.84F, 0.06F, 0);
					canvas.ground(Shape.ARC, feet.x, feet.y + 0.06, feet.z, around * 1.25F, turn, argb, 1, 0.84F, 0.05F, 0.22F);
					canvas.ground(Shape.ARC, feet.x, feet.y + 0.06, feet.z, around * 1.25F, turn + Mth.PI, argb, 1, 0.84F, 0.05F, 0.22F);
					canvas.column(new AABB(feet.x - around * 0.55, feet.y + 0.03, feet.z - around * 0.55, feet.x + around * 0.55, feet.y + 0.03, feet.z + around * 0.55), 0.5F, Colors.fade(argb, 0.5F));
				}
				case 6 -> {
					canvas.box(box, argb, 0.05F, width * 0.5F);
					skeleton(canvas, living, feet, partialTick, Colors.mix(argb, 0xFFFFFFFF, 0.35F), width);
				}
				default -> {
				}
			}
			if (bar.on()) {
				bar(canvas, living, box);
			}
			if (look.on()) {
				Vec3 eyes = living.getEyePosition(partialTick);
				canvas.ribbon(eyes, eyes.add(living.getViewVector(partialTick).scale(2.2)), width, width * 0.3F, argb, Colors.fade(argb, 0), 0.8F);
			}
		}
	}

	/** A flat frame that always faces you, with a darker line around it. */
	private static void frame(WorldCanvas canvas, AABB box, int argb, float width) {
		Vec3 middle = box.getCenter();
		float wide = (float) ((box.maxX - box.minX) * 0.72);
		float high = (float) ((box.maxY - box.minY) * 0.54);
		Vec3 side = new Vec3(canvas.right()).scale(wide);
		Vec3 rise = new Vec3(0, high, 0);
		Vec3[] edge = {middle.subtract(side).subtract(rise), middle.add(side).subtract(rise), middle.add(side).add(rise), middle.subtract(side).add(rise)};
		for (int pass = 0; pass < 2; pass++) {
			float line = pass == 0 ? width * 2.2F : width;
			int low = pass == 0 ? 0xA0000000 : argb;
			int top = pass == 0 ? 0xA0000000 : Colors.mix(argb, 0xFFFFFFFF, 0.45F);
			canvas.ribbon(edge[0], edge[1], line, line, low, low, 0.2F);
			canvas.ribbon(edge[1], edge[2], line, line, low, top, 0.2F);
			canvas.ribbon(edge[2], edge[3], line, line, top, top, 0.2F);
			canvas.ribbon(edge[3], edge[0], line, line, top, low, 0.2F);
		}
	}

	private static void corners(WorldCanvas canvas, AABB box, int argb, float width) {
		double[] x = {box.minX, box.maxX};
		double[] y = {box.minY, box.maxY};
		double[] z = {box.minZ, box.maxZ};
		for (int i = 0; i < 8; i++) {
			int a = i & 1;
			int b = i >> 1 & 1;
			int c = i >> 2;
			Vec3 corner = new Vec3(x[a], y[b], z[c]);
			canvas.ribbon(corner, corner.add((x[1 - a] - x[a]) * 0.28, 0, 0), width, width, argb, argb, 0.7F);
			canvas.ribbon(corner, corner.add(0, (y[1 - b] - y[b]) * 0.20, 0), width, width, argb, argb, 0.7F);
			canvas.ribbon(corner, corner.add(0, 0, (z[1 - c] - z[c]) * 0.28), width, width, argb, argb, 0.7F);
		}
	}

	/** Beside the body, turned to the camera: full and green at the top, red when little is left. */
	private static void bar(WorldCanvas canvas, LivingEntity living, AABB box) {
		float share = Mth.clamp(living.getHealth() / Math.max(1, living.getMaxHealth()), 0, 1);
		double beside = (box.maxX - box.minX) * 0.62 + 0.10;
		Vec3 low = new Vec3((box.minX + box.maxX) / 2 - canvas.right().x * beside, box.minY, (box.minZ + box.maxZ) / 2 - canvas.right().z * beside);
		double high = box.maxY - box.minY;
		int tint = Colors.mix(0xFFFF3B3B, 0xFF4DFF88, share);
		canvas.ribbon(low, low.add(0, high, 0), Math.max(0.055F, canvas.pixels(low, 2.2F)), Math.max(0.055F, canvas.pixels(low, 2.2F)), 0xB0101018, 0xB0101018, 0);
		canvas.ribbon(low, low.add(0, high * share, 0), Math.max(0.040F, canvas.pixels(low, 1.6F)), Math.max(0.040F, canvas.pixels(low, 1.6F)), tint, tint, 0.3F);
	}

	/** Bones of a body with two arms and two legs, moving like the real one; others get a spine and legs. */
	private static void skeleton(WorldCanvas canvas, LivingEntity living, Vec3 feet, float partialTick, int argb, float width) {
		float high = living.getBbHeight();
		float yaw = (float) Math.toRadians(Mth.rotLerp(partialTick, living.yBodyRotO, living.yBodyRot));
		float step = living.walkAnimation.position(partialTick) * 0.6662F;
		float swing = Math.min(1, living.walkAnimation.speed(partialTick));
		Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw));
		Vec3 front = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		boolean upright = high > living.getBbWidth() * 1.6F;
		if (!upright) {
			// Four legs: a spine along the body
			double half = living.getBbWidth() * 0.55;
			Vec3 back = feet.add(front.scale(-half)).add(0, high * 0.68, 0);
			Vec3 neck = feet.add(front.scale(half)).add(0, high * 0.72, 0);
			bone(canvas, back, neck, argb, width);
			bone(canvas, neck, neck.add(front.scale(half * 0.7)).add(0, high * 0.24, 0), argb, width);
			for (int i = 0; i < 4; i++) {
				Vec3 hip = (i < 2 ? back : neck).add(side.scale((i % 2 == 0 ? 1 : -1) * living.getBbWidth() * 0.28));
				double angle = Math.cos(step + (i == 0 || i == 3 ? 0 : Math.PI)) * 0.9 * swing;
				bone(canvas, hip, hip.add(front.scale(Math.sin(angle) * high * 0.6)).add(0, -Math.cos(angle) * high * 0.66, 0), argb, width);
			}
			return;
		}
		Vec3 lean = living.isCrouching() ? front.scale(high * 0.10) : Vec3.ZERO;
		Vec3 hips = feet.add(0, high * 0.40, 0).subtract(lean);
		Vec3 neck = feet.add(0, high * 0.77, 0).add(lean);
		Vec3 head = neck.add(living.getViewVector(partialTick).scale(high * 0.05)).add(0, high * 0.15, 0);
		bone(canvas, hips, neck, argb, width);
		bone(canvas, neck, head, argb, width);
		canvas.billboard(Shape.RING, head.x, head.y, head.z, high * 0.12F, 0, argb, 0.7F, 0.72F, 0.10F, 0);
		float attack = living.getAttackAnim(partialTick);
		for (int i = -1; i <= 1; i += 2) {
			Vec3 shoulder = neck.add(side.scale(i * high * 0.15));
			bone(canvas, neck, shoulder, argb, width);
			boolean strikes = attack > 0 && i == (living.getMainArm() == HumanoidArm.RIGHT ? -1 : 1);
			double arm = strikes ? 1.9 * Math.sin(attack * Math.PI) : Math.cos(step + (i == -1 ? Math.PI : 0)) * swing * 0.9;
			limb(canvas, shoulder, front, side.scale(i * 0.10), arm, high * 0.36, 0.35, argb, width);
			Vec3 hip = hips.add(side.scale(i * high * 0.07));
			bone(canvas, hips, hip, argb, width);
			limb(canvas, hip, front, Vec3.ZERO, Math.cos(step + (i == -1 ? 0 : Math.PI)) * swing * 1.1, high * 0.40, -0.45, argb, width);
		}
	}

	/** Two bones with a joint between them. */
	private static void limb(WorldCanvas canvas, Vec3 start, Vec3 front, Vec3 out, double angle, double length, double bend, int argb, float width) {
		Vec3 joint = start.add(front.scale(Math.sin(angle) * length / 2)).add(out.scale(length / 2)).add(0, -Math.cos(angle) * length / 2, 0);
		double second = angle + bend * Math.min(1, Math.abs(angle) * 1.6);
		bone(canvas, start, joint, argb, width);
		bone(canvas, joint, joint.add(front.scale(Math.sin(second) * length / 2)).add(0, -Math.cos(second) * length / 2, 0), argb, width);
	}

	private static void bone(WorldCanvas canvas, Vec3 from, Vec3 to, int argb, float width) {
		canvas.ribbon(from, to, width, width, argb, argb, 0.7F);
	}

	public boolean shows(Entity entity) {
		if (entity == Minecraft.getInstance().player) {
			return Modules.SELF_VISUALS.isEnabled() && !Minecraft.getInstance().options.getCameraType().isFirstPerson();
		}
		if (!isEnabled() || !(entity instanceof LivingEntity)) {
			return false;
		}
		if (entity.distanceTo(Minecraft.getInstance().player) > range.get() || entity.isInvisible() && !invisible.on()) {
			return false;
		}
		// Friends are shown too, just in another color.
		if (entity instanceof Player player && Targets.isFriend(player)) {
			return players.on();
		}
		return Targets.matches(entity, players.on(), monsters.on(), animals.on());
	}

	/** False for the plain outline of the game. */
	public boolean hasOwnStyle() {
		return !style.is("Einfacher Umriss") && (isEnabled() || Modules.ITEM_ESP.isEnabled() || Modules.SELF_VISUALS.isEnabled());
	}

	public void drawSilhouettes(GpuTextureView mask) {
		Silhouettes.draw(mask, "creature light", style.index(), edge, light, fill);
	}

	/** Outline color without alpha. */
	public int color(Entity entity) {
		if (entity == Minecraft.getInstance().player) {
			return ThemeManager.primary() & 0xFFFFFF;
		}
		ColorSetting color;
		if (entity instanceof Player player) {
			color = Targets.isFriend(player) ? friendColor : playerColor;
		} else {
			color = entity instanceof Enemy ? monsterColor : animalColor;
		}
		if (hurt.on() && entity instanceof LivingEntity living && living.hurtTime > 0) {
			return 0xFF2020;
		}
		if (seen.on() && inSight.getOrDefault(entity.getId(), false)) {
			return seenColor.argb() & 0xFFFFFF;
		}
		if (paint.index() == 1 && entity instanceof LivingEntity living) {
			float share = Mth.clamp(living.getHealth() / Math.max(1, living.getMaxHealth()), 0, 1);
			return (share > 0.5F ? Colors.mix(0xFFFFC857, 0xFF4DFF88, share * 2 - 1) : Colors.mix(0xFFFF2828, 0xFFFFC857, share * 2)) & 0xFFFFFF;
		}
		if (paint.index() == 2) {
			float near = Mth.clamp(entity.distanceTo(Minecraft.getInstance().player) / 48, 0, 1);
			return (near < 0.5F ? Colors.mix(0xFFFF3B4E, 0xFFFFC857, near * 2) : Colors.mix(0xFFFFC857, 0xFF57D9FF, near * 2 - 1)) & 0xFFFFFF;
		}
		if (paint.index() == 3 && entity.getTeam() != null && entity.getTeam().getColor().getColor() != null) {
			return entity.getTeam().getColor().getColor();
		}
		return color.argb() & 0xFFFFFF;
	}
}
