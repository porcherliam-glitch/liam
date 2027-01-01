package de.novaclient.test;

import java.util.List;
import java.util.function.Predicate;

import de.novaclient.Modules;
import de.novaclient.fx.Combat;
import de.novaclient.fx.Fx;
import de.novaclient.fx.Model3d;
import de.novaclient.fx.Particles;
import de.novaclient.fx.SkyStyle;
import de.novaclient.fx.SoundFx;
import de.novaclient.module.Module;
import de.novaclient.setting.ModeSetting;
import de.novaclient.setting.Setting;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.zombie.Husk;

/** Switches on every visual effect in every variant; an effect that fails switches itself off, which is noticed here. */
@SuppressWarnings("UnstableApiUsage")
final class EffectsTest {
	private final ClientSmokeTest test;
	private final ClientGameTestContext context;
	private final TestInput input;

	EffectsTest(ClientSmokeTest test, ClientGameTestContext context) {
		this.test = test;
		this.context = context;
		this.input = context.getInput();
	}

	void skies() {
		prepare();
		look(0, -18);
		for (SkyStyle style : SkyStyle.values()) {
			mode(Modules.SKY, "style", style.title());
			context.runOnClient(c -> Modules.SKY.setEnabled(true));
			// Sun and black hole are in the north.
			look(style == SkyStyle.RETRO_SUN || style == SkyStyle.BLACK_HOLE ? 180 : 0, -18);
			context.waitTicks(3);
			shot("fx-sky-" + style.name().toLowerCase(java.util.Locale.ROOT));
		}
		works(Modules.SKY, "every sky");
		mode(Modules.SKY, "style", SkyStyle.DREAM.title());
		mode(Modules.SKY, "quality", "Niedrig");
		context.waitTicks(2);
		check(ClientSmokeTest.brightness(context.takeScreenshot("fx-sky-low")) > 60, "the sky also works in low quality");
		mode(Modules.SKY, "quality", "Hoch");
		mode(Modules.SKY, "style", SkyStyle.NEBULA.title());
		for (String type : List.of("Schnee", "Glühwürmchen", "Blütenblätter", "Sterne", "Herzen", "Blasen", "Glut")) {
			mode(Modules.WORLD_PARTICLES, "type", type);
			context.runOnClient(c -> Modules.WORLD_PARTICLES.setEnabled(true));
			context.waitTicks(3);
			if (!type.equals("Glut") && !type.equals("Sterne")) {
				long nanos = 0;
				for (int i = 0; i < 20; i++) {
					context.waitTick();
					nanos += context.computeOnClient(c -> Fx.nanos());
				}
				double millis = nanos / 20 / 1_000_000.0;
				int triangles = context.computeOnClient(c -> Fx.triangles());
				check(millis < 1.5 && triangles < 150_000, String.format("%s needs %.2f ms per frame (%d triangles)", type, millis, triangles));
				shot("fx-particles-" + type.replaceAll("[^A-Za-z]", "_"));
			}
		}
		works(Modules.WORLD_PARTICLES, "particles in the air");
		reset(Modules.WORLD_PARTICLES);
		reset(Modules.SKY);
		context.runOnClient(c -> Modules.FOG.setEnabled(true));
		context.waitTicks(3);
		shot("fx-fog");
		works(Modules.FOG, "colored fog");
		reset(Modules.FOG);
	}

