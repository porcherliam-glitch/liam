package de.novaclient.feature.cosmetic;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

import de.novaclient.NovaClient;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Shape;
import de.novaclient.fx.WorldCanvas;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.module.ThemedColor;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.NumberSetting;
import de.novaclient.ui.anim.AnimationManager;
import de.novaclient.ui.render.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Swords with a model of their own. */
public final class SwordsModule extends Module {
	private static final Model3d[] MODELS = {Model3d.NOVA_BLADE, Model3d.KATANA, Model3d.DRAGON_SWORD, Model3d.ICE_SWORD, Model3d.LASER_SWORD, Model3d.ROYAL_SWORD,
			Model3d.SCYTHE, Model3d.BLOSSOM_SWORD, Model3d.DEMON_SWORD, Model3d.BUSTER_SWORD, Model3d.ANGEL_SWORD, Model3d.STORM_BLADE, Model3d.WAR_AXE, Model3d.TWIN_BLADE};
	private static final String[] NAMES = {"Nova-Klinge", "Katana", "Drachenschwert", "Eisklinge", "Laserschwert", "Königsschwert", "Seelensense", "Kirschblüte",
			"Dämonenschwert", "Riesenschwert", "Engelsschwert", "Blitzklinge", "Streitaxt", "Doppelklinge"};
	/** Which one belongs to which material of the game. */
	private static final Map<String, Integer> MATERIALS = Map.of("wooden", 1, "stone", 9, "copper", 11, "iron", 5, "golden", 10, "diamond", 3, "netherite", 8);

	private final ModeSetting choice = mode("choice", "Auswahl", "Ein Schwert für alles", "Je nach Material ein anderes", "Nach jedem Kill ein anderes");
	private final ModeSetting design = mode("design", "Schwert", NAMES);
	private final NumberSetting size = number("size", "Größe (%)", 100, 60, 160, 5);
	private final ThemedColor color = themedColor();
	private final ModeSetting blade = mode("blade", "An der Klinge", "Nichts", "Funken", "Flammen", "Schneeflocken", "Kirschblüten", "Blitze", "Herzen", "Sterne", "Seelen-Nebel");
	private final BoolSetting shine = bool("shine", "Klinge leuchtet und pulsiert", false);
	private final BoolSetting axes = bool("axes", "Auch für Äxte", false);
	private final BoolSetting maces = bool("maces", "Auch für Streitkolben", false);
	private final BoolSetting everyone = bool("everyone", "Auch bei anderen Spielern", false);
	private final BoolSetting icon = bool("icon", "Auch als Symbol im Inventar", true);
	private final Identifier[] icons = Arrays.stream(MODELS).map(model -> NovaClient.id(model.name().toLowerCase(Locale.ROOT))).toArray(Identifier[]::new);
	private int shift;

