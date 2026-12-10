package com.heishandashu.customcoverimage;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * 屏幕中央的取景框（Minecraft 26.x 版本）。
 *
 * 26.x 把 HUD 绘制上下文从 GuiGraphics 换成了 GuiGraphicsExtractor，
 * 文字方法也从 drawString 改名成 text —— 这是本文件与 1.21.x 版本的唯一差别。
 *
 * 只在「取景模式」下显示：第一次输入 /cci 打开，第二次输入 /cci 截图并关闭。
 * 框线全部画在裁切区域之外，所以取景框自己不会被拍进封面。
 */
public final class CoverViewfinder {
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

	private CoverViewfinder() {
	}

	public static boolean isAiming() {
		return aiming;
	}

	public static void setAiming(boolean value) {
		aiming = value;
	}

	/**
	 * 主渲染目标。
	 *
	 * 26.1 还在 Minecraft.getMainRenderTarget() 上；
	 * 26.2 起移到了 GameRenderer.mainRenderTarget()。
	 * 这是 26.1 与 26.2/26.3 之间唯一不兼容的 API，所以 26.1 必须单独构建。
	 */
	public static RenderTarget mainRenderTarget() {
		return Minecraft.getInstance().getMainRenderTarget();
	}

	/**
	 * 取景框在物理像素（framebuffer）中的边长。
	 * 窗口比 480 还小时会被夹紧，避免越界。
	 */
	public static int pixelSize() {
		RenderTarget target = mainRenderTarget();
		return Math.min(FRAME_SIZE, Math.min(target.width, target.height));
	}

	/** 屏幕居中正方形在 GUI 坐标下的矩形：[x, y, width, height] */
	private static double[] guiRect() {
		Minecraft minecraft = Minecraft.getInstance();
		Window window = minecraft.getWindow();
		RenderTarget target = mainRenderTarget();

		int guiWidth = window.getGuiScaledWidth();
		int guiHeight = window.getGuiScaledHeight();
		int size = pixelSize();

		double scaleX = (double) target.width / guiWidth;
		double scaleY = (double) target.height / guiHeight;

		double width = size / scaleX;
		double height = size / scaleY;

		return new double[] { (guiWidth - width) / 2.0, (guiHeight - height) / 2.0, width, height };
	}

	/** 画取景框。不在取景模式时什么都不画。 */
	public static void render(GuiGraphicsExtractor graphics) {
		if (!aiming) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();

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

		graphics.fill(x - bt, y - bt, x - bt + bl, y, BRACKET_COLOR);
		graphics.fill(x - bt, y - bt, x, y - bt + bl, BRACKET_COLOR);
		graphics.fill(x + width + bt - bl, y - bt, x + width + bt, y, BRACKET_COLOR);
		graphics.fill(x + width, y - bt, x + width + bt, y - bt + bl, BRACKET_COLOR);
		graphics.fill(x - bt, y + height, x - bt + bl, y + height + bt, BRACKET_COLOR);
		graphics.fill(x - bt, y + height + bt - bl, x, y + height + bt, BRACKET_COLOR);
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
		graphics.text(minecraft.font, hint, textX, textY, HINT_FG);
	}
}