	void worn() {
		prepare();
		context.runOnClient(c -> Modules.SKY.setEnabled(true));
		// Closer, to see the details
		context.runOnClient(c -> c.options.fov().set(40));
		camera(CameraType.THIRD_PERSON_FRONT);
		look(0, 8);
		for (String hat : List.of("Strohhut", "Krone", "Heiligenschein", "Hörner", "Katzenohren", "Zauberhut")) {
			mode(Modules.CHINA_HAT, "type", hat);
			context.runOnClient(c -> Modules.CHINA_HAT.setEnabled(true));
			context.waitTicks(2);
			shot("fx-hat-" + hat.replaceAll("[^A-Za-z]", "_"));
		}
		works(Modules.CHINA_HAT, "every hat");
		for (String pet : List.of("Geist", "Flamme", "Planet", "Kristall")) {
			mode(Modules.PET, "type", pet);
			context.runOnClient(c -> Modules.PET.setEnabled(true));
			context.waitTicks(3);
			shot("fx-pet-" + pet);
		}
		works(Modules.PET, "every companion");
		camera(CameraType.THIRD_PERSON_BACK);
		look(0, 12);
		for (String wings : List.of("Engel", "Drache", "Energie", "Energie-Drache")) {
			mode(Modules.WINGS, "type", wings);
			context.runOnClient(c -> Modules.WINGS.setEnabled(true));
			context.waitTicks(2);
			shot("fx-wings-" + wings);
		}
		works(Modules.WINGS, "every pair of wings");
		reset(Modules.WINGS);
		for (String cape : List.of("Nova", "Galaxie", "Polarlicht", "Drachenschuppen", "Kirschblüte", "Ozean", "Glut")) {
			mode(Modules.CAPE, "design", cape);
			context.runOnClient(c -> Modules.CAPE.setEnabled(true));
			context.waitTicks(1);
			if (List.of("Nova", "Drachenschuppen", "Kirschblüte").contains(cape)) {
				shot("fx-cape-" + cape.replaceAll("[^A-Za-z]", "_"));
			}
		}
		check(client(c -> c.player.getSkin().cape() != null && c.player.getSkin().cape().texturePath().getPath().equals("textures/cape/ember.png")), "the cape is worn");
		for (String trail : List.of("Lichtband", "Schweif", "Funken", "Sterne", "Herzen")) {
			mode(Modules.TRAIL, "type", trail);
			context.runOnClient(c -> Modules.TRAIL.setEnabled(true));
			mode(Modules.JUMP_CIRCLES, "type", trail.equals("Lichtband") ? "Magiekreis" : trail.equals("Schweif") ? "Ring" : "Welle");
			context.runOnClient(c -> Modules.JUMP_CIRCLES.setEnabled(true));
			input.holdKey(options -> options.keyUp);
			input.holdKey(options -> options.keyJump);
			context.waitTicks(14);
			shot("fx-trail-" + trail);
			input.releaseKey(options -> options.keyUp);
			input.releaseKey(options -> options.keyJump);
			test.home();
			context.waitTicks(6);
		}
		works(Modules.TRAIL, "every trail");
		works(Modules.JUMP_CIRCLES, "jump circles");
		for (Module module : List.of(Modules.CHINA_HAT, Modules.PET, Modules.CAPE, Modules.TRAIL, Modules.JUMP_CIRCLES)) {
			reset(module);
		}
		context.runOnClient(c -> c.options.fov().set(70));
		camera(CameraType.FIRST_PERSON);
	}

	void fights() {
		prepare();
		context.runOnClient(c -> {
			Modules.DAMAGE_NUMBERS.setEnabled(true);
			Modules.HIT_PARTICLES.setEnabled(true);
			Modules.HIT_SOUNDS.setEnabled(true);
			Modules.KILL_EFFECT.setEnabled(true);
			Modules.TARGET_RING.setEnabled(true);
			Modules.NAMETAGS.setEnabled(true);
		});
		context.runOnClient(c -> Modules.NAMETAGS.settings().stream().filter(s -> s.id().equals("mobs"))
				.forEach(s -> ((de.novaclient.setting.BoolSetting) s).set(true)));
		test.command("give @p minecraft:netherite_sword");
		// From further up, so that the ground around the opponent can be seen
		look(0, 18);
		List<String> hits = List.of("Herzen", "Kristalle", "Seelen", "Sterne", "Funken", "Blasen", "Würfel", "Schneeflocken", "Flammen", "Welle");
		List<String> kills = List.of("Blitz", "Seele", "Explosion", "Sternenregen", "Magiekreis");
		List<String> rings = List.of("Ring", "Magiekreis", "Lichter", "Kristall", "Rahmen");
		boolean numbers = false;
		boolean counted = true;
		boolean ring = true;
		for (int i = 0; i < 5; i++) {
			test.command("summon minecraft:husk 0.5 -60 3.2 {NoAI:1b,Silent:1b,Health:20f}");
			context.waitFor(c -> husk(c) != null);
			mode(Modules.TARGET_RING, "type", rings.get(i));
			mode(Modules.KILL_EFFECT, "type", kills.get(i));
			mode(Modules.HIT_PARTICLES, "type", hits.get(i));
			attack();
			context.waitTicks(3);
			ring &= client(c -> Combat.target() != null);
			numbers |= client(c -> Modules.DAMAGE_NUMBERS.shown() > 0);
			shot("fx-hit-" + i);
			mode(Modules.HIT_PARTICLES, "type", hits.get(i + 5));
			context.waitTicks(10);
			attack();
			context.waitTicks(5);
			shot("fx-hit-" + (i + 5));
			test.command("effect give @p minecraft:strength 5 20 true");
			context.waitTicks(12);
			attack();
			context.waitTicks(4);
			counted &= client(c -> Modules.KILL_EFFECT.shown() == 1);
			shot("fx-kill-" + i);
			test.command("effect clear @p");
			test.command("kill @e[type=minecraft:husk]");
			context.waitFor(c -> husk(c) == null);
		}
		check(ring, "the opponent is marked");
		check(numbers, "damage numbers appear");
		check(counted, "every kill is noticed");
		for (Module module : List.of(Modules.DAMAGE_NUMBERS, Modules.HIT_PARTICLES, Modules.HIT_SOUNDS, Modules.KILL_EFFECT, Modules.TARGET_RING, Modules.NAMETAGS)) {
			works(module, module.name());
			reset(module);
		}
		check(client(c -> Combat.target() == null), "the fight ends with the target");
	}

