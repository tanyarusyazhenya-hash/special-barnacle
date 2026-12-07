package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Walk up full blocks without jumping by raising the step height. */
public class Step extends Module {
	public final NumberSetting height = add(new NumberSetting("Height", 1.0, 0.6, 2.5, 0.1));
	private boolean changed;

	public Step() {
		super("Step", "Step up blocks without jumping", Category.UTILITY);
	}

	@Override
	public void onTick(Minecraft mc) {
		var p = mc.player;
		if (p == null) {
			return;
		}
		var attr = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT);
		if (attr != null && Math.abs(attr.getBaseValue() - height.value) > 0.01) {
			attr.setBaseValue(height.value);
			changed = true;
		}
	}

	@Override
	protected void onDisable() {
		var p = Minecraft.getInstance().player;
		if (p != null && changed) {
			var attr = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT);
			if (attr != null) {
				attr.setBaseValue(0.6);
			}
		}
		changed = false;
	}
}
