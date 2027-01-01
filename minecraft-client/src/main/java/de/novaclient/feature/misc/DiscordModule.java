package de.novaclient.feature.misc;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.ByteChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

import com.google.gson.JsonObject;
import de.novaclient.NovaClient;
import de.novaclient.module.Category;
import de.novaclient.module.Module;
import de.novaclient.setting.BoolSetting;
import de.novaclient.setting.TextSetting;
import de.novaclient.ui.component.Toasts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/** Tells the Discord program on this computer what you play. Needs the number of an application of your own. */
public final class DiscordModule extends Module {
	private final TextSetting application = text("application", "Application ID", "", "Nummer von discord.com/developers");
	private final TextSetting details = text("details", "Erste Zeile", "NOVA Client", "NOVA Client");
	private final BoolSetting server = bool("server", "Server anzeigen", false);
	private final long start = System.currentTimeMillis() / 1000;
	private Thread worker;

	public DiscordModule() {
		super("discord", "Discord Activity", Category.MISC, "Zeigt in Discord an, dass du mit NOVA spielst. Braucht eine eigene Application ID.");
	}

	@Override
	public void onTick(Minecraft client) {
		if (worker != null && worker.isAlive() || application.get().isBlank()) {
			return;
		}
		if (!application.get().trim().matches("\\d{15,22}")) {
			Toasts.error(name(), "Die Application ID besteht nur aus Ziffern");
			setEnabled(false);
			return;
		}
		String id = application.get().trim();
		worker = new Thread(() -> run(id), "NOVA Discord");
		worker.setDaemon(true);
		worker.start();
	}

	@Override
	protected void onDisable(Minecraft client) {
		if (worker != null) {
			worker.interrupt();
			worker = null;
		}
	}

	/** One message: two numbers (kind and length) in front of a text in JSON. */
	public static byte[] message(int kind, JsonObject content) {
		byte[] text = content.toString().getBytes(StandardCharsets.UTF_8);
		return ByteBuffer.allocate(8 + text.length).order(ByteOrder.LITTLE_ENDIAN).putInt(kind).putInt(text.length).put(text).array();
	}

	private JsonObject activity() {
		Minecraft client = Minecraft.getInstance();
		JsonObject times = new JsonObject();
		times.addProperty("start", start);
		JsonObject activity = new JsonObject();
		activity.addProperty("details", details.get().isBlank() ? "NOVA Client" : details.get());
		ServerData data = client.getCurrentServer();
		activity.addProperty("state", client.level == null ? "Im Hauptmenü" : data == null ? "Einzelspieler" : server.on() ? data.ip : "Mehrspieler");
		activity.add("timestamps", times);
		JsonObject arguments = new JsonObject();
		arguments.addProperty("pid", ProcessHandle.current().pid());
		arguments.add("activity", activity);
		JsonObject command = new JsonObject();
		command.addProperty("cmd", "SET_ACTIVITY");
		command.addProperty("nonce", UUID.randomUUID().toString());
		command.add("args", arguments);
		return command;
	}

	private void run(String id) {
		JsonObject hello = new JsonObject();
		hello.addProperty("v", 1);
		hello.addProperty("client_id", id);
		try (ByteChannel discord = open()) {
			discord.write(ByteBuffer.wrap(message(0, hello)));
			while (isEnabled()) {
				discord.write(ByteBuffer.wrap(message(1, activity())));
				Thread.sleep(15_000);
			}
		} catch (IOException exception) {
			NovaClient.LOGGER.info("Discord is not reachable: {}", exception.getMessage());
			pause();
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	/** Without Discord a new try every minute is enough. */
	private static void pause() {
		try {
			Thread.sleep(60_000);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	private static ByteChannel open() throws IOException {
		IOException last = new IOException("no connection");
		for (int i = 0; i < 10; i++) {
			try {
				if (System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win")) {
					return new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw").getChannel();
				}
				String folder = System.getenv().getOrDefault("XDG_RUNTIME_DIR", System.getProperty("java.io.tmpdir"));
				return SocketChannel.open(UnixDomainSocketAddress.of(Path.of(folder, "discord-ipc-" + i)));
			} catch (IOException exception) {
				last = exception;
			}
		}
		throw last;
	}
}