	void looks() {
		prepare();
		test.command("summon minecraft:husk 0.5 -60 4.5 {NoAI:1b,Silent:1b,Rotation:[180f,0f]}");
		test.command("summon minecraft:creeper 2.5 -60 5.5 {NoAI:1b,Silent:1b,Rotation:[160f,0f]}");
		test.command("item replace entity @p weapon.mainhand with minecraft:netherite_sword");
		context.waitFor(c -> husk(c) != null);
		look(-8, 4);
		context.waitTicks(10);
		context.runOnClient(c -> Modules.ESP.setEnabled(true));
		for (String style : List.of("Einfacher Umriss", "Leuchten", "Farbe", "Hologramm", "Nebel", "Glas", "Farbverlauf")) {
			mode(Modules.ESP, "style", style);
			if (!style.equals("Einfacher Umriss")) {
				mode(Modules.HAND_GLOW, "style", style.equals("Leuchten") ? "Nur Leuchten" : style);
				context.runOnClient(c -> Modules.HAND_GLOW.setEnabled(true));
			}
			context.waitTicks(2);
			shot("fx-glow-" + style.replaceAll("[^A-Za-z]", "_"));
		}
		works(Modules.ESP, "every ESP look");
		works(Modules.HAND_GLOW, "glowing hand");
		reset(Modules.ESP);
		reset(Modules.HAND_GLOW);
		context.runOnClient(c -> Modules.SKY.setEnabled(true));
		for (String look : List.of("Eigene Werte", "Kino", "Traum", "Schwarz-Weiß")) {
			mode(Modules.PICTURE, "look", look);
			context.runOnClient(c -> Modules.PICTURE.setEnabled(true));
			context.waitTicks(2);
			shot("fx-look-" + look.replaceAll("[^A-Za-z]", "_"));
		}
		works(Modules.PICTURE, "every picture look");
		reset(Modules.PICTURE);
		context.runOnClient(c -> Modules.MOTION_BLUR.setEnabled(true));
		for (int i = 0; i < 4; i++) {
			int angle = i * 12;
			context.runOnClient(c -> c.player.setYRot(angle));
			context.waitTick();
		}
		shot("fx-motion-blur");
		works(Modules.MOTION_BLUR, "motion blur");
		reset(Modules.MOTION_BLUR);
		reset(Modules.SKY);
		test.command("kill @e[type=!player]");

		look(0, 48);
		context.runOnClient(c -> Modules.BLOCK_OVERLAY.setEnabled(true));
		context.waitTicks(6);
		shot("fx-block");
		works(Modules.BLOCK_OVERLAY, "block frame");
		reset(Modules.BLOCK_OVERLAY);

		// Totems
		look(0, 5);
		context.runOnClient(c -> Modules.TOTEM.setEnabled(true));
		for (String totem : List.of("Geist", "Flamme", "Kristall", "Herz", "Stern", "Planet")) {
			mode(Modules.TOTEM, "design", totem);
			test.command("item replace entity @p weapon.mainhand with minecraft:totem_of_undying");
			context.waitTicks(8);
			if (totem.equals("Geist") || totem.equals("Herz")) {
				shot("fx-totem-" + totem);
			}
		}
		int before = context.computeOnClient(c -> Particles.count());
		test.command("damage @p 1000 minecraft:generic");
		context.waitTicks(8);
		check(context.computeOnClient(c -> Particles.count()) > before + 50, "the totem bursts in its own way");
		shot("fx-totem-pop");
		reset(Modules.TOTEM);
		context.waitTicks(40);

		// Swings
		test.command("item replace entity @p weapon.mainhand with minecraft:netherite_sword");
		context.runOnClient(c -> Modules.VIEW_MODEL.setEnabled(true));
		context.waitTicks(10);
		for (String swing : List.of("Ruhig", "Wischer", "Stoß", "Hacken", "Drehung", "Salto")) {
			mode(Modules.VIEW_MODEL, "swing", swing);
			input.pressMouse(0);
			context.waitTicks(3);
			if (swing.equals("Wischer") || swing.equals("Drehung")) {
				shot("fx-swing-" + swing);
			}
			context.waitTicks(6);
		}
		works(Modules.VIEW_MODEL, "swing animations");
		reset(Modules.VIEW_MODEL);
	}

