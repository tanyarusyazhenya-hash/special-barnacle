package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.EspLine;
import dev.aurora.render.LineProvider;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.ColorSetting;
import dev.aurora.setting.ModeSetting;
import dev.aurora.setting.NumberSetting;
import dev.aurora.util.VisualColor;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Cosmetics drawn with glowing lines on top of players: Halo, Crown, Horns, Angel Wings, Devil Wings,
 * Tail. They are not real skin items, so only you see them. They follow the body direction and the
 * wings flap. Visible in third person and from Freecam.
 */
public class Cosmetics extends Module implements LineProvider {
	public final ModeSetting item = add(new ModeSetting("Cosmetic", "Angel Wings", "Halo", "Crown", "Horns", "Angel Wings",
		"Devil Wings", "Tail", "Halo + Wings"));
	public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.5, 2.0, 0.1));
	public final NumberSetting width = add(new NumberSetting("Line Width", 1.6, 0.5, 4.0, 0.1));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.9, 0.1, 1.0, 0.05));
	public final BoolSetting flap = add(new BoolSetting("Flap Wings", true));
	public final ModeSetting colorMode = add(VisualColor.mode());
	public final ColorSetting staticColor = add(new ColorSetting("Static Color", 0xFFFFFF));
	public final BoolSetting self = add(new BoolSetting("Yourself", true));
	public final BoolSetting others = add(new BoolSetting("Other Players", false));

	private static final double[][] WING = {
		// {tipX (out), tipY (up from shoulder), tipZ (back)}
		{1.35, 0.55, 0.30}, {1.45, 0.20, 0.32}, {1.35, -0.15, 0.30}, {1.10, -0.45, 0.28}, {0.75, -0.65, 0.25}
	};

	public Cosmetics() {
		super("Cosmetics", "Halo, crown, horns, wings and tail drawn on players", Category.RENDER);
		staticColor.visibleWhen(() -> colorMode.is("Static"));
		flap.visibleWhen(() -> item.get().contains("Wings"));
	}

	@Override
	public String info() {
		return item.get();
	}

	@Override
	public void collectLines(List<EspLine> out, Vec3 start) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return;
		}
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		boolean firstPerson = mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() == mc.player;
		for (Player p : mc.level.players()) {
			boolean mine = p == mc.player;
			if (mine ? (!self.value || firstPerson) : !others.value) {
				continue;
			}
			Frame f = new Frame(p, partial);
			String it = item.get();
			if (it.equals("Halo") || it.equals("Halo + Wings")) {
				halo(out, f);
			}
			if (it.equals("Crown")) {
				crown(out, f);
			}
			if (it.equals("Horns")) {
				horns(out, f);
			}
			if (it.contains("Wings")) {
				wings(out, f, it.equals("Devil Wings"));
			}
			if (it.equals("Tail")) {
				tail(out, f);
			}
		}
	}

	/** Local coordinate frame of a player: x right, y up, z backwards. */
	private final class Frame {
		final double bx, by, bz;
		final Vec3 right, back;

		Frame(Player p, float partial) {
			bx = Mth.lerp(partial, p.xo, p.getX());
			by = Mth.lerp(partial, p.yo, p.getY()) - (p.isCrouching() ? 0.15 : 0);
			bz = Mth.lerp(partial, p.zo, p.getZ());
			double yaw = Math.toRadians(Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot));
			Vec3 forward = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
			right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
			back = forward.scale(-1);
		}

		Vec3 at(double x, double y, double z) {
			double s = scale.value;
			return new Vec3(bx + right.x * x * s + back.x * z * s, by + y * s, bz + right.z * x * s + back.z * z * s);
		}
	}

	private void line(List<EspLine> out, Vec3 a, Vec3 b, float t) {
		out.add(new EspLine(a, b, VisualColor.pick(colorMode, staticColor, t), opacity.f(), width.f(), true));
	}

	private void halo(List<EspLine> out, Frame f) {
		int seg = 28;
		double y = 2.15;
		for (int i = 0; i < seg; i++) {
			double a1 = Math.PI * 2 * i / seg;
			double a2 = Math.PI * 2 * (i + 1) / seg;
			line(out, f.at(Math.cos(a1) * 0.32, y, Math.sin(a1) * 0.32), f.at(Math.cos(a2) * 0.32, y, Math.sin(a2) * 0.32),
				i / (float) seg);
		}
	}

	private void crown(List<EspLine> out, Frame f) {
		int n = 8;
		double y = 1.95;
		for (int i = 0; i < n; i++) {
			double a1 = Math.PI * 2 * i / n;
			double a2 = Math.PI * 2 * (i + 1) / n;
			Vec3 b1 = f.at(Math.cos(a1) * 0.3, y, Math.sin(a1) * 0.3);
			Vec3 b2 = f.at(Math.cos(a2) * 0.3, y, Math.sin(a2) * 0.3);
			Vec3 tip = f.at(Math.cos(a1) * 0.3, y + 0.22, Math.sin(a1) * 0.3);
			line(out, b1, b2, i / (float) n);
			line(out, b1, tip, i / (float) n);
			Vec3 mid = f.at(Math.cos((a1 + a2) / 2) * 0.3, y + 0.08, Math.sin((a1 + a2) / 2) * 0.3);
			line(out, tip, mid, i / (float) n);
			line(out, mid, f.at(Math.cos(a2) * 0.3, y + 0.22, Math.sin(a2) * 0.3), i / (float) n);
		}
	}

	private void horns(List<EspLine> out, Frame f) {
		for (int side = -1; side <= 1; side += 2) {
			Vec3 prev = f.at(side * 0.22, 1.98, 0.0);
			for (int i = 1; i <= 6; i++) {
				double t = i / 6.0;
				Vec3 cur = f.at(side * (0.22 + 0.18 * Math.sin(t * 1.6)), 1.98 + 0.34 * t, -0.12 * t);
				line(out, prev, cur, (float) t);
				prev = cur;
			}
		}
	}

	private void wings(List<EspLine> out, Frame f, boolean devil) {
		double flapAngle = flap.value ? Math.sin(System.currentTimeMillis() / 260.0) * 0.18 : 0.0;
		for (int side = -1; side <= 1; side += 2) {
			double sh = 1.35;
			Vec3 shoulder = f.at(side * 0.12, sh, 0.16);
			Vec3 prevTip = null;
			for (int i = 0; i < WING.length; i++) {
				double[] w = WING[i];
				double ox = w[0] * (devil ? 1.15 : 1.0);
				double oy = w[1] + (devil ? 0.2 - i * 0.12 : 0.0);
				double c = Math.cos(flapAngle * side), s = Math.sin(flapAngle * side);
				double fx = ox * c - oy * s * 0.3;
				double fy = oy + ox * s * 0.6;
				Vec3 tip = f.at(side * (0.12 + fx), sh + fy, w[2] + 0.15);
				line(out, shoulder, tip, i / (float) WING.length);
				if (prevTip != null) {
					line(out, prevTip, tip, i / (float) WING.length);
				}
				prevTip = tip;
			}
			if (devil) {
				Vec3 up = f.at(side * 1.05, sh + 0.85, 0.3);
				line(out, shoulder, up, 0f);
			}
		}
	}

	private void tail(List<EspLine> out, Frame f) {
		double sway = Math.sin(System.currentTimeMillis() / 400.0) * 0.12;
		Vec3 prev = f.at(0, 0.85, 0.15);
		for (int i = 1; i <= 10; i++) {
			double t = i / 10.0;
			Vec3 cur = f.at(Math.sin(t * 3.0) * 0.1 + sway * t, 0.85 - 0.25 * Math.sin(t * 1.8) + 0.2 * t * t, 0.15 + t * 0.7);
			line(out, prev, cur, (float) t);
			prev = cur;
		}
	}
}
