package dev.aurora.gui;

import dev.aurora.account.AccountManager;
import dev.aurora.module.ModuleManager;
import dev.aurora.module.impl.InterfaceModule;
import dev.aurora.util.ColorUtil;
import dev.aurora.util.GuiUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Replaces the vanilla title screen with the same look as the ClickGUI: a rounded glowing window, a sidebar
 * with the main actions and cards on the right. Everything eases in and hover states are animated; colors,
 * particles and animation speed come from the Interface module.
 */
public class AuroraMenuScreen extends Screen {
	private record Hit(int x, int y, int w, int h, Runnable action) {
		boolean contains(double mx, double my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}
	}

	private static final int SB = 150;

	private final List<Hit> hits = new ArrayList<>();
	private final Map<String, Float> hover = new HashMap<>();
	private final long start = System.currentTimeMillis();

	public AuroraMenuScreen() {
		super(Component.literal("Aurora"));
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	private int c(int rgb, float a) {
		return ColorUtil.argb(rgb, Mth.clamp(a, 0f, 1f));
	}

	private float hov(String key, boolean over, InterfaceModule ui) {
		float v = hover.getOrDefault(key, 0f);
		v += ((over ? 1f : 0f) - v) * ui.ease(0.28f);
		hover.put(key, v);
		return ui.hoverEffects.value || !ui.animations.value ? v : (over ? 1f : 0f);
	}

	/** 0..1 progress of an intro step that starts after {@code delayMs}. */
	private float intro(InterfaceModule ui, long delayMs, float durMs) {
		if (!ui.animations.value) {
			return 1f;
		}
		float t = (System.currentTimeMillis() - start - delayMs) / (durMs / ui.animSpeed.f());
		return ui.openCurve(Mth.clamp(t, 0f, 1f));
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		hits.clear();
		Font font = minecraft.font;
		InterfaceModule ui = ModuleManager.ui;
		int accent = ui.accent();
		float time = (System.currentTimeMillis() - start) / 1000f;

		int bg = ui.menuColor.rgb();
		g.fillGradient(0, 0, width, height, 0xFF000000 | bg, 0xFF000000 | blend(bg, accent, 0.18f));
		for (int i = 0; i < 4; i++) {
			int cx = (int) (width * (0.2 + 0.6 * (0.5 + 0.5 * Math.sin(time * 0.25 + i * 1.7))));
			int cy = (int) (height * (0.25 + 0.5 * (0.5 + 0.5 * Math.cos(time * 0.2 + i * 2.3))));
			for (int k = 4; k >= 1; k--) {
				int r = 30 + k * 22 + i * 8;
				GuiUtil.rrect(g, cx - r, cy - r, r * 2, r * 2, r, c(accent, 0.012f));
			}
		}
		if (ui.menuParticles.value) {
			particles(g, accent, time);
		}

		float open = intro(ui, 0, 380f);
		float fade = Math.min(1f, open);
		int winW = Math.min(width - 24, 560);
		int winH = Math.min(height - 24, 300);
		int x0 = (width - winW) / 2;
		int y0 = (height - winH) / 2 + Math.round((1f - open) * 26f);
		int rad = ui.cornerRadius.i();

		if (ui.glow.value) {
			for (int i = 6; i >= 1; i--) {
				GuiUtil.rrect(g, x0 - i * 2, y0 - i * 2 + 4, winW + i * 4, winH + i * 4, rad + i * 2, c(accent, 0.016f * (7 - i) * fade));
			}
		}
		GuiUtil.rrect(g, x0 - 1, y0 - 1, winW + 2, winH + 2, rad + 1, c(accent, 0.42f * fade));
		GuiUtil.rrect(g, x0, y0, winW, winH, rad, c(ui.windowColor.rgb(), ui.winOpacity.f() * fade));
		g.fillGradient(x0 + 2, y0 + 2, x0 + winW - 2, y0 + winH - 3, c(accent, 0f), c(accent, 0.07f * fade));
		if (ui.gradient.value) {
			for (int i = 0; i < winW - 28; i += 2) {
				g.fill(x0 + 14 + i, y0, x0 + 16 + i, y0 + 1, c(ui.gradientAt(i / (float) (winW - 28)), 0.9f * fade));
			}
		}

		// sidebar
		g.fill(x0 + SB, y0 + 10, x0 + SB + 1, y0 + winH - 10, c(0xFFFFFF, 0.06f * fade));
		g.pose().pushMatrix();
		g.pose().translate(x0 + 16, y0 + 16);
		g.pose().scale(2f, 2f);
		g.drawString(font, Component.literal("aurora").withStyle(ChatFormatting.BOLD), 0, 0, c(0xFFFFFF, fade), true);
		g.pose().popMatrix();
		g.drawString(font, "client · 1.21.11", x0 + 17, y0 + 36, c(0x7A7A86, fade), false);

		String[] labels = {"Singleplayer", "Multiplayer", "Accounts", "Options", "Quit"};
		Runnable[] actions = {
			() -> minecraft.setScreen(new SelectWorldScreen(this)),
			() -> minecraft.setScreen(new JoinMultiplayerScreen(this)),
			() -> minecraft.setScreen(new AccountsScreen(this)),
			() -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)),
			() -> minecraft.stop()
		};
		int ny = y0 + 58;
		int rowH = Math.min(30, (winH - 70) / 5);
		for (int i = 0; i < labels.length; i++) {
			float in = ui.menuStagger.value ? intro(ui, 120 + i * 70L, 340f) : open;
			int slide = Math.round((1f - in) * -18f);
			navItem(g, font, ui, accent, x0 + 10 + slide, ny, SB - 20, rowH - 4, labels[i], i == 4, Math.min(1f, in), mx, my, actions[i]);
			ny += rowH;
		}