	/** Every model and sound of the client exists and can be loaded. */
	void files() {
		context.runOnClient(c -> {
			for (String sound : List.of("menu.on", "menu.off", "menu.open", "menu.close", "menu.click", "menu.select", "menu.tick", "hit.click", "hit.bell", "hit.glass",
					"hit.bubble", "hit.laser", "hit.coin", "hit.bass", "hit.punch", "hit.pling", "hit.crystal", "kill")) {
				check(c.getSoundManager().getSoundEvent(de.novaclient.NovaClient.id(sound)) != null, "sound " + sound);
				SoundFx.play(sound, 0.2F, 1);
			}
			long missing = java.util.Arrays.stream(Model3d.values()).filter(model -> EffectsTest.class.getResource(
					"/assets/novaclient/models3d/" + model.name().toLowerCase(java.util.Locale.ROOT) + ".mesh") == null).count();
			check(missing == 0, "all 3D models are there");
		});
	}

	// Helpers

	private void prepare() {
		test.home();
		test.command("time set noon");
		context.runOnClient(c -> Modules.all().forEach(Module::restoreDefaults));
		context.waitTicks(4);
	}

	private void look(float yaw, float pitch) {
		context.runOnClient(c -> {
			c.player.setYRot(yaw);
			c.player.setXRot(pitch);
			c.player.yBodyRot = yaw;
			c.player.yHeadRot = yaw;
		});
	}

	private void camera(CameraType type) {
		context.runOnClient(c -> c.options.setCameraType(type));
	}

	private void attack() {
		context.runOnClient(c -> {
			Entity target = husk(c);
			if (target != null) {
				c.gameMode.attack(c.player, target);
				c.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
			}
		});
	}

	private static Husk husk(Minecraft client) {
		for (Entity entity : client.level.entitiesForRendering()) {
			if (entity instanceof Husk husk && husk.isAlive()) {
				return husk;
			}
		}
		return null;
	}

	private void mode(Module module, String id, String option) {
		context.runOnClient(c -> {
			ModeSetting mode = (ModeSetting) module.settings().stream().filter((Setting<?> setting) -> setting.id().equals(id)).findFirst().orElseThrow();
			if (!mode.options().contains(option)) {
				throw new AssertionError(module.id() + " has no " + option);
			}
			mode.set(option);
		});
	}

	private void works(Module module, String what) {
		check(client(c -> module.isEnabled()), what + " works (" + context.computeOnClient(c -> Fx.shapes()) + " shapes)");
	}

	private void reset(Module module) {
		context.runOnClient(c -> module.restoreDefaults());
	}

	private boolean client(Predicate<Minecraft> condition) {
		return context.computeOnClient(condition::test);
	}

	private void check(boolean condition, String what) {
		test.check(condition, what);
	}

	private void shot(String name) {
		context.takeScreenshot(name);
	}
}
