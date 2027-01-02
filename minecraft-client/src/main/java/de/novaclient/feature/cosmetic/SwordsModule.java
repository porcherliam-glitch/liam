package de.novaclient.feature.cosmetic;

import java.util.Arrays;
import java.util.Locale;

import de.novaclient.NovaClient;
import de.novaclient.fx.Model3d;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;

/** Swords with a model of their own. */
public final class SwordsModule extends Module {
	private static final Model3d[] MODELS = {Model3d.NOVA_BLADE, Model3d.KATANA, Model3d.DRAGON_SWORD, Model3d.ICE_SWORD, Model3d.LASER_SWORD, Model3d.ROYAL_SWORD,
			Model3d.SCYTHE, Model3d.BLOSSOM_SWORD, Model3d.DEMON_SWORD, Model3d.BUSTER_SWORD, Model3d.ANGEL_SWORD, Model3d.STORM_BLADE, Model3d.WAR_AXE, Model3d.TWIN_BLADE};

	private static final String[] NAMES = {"Nova-Klinge", "Katana", "Drachenschwert", "Eisklinge", "Laserschwert", "Königsschwert", "Seelensense", "Kirschblüte",
			"Dämonenschwert", "Riesenschwert", "Engelsschwert", "Blitzklinge", "Streitaxt", "Doppelklinge"};

	private final ModeSetting design = mode("design", "Schwert", NAMES);
	private final NumberSetting size = number("size", "Größe (%)", 100, 60, 160, 5);
	private final ThemedColor color = themedColor();
	private final BoolSetting axes = bool("axes", "Auch für Äxte", false);
	private final BoolSetting everyone = bool("everyone", "Auch bei anderen Spielern", false);
	private final BoolSetting icon = bool("icon", "Auch als Symbol im Inventar", true);
	private final Identifier[] icons = Arrays.stream(MODELS).map(model -> NovaClient.id(model.name().toLowerCase(Locale.ROOT))).toArray(Identifier[]::new);

	public SwordsModule() {
		super("swords", "Sword Models", Category.COSMETICS, "Vierzehn 3D-Waffen: Katana, Laserschwert, Dämonenschwert, Engelsschwert, Streitaxt, Sense und mehr.");
	}

	/** Names of all swords, for other modules that use them. */
	public static String[] names() {
		return NAMES.clone();
	}

	public static Model3d model(int index) {
		return MODELS[index];
	}

	public float size() {
		return size.asFloat() / 100;
	}

	public int color() {
		return color.argb();
	}

	private boolean fits(ItemStack stack, Identifier original) {
		// Models a server gives its own items stay as they are.
		return isEnabled() && original.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
				&& (stack.is(ItemTags.SWORDS) || axes.on() && stack.is(ItemTags.AXES));
	}

	/** The model that replaces the item in a hand, or null. */
	public Model3d modelFor(ItemStack stack, Identifier original, ItemOwner owner) {
		if (!fits(stack, original) || !everyone.on() && owner != Minecraft.getInstance().player) {
			return null;
		}
		return MODELS[design.index()];
	}

	/** The flat picture for inventories and dropped items. */
	public Identifier icon(ItemStack stack, Identifier original) {
		return icon.on() && fits(stack, original) ? icons[design.index()] : original;
	}
}
