package de.novaclient.feature.cosmetic;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import de.novaclient.NovaClient;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.fx.Sparkle;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.fx.WorldEffect;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Another look for the totem of undying and its effect. */
public final class TotemModule extends Module implements WorldEffect {
	private record Pop(Entity body, float start, int color) {
	}

	private static final Identifier VANILLA = Identifier.withDefaultNamespace("totem_of_undying");
	private static final String[] FILES = {"ghost", "flame", "crystal", "heart", "star", "planet"};

	private final ModeSetting design = mode("design", "Totem", "Geist", "Flamme", "Kristall", "Herz", "Stern", "Planet", "Normal");
	private final BoolSetting burst = bool("burst", "Eigener Effekt beim Auslösen", true);
	private final ModeSetting effect = mode("effect", "Effekt", "Kristalle und Sterne", "Engelsflügel", "Lichtsäule", "Schmetterlinge", "Explosion der Herzen", "Gold und Münzen");
	private final BoolSetting everyone = bool("everyone", "Auch bei anderen Spielern", true);
	private final List<Pop> pops = new ArrayList<>();
	private final Matrix4f wing = new Matrix4f();
	private final ThemedColor color = themedColor();
	private final Identifier[] models = Arrays.stream(FILES).map(file -> NovaClient.id("totem_" + file)).toArray(Identifier[]::new);

	public TotemModule() {
		super("totem_look", "Totem Skins", Category.COSMETICS, "Dein Totem sieht aus wie ein Geist, Kristall oder Herz. Rettet es dich, gibt es Engelsflügel, eine Lichtsäule oder Herzen.");
	}

	/** Item models that a server sets itself stay as they are. */
	public Identifier model(ItemStack stack, Identifier original) {
		return isEnabled() && design.index() < FILES.length && VANILLA.equals(original) && stack.is(Items.TOTEM_OF_UNDYING) ? models[design.index()] : original;
	}

	/** Returns true if the normal particles must not appear. */
	public boolean onPop(Entity entity) {
		if (!isEnabled() || !burst.on() || !everyone.on() && entity != Minecraft.getInstance().player) {
			return false;
		}
		int main = color.argb();
		int light = Colors.mix(main, 0xFFFFFFFF, 0.55F);
		double x = entity.getX();
		double y = entity.getY() + entity.getBbHeight() / 2;
		double z = entity.getZ();
		double floor = Particles.ground(x, y, z);
		if (pops.size() > 6) {
			pops.removeFirst();
		}
		pops.add(new Pop(entity, AnimationManager.time(), main));
		switch (effect.index()) {
			case 1 -> {
				Sparkle.FEATHERS.kind(main, 1.1F).burst(x, y, z, 26, 0.34);
				new Particles.Kind(Shape.SPARK).size(0.16F, 0.5F).life(36).gravity(-0.004F).drag(0.90F).twinkle(0.6F).color(0xFFFFFFFF, 0xFFFFE08A).burst(x, y, z, 60, 0.5);
			}
			case 2 -> new Particles.Kind(Shape.SPARK).size(0.16F, 0.5F).life(40).gravity(-0.010F).drag(0.93F).tail(4).color(light, main).ring(x, entity.getY() + 0.1, z, 46, 0.5, 0.10, 0.10);
			case 3 -> Sparkle.BUTTERFLIES.kind(main, 1.3F).burst(x, y, z, 40, 0.30);
			case 4 -> Sparkle.HEARTS.kind(main, 1.5F).life(40).burst(x, y, z, 54, 0.50);
			case 5 -> {
				Sparkle.COINS.kind(0xFFFFD65A, 1.3F).life(56).bounce(floor, 0.5F).tail(2).fountain(x, y, z, 40, 0.46);
				new Particles.Kind(Shape.SPARK).size(0.15F, 0.5F).life(36).gravity(0.006F).drag(0.90F).twinkle(0.6F).color(0xFFFFFFFF, 0xFFFFB13D).burst(x, y, z, 60, 0.6);
			}
			default -> {
				new Particles.Kind(Model3d.CRYSTAL).size(0.10F, 0.5F).life(50).gravity(0.02F).drag(0.90F).spin(0.5F).tail(3).bounce(floor, 0.45F).color(main, main).burst(x, y, z, 40, 0.75);
				new Particles.Kind(Model3d.STAR_SMALL).size(0.09F, 0.4F).life(54).gravity(0.016F).drag(0.91F).spin(0.4F).tail(3).bounce(floor, 0.5F).color(0xFFFFD65A, 0xFFFFB13D).burst(x, y, z, 26, 0.65);
				new Particles.Kind(Shape.SPARK).size(0.16F, 0.5F).life(36).gravity(0.006F).drag(0.90F).spin(0.2F).color(light, main).burst(x, y, z, 70, 0.7);
			}
		}
		new Particles.Kind(Shape.SHOCKWAVE).size(3.2F, 0).life(12).color(light, main).add(x, y, z, 0, 0, 0);
		new Particles.Kind(Shape.GLOW).size(2.4F, 0).life(9).color(light, main).add(x, y, z, 0, 0, 0);
		return true;
	}

	@Override
	public void renderEffect(WorldCanvas canvas, Minecraft client, float partialTick) {
		float now = AnimationManager.time();
		pops.removeIf(pop -> now - pop.start > 2.2F || pop.body.isRemoved());
		for (Pop pop : pops) {
			float t = (now - pop.start) / 2.2F;
			if (pop.body == client.player && client.options.getCameraType().isFirstPerson()) {
				continue; // It would only be in the way
			}
			Vec3 at = pop.body.getPosition(partialTick);
			float fade = Mth.clamp(t * 8, 0, 1) * Mth.clamp((1 - t) * 3, 0, 1);
			if (effect.index() == 1) {
				float yaw = (float) Math.toRadians(-pop.body.getYRot());
				float beat = Mth.sin(now * 7);
				for (int side = -1; side <= 1; side += 2) {
					canvas.place(wing, at.x, at.y + 1.15, at.z).rotateY(yaw).translate(side * 0.07F, 0, -0.2F).rotateY(Mth.PI).rotateY(side * (0.25F + 0.25F * beat)).rotateZ(-side * 0.15F * beat).scale(1.25F * fade);
					canvas.draw(side < 0 ? Model3d.FEATHER_WING : Model3d.FEATHER_WING_RIGHT, wing, 0xFFFFE08A, now, 1, true);
				}
				canvas.glow(at.x, at.y + 1.1, at.z, 1.8F, Colors.fade(0xFFFFE08A, 0.4F * fade));
			} else if (effect.index() == 2) {
				canvas.beam(at.x, at.y, at.z, 0.9F * fade, 30, Colors.fade(pop.color, 0.7F * fade), now * 2);
				canvas.beam(at.x, at.y, at.z, 0.3F * fade, 30, Colors.fade(0xFFFFFFFF, fade), now * 3);
				canvas.ground(Shape.RUNE, at.x, at.y + 0.05, at.z, 2.2F * fade, 0, Colors.fade(pop.color, fade), 1, 0, 0, now * 1.5F);
			}
		}
	}
}
