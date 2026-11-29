package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.render.EspLine;
import dev.aurora.render.LineProvider;
import dev.aurora.setting.ColorSetting;
import dev.aurora.setting.ModeSetting;
import dev.aurora.setting.NumberSetting;
import dev.aurora.util.VisualColor;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** A ring (or spinning marker) around the entity under your crosshair; it moves up and down along the body. */
public class TargetEsp extends Module implements LineProvider {
	public final ModeSetting style = add(new ModeSetting("Style", "Ring", "Ring", "Double Ring", "Spinner"));
	public final NumberSetting width = add(new NumberSetting("Line Width", 2.0, 0.5, 5.0, 0.25));
	public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.95, 0.1, 1.0, 0.05));
	public final ModeSetting colorMode = add(VisualColor.mode());
	public final ColorSetting staticColor = add(new ColorSetting("Static Color", 0xFF4D4D));

	private LivingEntity shown;
	private long lastSeen;

	public TargetEsp() {
		super("TargetEsp", "Ring around the entity you look at", Category.RENDER);
		staticColor.visibleWhen(() -> colorMode.is("Static"));
	}

	@Override
	public void collectLines(List<EspLine> out, Vec3 start) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return;
		}
		if (mc.crosshairPickEntity instanceof LivingEntity le && le.isAlive()) {
			shown = le;
			lastSeen = System.currentTimeMillis();
		}
		if (shown == null || !shown.isAlive() || System.currentTimeMillis() - lastSeen > 2500) {
			shown = null;
			return;
		}
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		double x = Mth.lerp(partial, shown.xo, shown.getX());
		double y = Mth.lerp(partial, shown.yo, shown.getY());
		double z = Mth.lerp(partial, shown.zo, shown.getZ());
		double h = shown.getBbHeight();
		double r = shown.getBbWidth() * 0.85 + 0.15;
		long t = System.currentTimeMillis();
		double wave = (Math.sin(t / 450.0) + 1) / 2.0;
		int seg = 32;
		if (style.is("Spinner")) {
			double a0 = t / 300.0;
			for (int k = 0; k < 4; k++) {
				double a = a0 + k * Math.PI / 2;
				double yy = y + h * wave;
				Vec3 p1 = new Vec3(x + Math.cos(a) * r, yy, z + Math.sin(a) * r);
				Vec3 p2 = new Vec3(x + Math.cos(a + 0.5) * r, yy, z + Math.sin(a + 0.5) * r);
				out.add(new EspLine(p1, p2, VisualColor.pick(colorMode, staticColor, k / 4f), opacity.f(), width.f() * 1.5f, true));
			}
			return;
		}
		ring(out, x, y + h * wave, z, r);
		if (style.is("Double Ring")) {
			ring(out, x, y + h * (1 - wave), z, r);
		}
	}

	private void ring(List<EspLine> out, double x, double y, double z, double r) {
		int seg = 32;
		for (int i = 0; i < seg; i++) {
			double a1 = Math.PI * 2 * i / seg;
			double a2 = Math.PI * 2 * (i + 1) / seg;
			out.add(new EspLine(new Vec3(x + Math.cos(a1) * r, y, z + Math.sin(a1) * r),
				new Vec3(x + Math.cos(a2) * r, y, z + Math.sin(a2) * r),
				VisualColor.pick(colorMode, staticColor, i / (float) seg), opacity.f(), width.f(), true));
		}
	}
}
