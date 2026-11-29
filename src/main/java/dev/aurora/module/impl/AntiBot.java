package dev.aurora.module.impl;

import dev.aurora.module.Category;
import dev.aurora.module.Module;
import dev.aurora.setting.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Tells real players from fake ones (NPCs, decoys, anti-cheat bots). Combat modules skip players that
 * are not in the server's tab list, so they stop hitting dummies. Servers that hide real players from
 * the tab list will need this off.
 */
public class AntiBot extends Module {
	public final BoolSetting tabList = add(new BoolSetting("Require Tab List Entry", true));
	public final BoolSetting names = add(new BoolSetting("Skip Odd Names", true));

	public AntiBot() {
		super("AntiBot", "Combat modules ignore fake players (NPCs, decoys)", Category.COMBAT);
		setEnabled(true);
	}

	@Override
	public boolean persistEnabled() {
		return true;
	}

	public boolean isBot(Player p) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.getConnection() == null) {
			return false;
		}
		if (tabList.value && mc.getConnection().getPlayerInfo(p.getUUID()) == null) {
			return true;
		}
		if (names.value) {
			String n = p.getName().getString();
			if (n.length() < 3 || n.length() > 16 || !n.matches("[A-Za-z0-9_]+")) {
				return true;
			}
		}
		return false;
	}
}
