package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;

/**
 * Lowers a few video options that cost frames (entity shadows, biome blending,
 * entity draw distance) and puts your own values back when you turn it off.
 */
public class FpsBoost extends Module {
	public final BoolSetting shadows = add(new BoolSetting("Entity Shadows Off", true));
	public final BoolSetting blend = add(new BoolSetting("Biome Blend Off", true));
	public final NumberSetting entityDistance = add(new NumberSetting("Entity Distance %", 60, 50, 100, 10));

	public final BoolSetting capRender = add(new BoolSetting("Cap Render Distance", false));
	public final NumberSetting renderCap = add(new NumberSetting("Render Distance Cap", 10, 4, 32, 1));
	public final BoolSetting capSim = add(new BoolSetting("Cap Simulation Distance", true));
	public final NumberSetting simCap = add(new NumberSetting("Simulation Distance Cap", 6, 5, 32, 1));
	public final BoolSetting noBob = add(new BoolSetting("View Bobbing Off", false));

	private int oldRender;
	private int oldSim;
	private boolean oldBob;
	private boolean saved;
	private boolean oldShadows;
	private int oldBlend;
	private double oldEntity;

	public FpsBoost() {
		super("FpsBoost", "Lowers video options that cost FPS; restores them when off", Category.UTILITY);
		renderCap.visibleWhen(() -> capRender.value);
		simCap.visibleWhen(() -> capSim.value);
	}

	@Override
	protected void onEnable() {
		Minecraft mc = Minecraft.getInstance();
		var o = mc.options;
		oldShadows = o.entityShadows().get();
		oldBlend = o.biomeBlendRadius().get();
		oldEntity = o.entityDistanceScaling().get();
		oldRender = o.renderDistance().get();
		oldSim = o.simulationDistance().get();
		oldBob = o.bobView().get();
		saved = true;
	}

	@Override
	public void onTick(Minecraft mc) {
		var o = mc.options;
		if (shadows.value && o.entityShadows().get()) {
			o.entityShadows().set(false);
		}
		if (blend.value && o.biomeBlendRadius().get() != 0) {
			o.biomeBlendRadius().set(0);
		}
		if (capRender.value && o.renderDistance().get() > renderCap.i()) {
			o.renderDistance().set(renderCap.i());
		}
		if (capSim.value && o.simulationDistance().get() > simCap.i()) {
			o.simulationDistance().set(simCap.i());
		}
		if (noBob.value && o.bobView().get()) {
			o.bobView().set(false);
		}
		double scale = entityDistance.value / 100.0;
		if (Math.abs(o.entityDistanceScaling().get() - scale) > 0.01) {
			o.entityDistanceScaling().set(scale);
		}
	}

	@Override
	protected void onDisable() {
		if (!saved) {
			return;
		}
		saved = false;
		var o = Minecraft.getInstance().options;
		o.entityShadows().set(oldShadows);
		o.biomeBlendRadius().set(oldBlend);
		o.entityDistanceScaling().set(oldEntity);
		o.renderDistance().set(oldRender);
		o.simulationDistance().set(oldSim);
		o.bobView().set(oldBob);
	}
}
