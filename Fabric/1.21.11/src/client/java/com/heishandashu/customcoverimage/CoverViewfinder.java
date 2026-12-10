package com.heishandashu.customcoverimage;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * 屏幕中央的取景框。
 *
 * 只在「取景模式」下显示：第一次输入 /cci 打开，第二次输入 /cci 截图并关闭。
 * 框线全部画在裁切区域之外，所以取景框自己不会被拍进封面。
 */
public final class CoverViewfinder implements HudElement {
	/** 取景框在屏幕上的边长（像素） */
	public static final int FRAME_SIZE = 480;

	private static final int FRAME_THICKNESS = 2;
	private static final int FRAME_COLOR = 0xFFFFFFFF;
	private static final int BRACKET_COLOR = 0xFFFFD24D;
	private static final int BRACKET_LENGTH = 48;
	private static final int BRACKET_THICKNESS = 4;

	private static final int HINT_BG = 0x99000000;
	private static final int HINT_FG = 0xFFFFD24D;

	/** 是否处于取景模式。默认关闭，只有输入 /cci 之后才显示。 */
	private static boolean aiming = false;

	public CoverViewfinder() {
	}

	public static boolean isAiming() {
		return aiming;
	}

	public static void setAiming(boolean value) {
		aiming = value;
	}

	/**
	 * 取景框在物理像素（framebuffer）中的边长。
	 * 窗口比 480 还小时会被夹紧，避免越界。
	 */
	public static int pixelSize() {
		RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
		return Math.min(FRAME_SIZE, Math.min(target.width, target.height));
	}

	/** 取景框在物理像素中的矩形：[x, y, size]（正方形，居中） */
	public static int[] pixelRect() {
		RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
		int size = pixelSize();
		return new int[] { (target.width - size) / 2, (target.height - size) / 2, size };
	}

	/** 与 pixelRect() 对应的 GUI 坐标矩形：[x, y, width, height] */
	private static double[] guiRect() {
		Minecraft minecraft = Minecraft.getInstance();
		Window window = minecraft.getWindow();
		RenderTarget target = minecraft.getMainRenderTarget();

		int guiWidth = window.getGuiScaledWidth();
		int guiHeight = window.getGuiScaledHeight();
		int size = pixelSize();

		// GUI 坐标 -> 物理像素 的缩放比例（分开算以兼容渲染分辨率与窗口分辨率不一致）
		double scaleX = (double) target.width / guiWidth;
		double scaleY = (double) target.height / guiHeight;

		double width = size / scaleX;
		double height = size / scaleY;

		return new double[] { (guiWidth - width) / 2.0, (guiHeight - height) / 2.0, width, height };
	}

	@Override
	public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
		// 平时完全不画，只有取景模式才显示
		if (!aiming) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();

		// 只在真正进入世界后显示
		if (minecraft.player == null || minecraft.level == null) {
			return;
		}

		double[] rect = guiRect();
		int x = (int) Math.round(rect[0]);
		int y = (int) Math.round(rect[1]);
		int width = (int) Math.round(rect[2]);
		int height = (int) Math.round(rect[3]);

		int ft = FRAME_THICKNESS;

		// ---------- 细边框（全部位于裁切区外侧）----------
		graphics.fill(x - ft, y - ft, x + width + ft, y, FRAME_COLOR);
		graphics.fill(x - ft, y + height, x + width + ft, y + height + ft, FRAME_COLOR);
		graphics.fill(x - ft, y, x, y + height, FRAME_COLOR);
		graphics.fill(x + width, y, x + width + ft, y + height, FRAME_COLOR);

		// ---------- 四角加粗标记 ----------
		int bt = BRACKET_THICKNESS;
		int bl = BRACKET_LENGTH;

		// 左上
		graphics.fill(x - bt, y - bt, x - bt + bl, y, BRACKET_COLOR);
		graphics.fill(x - bt, y - bt, x, y - bt + bl, BRACKET_COLOR);
		// 右上
		graphics.fill(x + width + bt - bl, y - bt, x + width + bt, y, BRACKET_COLOR);
		graphics.fill(x + width, y - bt, x + width + bt, y - bt + bl, BRACKET_COLOR);
		// 左下
		graphics.fill(x - bt, y + height, x - bt + bl, y + height + bt, BRACKET_COLOR);
		graphics.fill(x - bt, y + height + bt - bl, x, y + height + bt, BRACKET_COLOR);
		// 右下
		graphics.fill(x + width + bt - bl, y + height, x + width + bt, y + height + bt, BRACKET_COLOR);
		graphics.fill(x + width, y + height + bt - bl, x + width + bt, y + height + bt, BRACKET_COLOR);

		// ---------- 提示文字（画在框外，避免入镜）----------
		int size = pixelSize();
		String hint = "取景框 " + size + "×" + size + "  →  封面 " + CoverCapture.OUTPUT_SIZE
				+ "×" + CoverCapture.OUTPUT_SIZE + "      再输入一次 /cci 完成截图";

		int textWidth = minecraft.font.width(hint);
		int textX = x + (width - textWidth) / 2;
		int textY = y - bt - 14;

		if (textY < 2) {
			textY = y + height + bt + 4;
		}

		graphics.fill(textX - 3, textY - 2, textX + textWidth + 3, textY + 10, HINT_BG);
		graphics.drawString(minecraft.font, hint, textX, textY, HINT_FG);
	}
}