	public SwordsModule() {
		super("swords", "Sword Models", Category.COSMETICS, "14 3D-Waffen (Katana, Laserschwert, Dämonenschwert, Sense …) mit Flammen, Blitzen oder Kirschblüten an der Klinge.");
		design.showIf(() -> choice.index() != 1);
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

	public void onKill() {
		shift++;
	}

	private int index(ItemStack stack) {
		if (choice.index() == 1) {
			String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
			return MATERIALS.getOrDefault(name.substring(0, Math.max(0, name.indexOf('_'))), design.index());
		}
		return (design.index() + (choice.index() == 2 ? shift : 0)) % MODELS.length;
	}

	private boolean fits(ItemStack stack, Identifier original) {
		// Models a server gives its own items stay as they are.
		return isEnabled() && original.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
				&& (stack.is(ItemTags.SWORDS) || axes.on() && stack.is(ItemTags.AXES) || maces.on() && stack.is(Items.MACE));
	}

	/** The model that replaces the item in a hand, or null. */
	public Model3d modelFor(ItemStack stack, Identifier original, ItemOwner owner) {
		if (!fits(stack, original) || !everyone.on() && owner != Minecraft.getInstance().player) {
			return null;
		}
		return MODELS[index(stack)];
	}

	/** The flat picture for inventories and dropped items. */
	public Identifier icon(ItemStack stack, Identifier original) {
		return icon.on() && fits(stack, original) ? icons[index(stack)] : original;
	}

	/** Light and small things along the blade. @param place of the model, which stands upright on its grip */
	public void drawBlade(WorldCanvas canvas, Matrix4f place) {
		if (blade.index() == 0 && !shine.on()) {
			return;
		}
		float time = AnimationManager.time();
		float scale = place.getScale(new Vector3f()).y;
		Vec3 camera = canvas.camera();
		Vector3f up = canvas.up();
		int main = color.argb();
		Vector3f spot = new Vector3f();
		if (shine.on()) {
			float beat = 0.65F + 0.35F * Mth.sin(time * 3.4F);
			for (int i = 0; i < 6; i++) {
				place.transformPosition(spot.set(0, 0.45F + i * 0.18F, 0));
				canvas.billboard(Shape.GLOW, camera.x + spot.x, camera.y + spot.y, camera.z + spot.z, 0.26F * scale, 0, Colors.fade(main, 0.30F * beat), 1, 0.1F, 0, 0);
			}
		}
		if (blade.index() == 0) {
			return;
		}
		if (blade.index() == 5) {
			lightning(canvas, place, camera, scale, time, main);
			return;
		}
		Shape shape = switch (blade.index()) {
			case 2 -> Shape.FLAME;
			case 3 -> Shape.SNOW;
			case 4 -> Shape.PETAL;
			case 6 -> Shape.HEART;
			case 7 -> Shape.STAR;
			case 8 -> Shape.SMOKE;
			default -> Shape.SPARK;
		};
		int first = switch (blade.index()) {
			case 2 -> 0xFFFFC04D;
			case 3 -> 0xFFE8FAFF;
			case 4 -> 0xFFFFA8C8;
			case 6 -> 0xFFFF4D78;
			case 7 -> 0xFFFFD65A;
			case 8 -> Colors.fade(main, 0.5F);
			default -> 0xFFFFFFFF;
		};
		int second = switch (blade.index()) {
			case 2 -> 0xFFFF3D1F;
			case 4 -> 0xFFFFD0E0;
			case 6 -> 0xFFFF8FB0;
			case 7 -> 0xFFFFB13D;
			case 8 -> Colors.fade(main, 0.15F);
			default -> main;
		};
		boolean rises = blade.index() == 2 || blade.index() == 8;
		for (int i = 0; i < 18; i++) {
			float age = (time * (0.55F + 0.05F * (i % 5)) + i * 0.381F) % 1;
			float along = 0.42F + 1.0F * (i * 0.618F % 1);
			float angle = i * 2.4F + time * 0.7F;
			float away = rises ? 0.035F : 0.045F + age * 0.10F;
			place.transformPosition(spot.set(Mth.cos(angle) * away, along, Mth.sin(angle) * away));
			float lift = (rises ? 0.24F : -0.14F) * age * scale;
			float big = (blade.index() == 8 ? 0.11F : blade.index() == 2 ? 0.070F : 0.040F) * scale * Mth.sin(age * Mth.PI);
			canvas.billboard(shape, camera.x + spot.x + up.x * lift, camera.y + spot.y + up.y * lift, camera.z + spot.z + up.z * lift, big, shape == Shape.FLAME ? 0 : age * 3 + i,
					Colors.fade(Colors.mix(first, second, age), Math.min(1, (1 - age) * 2)), 1, 0, 0, i + time * 1.5F);
		}
	}

	/** Small flashes that jump along the steel, new ones eighteen times a second. */
	private void lightning(WorldCanvas canvas, Matrix4f place, Vec3 camera, float scale, float time, int main) {
		Random random = new Random((long) (time * 18));
		Vector3f spot = new Vector3f();
		for (int bolt = 0; bolt < 2; bolt++) {
			Vec3 before = null;
			for (int i = 0; i <= 9; i++) {
				place.transformPosition(spot.set((random.nextFloat() - 0.5F) * 0.15F, 0.40F + i * 0.115F, (random.nextFloat() - 0.5F) * 0.15F));
				Vec3 at = camera.add(spot.x, spot.y, spot.z);
				if (before != null) {
					canvas.ribbon(before, at, 0.016F * scale, 0.016F * scale, Colors.fade(main, 0.45F), Colors.fade(main, 0.45F), 1);
					canvas.ribbon(before, at, 0.005F * scale, 0.005F * scale, 0xFFFFFFFF, 0xFFFFFFFF, 1);
				}
				before = at;
			}
		}
	}
}