		// right side: welcome + cards
		int rx = x0 + SB + 16;
		int rw = winW - SB - 32;
		float wIn = ui.menuStagger.value ? intro(ui, 200, 360f) : open;
		int wSlide = Math.round((1f - wIn) * 14f);
		Component hello = Component.literal("Welcome back").withStyle(ChatFormatting.BOLD);
		g.drawString(font, hello, rx, y0 + 18 + wSlide, c(0xFFFFFF, Math.min(1f, wIn)), true);
		g.drawString(font, AccountManager.currentName(), rx, y0 + 31 + wSlide, c(accent, Math.min(1f, wIn)), false);

		int cy = y0 + 54;
		int cardH = (winH - 54 - 38) / 2;
		float c1 = ui.menuStagger.value ? intro(ui, 300, 380f) : open;
		card(g, font, ui, accent, rx, cy + Math.round((1f - c1) * 16f), rw, cardH, "ACCOUNT", Math.min(1f, c1), mx, my,
			new String[]{"Playing as " + AccountManager.currentName(), "Switch or add offline names"},
			"Open accounts", () -> minecraft.setScreen(new AccountsScreen(this)));
		float c2 = ui.menuStagger.value ? intro(ui, 400, 380f) : open;
		card(g, font, ui, accent, rx, cy + cardH + 8 + Math.round((1f - c2) * 16f), rw, cardH, "CLIENT", Math.min(1f, c2), mx, my,
			new String[]{ModuleManager.all().size() + " modules · theme " + ui.theme.get(), "Right Shift opens the ClickGUI in game"},
			null, null);

		Component credit = Component.literal("Aurora · by winidy");
		g.drawString(font, credit, x0 + winW - font.width(credit) - 12, y0 + winH - 14, c(0x6A6A74, fade), false);
		super.render(g, mx, my, delta);
	}

	private void navItem(GuiGraphics g, Font font, InterfaceModule ui, int accent, int x, int y, int w, int h, String label,
						 boolean danger, float alpha, int mx, int my, Runnable action) {
		boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
		float ha = hov("nav" + label, over, ui);
		int col = danger ? 0xEF4444 : accent;
		GuiUtil.rrect(g, x, y, w, h, 8, c(0xFFFFFF, (0.04f + 0.06f * ha) * alpha));
		if (ha > 0.02f) {
			GuiUtil.rrect(g, x, y, w, h, 8, c(col, 0.16f * ha * alpha));
			int bh = Math.round((h - 8) * ha);
			GuiUtil.rrect(g, x + 2, y + (h - bh) / 2, 2, bh, 1, c(col, 0.95f * ha * alpha));
		}
		int tx = x + 12 + Math.round(ha * 3f);
		g.drawString(font, label, tx, y + (h - 8) / 2, c(ColorUtil.lerp(0xC4C4CE, 0xFFFFFF, ha), alpha), false);
		hits.add(new Hit(x, y, w, h, action));
	}

	private void card(GuiGraphics g, Font font, InterfaceModule ui, int accent, int x, int y, int w, int h, String title,
					  float alpha, int mx, int my, String[] lines, String button, Runnable action) {
		GuiUtil.rrect(g, x, y, w, h, 9, c(ui.cardColor.rgb(), 0.97f * alpha));
		g.drawString(font, title, x + 10, y + 8, c(accent, alpha), false);
		for (int i = 0; i < lines.length; i++) {
			g.drawString(font, lines[i], x + 10, y + 22 + i * 11, c(i == 0 ? 0xFFFFFF : 0x9A9AA4, alpha), false);
		}
		if (button != null) {
			int bw = font.width(button) + 18;
			int bx = x + w - bw - 10;
			int by = y + h - 22;
			boolean over = mx >= bx && mx < bx + bw && my >= by && my < by + 16;
			float ha = hov("card" + title, over, ui);
			GuiUtil.rrect(g, bx, by, bw, 16, 6, c(accent, (0.18f + 0.35f * ha) * alpha));
			g.drawString(font, button, bx + 9, by + 4, c(0xFFFFFF, alpha), false);
			hits.add(new Hit(bx, by, bw, 16, action));
		}
	}

	private void particles(GuiGraphics g, int accent, float time) {
		for (int i = 0; i < 46; i++) {
			float seed = i * 12.9898f;
			float px = (float) ((Math.sin(seed) * 0.5 + 0.5) * width + Math.sin(time * 0.4 + seed) * 14);
			float speed = 6f + (i % 7) * 3f;
			float py = height - (float) ((time * speed + (Math.abs(Math.cos(seed * 1.7)) * height)) % (height + 20));
			float a = 0.12f + 0.18f * (float) (0.5 + 0.5 * Math.sin(time * 1.3 + seed));
			int s = 1 + i % 3;
			g.fill((int) px, (int) py, (int) px + s, (int) py + s, c(accent, a));
		}
	}

	private static int blend(int a, int b, float k) {
		int r = (int) (((a >> 16) & 0xFF) * (1 - k) + ((b >> 16) & 0xFF) * k);
		int gr = (int) (((a >> 8) & 0xFF) * (1 - k) + ((b >> 8) & 0xFF) * k);
		int bl = (int) ((a & 0xFF) * (1 - k) + (b & 0xFF) * k);
		return (r << 16) | (gr << 8) | bl;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0) {
			for (Hit h : hits) {
				if (h.contains(event.x(), event.y())) {
					h.action().run();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubleClick);
	}
}
