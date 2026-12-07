package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import dev.aurora.setting.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Leaves the server when your health drops too low. */
public class AutoLog extends Module {
	public final NumberSetting health = add(new NumberSetting("Health", 6, 1, 19, 1));
	public final BoolSetting totemCheck = add(new BoolSetting("Only Without Totem", true));

	public AutoLog() {
		super("AutoLog", "Disconnects at low health", Category.UTILITY);
	}

	@Override
	public void onTick(Minecraft mc) {
		var p = mc.player;
		if (p == null || p.connection == null || !p.isAlive()) {
			return;
		}
		if (p.getHealth() > health.value) {
			return;
		}
		if (totemCheck.value && (p.getOffhandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING)
			|| p.getMainHandItem().is(net.minecraft.world.item.Items.TOTEM_OF_UNDYING))) {
			return;
		}
		setEnabled(false);
		p.connection.getConnection().disconnect(net.minecraft.network.chat.Component.literal("AutoLog: health " + (int) p.getHealth()));
	}
}
