package dev.aurora.module;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import dev.aurora.module.impl.AutoAnchor;
import dev.aurora.module.impl.AutoCrystal;
import dev.aurora.module.impl.KillAura;
import dev.aurora.module.impl.AutoReconnect;
import dev.aurora.module.impl.AutoSprint;
import dev.aurora.module.impl.Fly;
import dev.aurora.module.impl.Speed;
import dev.aurora.module.impl.Step;
import dev.aurora.module.impl.NoFall;
import dev.aurora.module.impl.ElytraFly;
import dev.aurora.module.impl.AutoLog;
import dev.aurora.module.impl.AutoTotem;
import dev.aurora.module.impl.ChinaHat;
import dev.aurora.module.impl.BaseFinder;
import dev.aurora.module.impl.ClickPearl;
import dev.aurora.module.impl.Xray;
import dev.aurora.module.impl.HoleEsp;
import dev.aurora.module.impl.JumpCircles;
import dev.aurora.module.impl.Trail;
import dev.aurora.module.impl.MaceAura;
import dev.aurora.module.impl.FriendAlert;
import dev.aurora.module.impl.Macros;
import dev.aurora.module.impl.Particles;
import dev.aurora.module.impl.CustomCrosshair;
import dev.aurora.module.impl.PopCounter;
import dev.aurora.module.impl.FpsBoost;
import dev.aurora.module.impl.Cosmetics;
import dev.aurora.module.impl.AntiBot;
import dev.aurora.module.impl.AutoPotion;
import dev.aurora.module.impl.AutoEat;
import dev.aurora.module.impl.AutoArmor;
import dev.aurora.module.impl.ChestStealer;
import dev.aurora.module.impl.GlowEsp;
import dev.aurora.module.impl.TargetEsp;
import dev.aurora.module.impl.BowHelper;
import dev.aurora.module.impl.Nuker;
import dev.aurora.module.impl.TimeChanger;
import dev.aurora.module.impl.TriggerBot;
import dev.aurora.module.impl.Hitboxes;
import dev.aurora.module.impl.TargetAura;
import dev.aurora.module.impl.Predictions;
import dev.aurora.module.impl.TargetHud;
import dev.aurora.module.impl.BlockFinder;
import dev.aurora.module.impl.EntityESP;
import dev.aurora.module.impl.Freecam;
import dev.aurora.module.impl.Friends;
import dev.aurora.module.impl.Fullbright;
import dev.aurora.module.impl.HudModule;
import dev.aurora.module.impl.InterfaceModule;
import dev.aurora.module.impl.Nametags;
import dev.aurora.module.impl.PlayerESP;
import dev.aurora.module.impl.SpawnerFinder;
import dev.aurora.module.impl.StorageFinder;
import dev.aurora.module.impl.Tracers;
import dev.aurora.module.impl.Waypoints;
import dev.aurora.module.impl.Zoom;
import dev.aurora.render.EspBox;
import dev.aurora.render.EspLine;
import dev.aurora.render.EspProvider;
import dev.aurora.render.LineProvider;
import dev.aurora.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final List<Module> MODULES = new ArrayList<>();

	public static StorageFinder storageFinder;
	public static SpawnerFinder spawnerFinder;
	public static PlayerESP playerEsp;
	public static EntityESP entityEsp;
	public static BlockFinder blockFinder;
	public static Tracers tracers;
	public static Nametags nametags;
	public static Waypoints waypoints;
	public static Fullbright fullbright;
	public static Zoom zoom;
	public static BaseFinder baseFinder;
	public static Xray xray;
	public static HoleEsp holeEsp;
	public static Trail trail;
	public static JumpCircles jumpCircles;
	public static ChinaHat chinaHat;
	public static MaceAura maceAura;
	public static FriendAlert friendAlert;
	public static Macros macros;
	public static Particles particles;
	public static TriggerBot triggerBot;
	public static PopCounter popCounter;
	public static TimeChanger timeChanger;
	public static FpsBoost fpsBoost;
	public static Nuker nuker;
	public static AntiBot antiBot;
	public static AutoPotion autoPotion;
	public static AutoEat autoEat;
	public static AutoArmor autoArmor;
	public static ChestStealer chestStealer;
	public static GlowEsp glowEsp;
	public static TargetEsp targetEsp;
	public static BowHelper bowHelper;
	public static Cosmetics cosmetics;
	public static CustomCrosshair crosshair;
	public static TargetAura targetAura;
	public static Hitboxes hitboxes;
	public static Predictions predictions;
	public static TargetHud targetHud;
	public static ClickPearl clickPearl;
	public static Freecam freecam;
	public static AutoSprint autoSprint;
	public static Fly fly;
	public static Speed speed;
	public static Step step;
	public static NoFall noFall;
	public static ElytraFly elytraFly;
	public static AutoLog autoLog;
	public static AutoTotem autoTotem;
	public static KillAura killAura;
	public static AutoCrystal autoCrystal;
	public static AutoAnchor autoAnchor;
	public static AutoReconnect autoReconnect;
	public static Friends friends;
	public static HudModule hud;
	public static InterfaceModule ui;

	private ModuleManager() {}

	public static void init() {
		storageFinder = new StorageFinder();
		spawnerFinder = new SpawnerFinder();
		playerEsp = new PlayerESP();
		entityEsp = new EntityESP();
		blockFinder = new BlockFinder();
		tracers = new Tracers();
		nametags = new Nametags();
		waypoints = new Waypoints();
		fullbright = new Fullbright();
		zoom = new Zoom();
		baseFinder = new BaseFinder();
		xray = new Xray();
		holeEsp = new HoleEsp();
		trail = new Trail();
		jumpCircles = new JumpCircles();
		chinaHat = new ChinaHat();
		maceAura = new MaceAura();
		friendAlert = new FriendAlert();
		macros = new Macros();
		particles = new Particles();
		triggerBot = new TriggerBot();
		popCounter = new PopCounter();
		timeChanger = new TimeChanger();
		fpsBoost = new FpsBoost();
		nuker = new Nuker();
		antiBot = new AntiBot();
		autoPotion = new AutoPotion();
		autoEat = new AutoEat();
		autoArmor = new AutoArmor();
		chestStealer = new ChestStealer();
		glowEsp = new GlowEsp();
		targetEsp = new TargetEsp();
		bowHelper = new BowHelper();
		cosmetics = new Cosmetics();
		crosshair = new CustomCrosshair();
		targetAura = new TargetAura();
		hitboxes = new Hitboxes();
		predictions = new Predictions();
		targetHud = new TargetHud();
		clickPearl = new ClickPearl();
		freecam = new Freecam();
		autoSprint = new AutoSprint();
		fly = new Fly();
		speed = new Speed();
		step = new Step();
		noFall = new NoFall();
		elytraFly = new ElytraFly();
		autoLog = new AutoLog();
		autoTotem = new AutoTotem();
		killAura = new KillAura();
		autoCrystal = new AutoCrystal();
		autoAnchor = new AutoAnchor();
		autoReconnect = new AutoReconnect();
		friends = new Friends();
		hud = new HudModule();
		ui = new InterfaceModule();

		MODULES.add(storageFinder);
		MODULES.add(spawnerFinder);
		MODULES.add(playerEsp);
		MODULES.add(entityEsp);
		MODULES.add(blockFinder);
		MODULES.add(xray);
		MODULES.add(baseFinder);
		MODULES.add(tracers);
		MODULES.add(holeEsp);
		MODULES.add(trail);
		MODULES.add(jumpCircles);
		MODULES.add(chinaHat);
		MODULES.add(particles);
		MODULES.add(timeChanger);
		MODULES.add(fpsBoost);
		MODULES.add(nuker);
		MODULES.add(antiBot);
		MODULES.add(autoPotion);
		MODULES.add(autoEat);
		MODULES.add(autoArmor);
		MODULES.add(chestStealer);
		MODULES.add(glowEsp);
		MODULES.add(targetEsp);
		MODULES.add(bowHelper);
		MODULES.add(cosmetics);
		MODULES.add(crosshair);
		MODULES.add(hitboxes);
		MODULES.add(predictions);
		MODULES.add(nametags);
		MODULES.add(waypoints);
		MODULES.add(fullbright);
		MODULES.add(zoom);
		MODULES.add(freecam);
		MODULES.add(autoSprint);
		MODULES.add(fly);
		MODULES.add(speed);
		MODULES.add(step);
		MODULES.add(noFall);
		MODULES.add(elytraFly);
		MODULES.add(autoLog);
		MODULES.add(macros);
		MODULES.add(autoTotem);
		MODULES.add(killAura);
		MODULES.add(maceAura);
		MODULES.add(triggerBot);
		MODULES.add(popCounter);
		MODULES.add(targetAura);
		MODULES.add(clickPearl);
		MODULES.add(autoCrystal);
		MODULES.add(autoAnchor);
		MODULES.add(autoReconnect);
		MODULES.add(friends);
		MODULES.add(friendAlert);
		MODULES.add(hud);
		MODULES.add(targetHud);
		MODULES.add(ui);

		// Every toggleable module gets a keybind row at the bottom of its settings.
		for (Module m : MODULES) {
			if (m.hasToggle()) {
				m.settings.add(m.bind);
			}
		}
	}

	public static List<Module> all() {
		return MODULES;
	}

	public static List<Module> byCategory(Category category) {
		List<Module> out = new ArrayList<>();
		for (Module m : MODULES) {
			if (m.category == category) {
				out.add(m);
			}
		}
		return out;
	}

	/** Runs every rendered frame, before the world is drawn. */
	public static void frame(Minecraft mc) {
		zoom.frame(mc);
		freecam.frame(mc);
	}

	public static void tick(Minecraft mc) {
		zoom.installScrollHook();
		zoom.safetyCheck(mc);

		if (mc.screen == null) {
			for (Module m : MODULES) {
				if (!m.hasToggle() || m.bind.key < 0) {
					continue;
				}
				boolean down = InputConstants.isKeyDown(mc.getWindow(), m.bind.key);
				if (m.holdToActivate()) {
					if (down != m.isEnabled()) {
						m.setEnabled(down);
					}
				} else if (down && !m.keyWasDown) {
					m.toggle();
				}
				m.keyWasDown = down;
			}
		} else {
			// opening a screen while a hold-bind is down releases it
			for (Module m : MODULES) {
				if (m.hasToggle() && m.holdToActivate() && m.isEnabled()) {
					m.setEnabled(false);
				}
				m.keyWasDown = false;
			}
		}
		for (Module m : MODULES) {
			if (m.isEnabled()) {
				m.onTick(mc);
			}
		}
	}

	public static void collectEsp(List<EspBox> out) {
		for (Module m : MODULES) {
			if (m.isEnabled() && m instanceof EspProvider provider) {
				provider.collect(out);
			}
		}
	}

	public static void collectLines(List<EspLine> out, Vec3 start) {
		for (Module m : MODULES) {
			if (m.isEnabled() && m instanceof LineProvider provider) {
				provider.collectLines(out, start);
			}
		}
	}

	/** Undo temporary side effects (Zoom changes the FOV option) before the game closes. */
	public static void shutdown() {
		save();
		if (freecam != null) {
			freecam.setEnabled(false);
		}
		if (zoom != null) {
			zoom.setEnabled(false);
			zoom.restoreNow(Minecraft.getInstance());
		}
	}

	// ------------------------------------------------------------------ config + profiles

	private static Path configPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("aurora.json");
	}

	private static Path profilePath(String id) {
		return FabricLoader.getInstance().getConfigDir().resolve("aurora_profile_" + id + ".json");
	}

	public static void save() {
		saveTo(configPath());
	}

	public static void load() {
		loadFrom(configPath());
	}

	public static void saveProfile(String id) {
		saveTo(profilePath(id));
		notice("Profile " + id + " saved");
	}

	public static void loadProfile(String id) {
		if (!Files.exists(profilePath(id))) {
			notice("Profile " + id + " is empty");
			return;
		}
		loadFrom(profilePath(id));
		save();
		notice("Profile " + id + " loaded");
	}

	private static void notice(String text) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.displayClientMessage(Component.literal("§d[Aurora]§r " + text), true);
		}
	}

	private static void saveTo(Path path) {
		JsonObject root = new JsonObject();
		for (Module m : MODULES) {
			JsonObject mo = new JsonObject();
			mo.addProperty("enabled", m.persistEnabled() && m.isEnabled());
			JsonObject so = new JsonObject();
			for (Setting s : m.settings) {
				if (s.persistent()) {
					so.add(s.name, s.save());
				}
			}
			mo.add("settings", so);
			root.add(m.name, mo);
		}
		try {
			Files.writeString(path, GSON.toJson(root));
		} catch (IOException e) {
			System.err.println("[Aurora] Failed to save " + path + ": " + e.getMessage());
		}
	}

	private static void loadFrom(Path path) {
		if (!Files.exists(path)) {
			return;
		}
		try {
			JsonElement parsed = JsonParser.parseString(Files.readString(path));
			if (!parsed.isJsonObject()) {
				return;
			}
			JsonObject root = parsed.getAsJsonObject();
			for (Module m : MODULES) {
				if (!root.has(m.name)) {
					continue;
				}
				JsonObject mo = root.getAsJsonObject(m.name);
				if (mo.has("enabled")) {
					m.setEnabled(mo.get("enabled").getAsBoolean());
				}
				if (mo.has("settings")) {
					JsonObject so = mo.getAsJsonObject("settings");
					for (Setting s : m.settings) {
						if (s.persistent() && so.has(s.name)) {
							s.load(so.get(s.name));
						}
					}
				}
			}
		} catch (Exception e) {
			System.err.println("[Aurora] Failed to load " + path + ": " + e.getMessage());
		}
	}
}
