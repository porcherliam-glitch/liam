package de.novaclient.feature.cosmetic;

import java.util.Arrays;

import de.novaclient.NovaClient;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.Shape;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.ui.render.Colors;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Another look for the totem of undying and its effect. */
public final class TotemModule extends Module {
	private static final Identifier VANILLA = Identifier.withDefaultNamespace("totem_of_undying");
	private static final String[] FILES = {"ghost", "flame", "crystal", "heart", "star", "planet"};

	private final ModeSetting design = mode("design", "Totem", "Geist", "Flamme", "Kristall", "Herz", "Stern", "Planet", "Normal");
	private final BoolSetting burst = bool("burst", "Eigener Effekt beim Auslösen", true);
	private final ThemedColor color = themedColor();
	private final Identifier[] models = Arrays.stream(FILES).map(file -> NovaClient.id("totem_" + file)).toArray(Identifier[]::new);

	public TotemModule() {
		super("totem_look", "Totem Design", Category.COSMETICS, "Dein Totem sieht aus wie ein Geist, Kristall oder Herz und explodiert in deiner Farbe.");
	}

	/** Item models that a server sets itself stay as they are. */
	public Identifier model(ItemStack stack, Identifier original) {
		return isEnabled() && design.index() < FILES.length && VANILLA.equals(original) && stack.is(Items.TOTEM_OF_UNDYING) ? models[design.index()] : original;
	}

	/** Returns true if the normal particles must not appear. */
	public boolean onPop(Entity entity) {
		if (!isEnabled() || !burst.on()) {
			return false;
		}
		int main = color.argb();
		int light = Colors.mix(main, 0xFFFFFFFF, 0.55F);
		double x = entity.getX();
		double y = entity.getY() + entity.getBbHeight() / 2;
		double z = entity.getZ();
		new Particles.Kind(Model3d.CRYSTAL).size(0.10F, 0.5F).life(40).gravity(0.02F).drag(0.90F).spin(0.5F).color(main, main).burst(x, y, z, 40, 0.75);
		new Particles.Kind(Model3d.STAR_SMALL).size(0.09F, 0.4F).life(44).gravity(0.016F).drag(0.91F).spin(0.4F).color(0xFFFFD65A, 0xFFFFB13D).burst(x, y, z, 26, 0.65);
		new Particles.Kind(Shape.SPARK).size(0.16F, 0.5F).life(36).gravity(0.006F).drag(0.90F).spin(0.2F).color(light, main).burst(x, y, z, 70, 0.7);
		new Particles.Kind(Shape.SHOCKWAVE).size(3.2F, 0).life(12).color(light, main).add(x, y, z, 0, 0, 0);
		new Particles.Kind(Shape.GLOW).size(2.4F, 0).life(9).color(light, main).add(x, y, z, 0, 0, 0);
		return true;
	}
}
