package com.heishandashu.customcoverimage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;

/**
 * 两段式截图流程：
 *
 *   第一次 /cci  -> 打开取景框，玩家自由调整视角
 *   第二次 /cci  -> 关掉取景框，延迟两 tick 后截图、缩放到 64×64、写入存档 icon.png
 *
 * 【为什么要延迟两 tick】
 * 指令是在玩家按下回车、聊天界面刚刚关闭的那一个 tick 里执行的，
 * 而截图读的是渲染目标里上一帧的画面 —— 那一帧还带着聊天界面的半透明压暗。
 * 等两帧之后拿到的才是干净的游戏画面。
 */
public final class CoverCapture {
	/** 存档封面的标准尺寸：原版世界图标就是 64×64 */
	public static final int OUTPUT_SIZE = 64;

	/** 延迟的 tick 数（1 tick = 1/20 秒） */
	private static final int DELAY_TICKS = 2;

	private static int pendingTicks = 0;
	private static FabricClientCommandSource pendingSource = null;

	// ---------- 截图期间临时隐藏 HUD ----------
	// 准星、快捷栏、聊天都画在同一张画面上，直接截图会一起拍进封面。
	// 所以截图前先把 HUD 藏起来（等价于玩家按 F1），拍完立刻恢复成玩家原来的状态。
	// 取景框本身也属于 HUD，但它在裁切区域之外，藏不藏都不影响成片。

	/** 我们是否正临时藏着 HUD（用来保证成对调用，不会误改玩家的设置） */
	private static boolean hudHiddenByUs = false;

	/** 藏之前玩家自己的 HUD 状态，用于还原 */
	private static boolean hudWasHiddenBefore = false;

	/** 兜底倒计时：万一截图回调没回来，也不会让 HUD 一直藏着 */
	private static int hudRestoreCountdown = 0;

	/** 兜底上限（tick）。正常情况截图回调里就还原了，用不到这个。 */
	private static final int HUD_RESTORE_TIMEOUT_TICKS = 40;

	private static void hideHudForCapture(Minecraft minecraft) {
		if (hudHiddenByUs) {
			return;
		}

		hudWasHiddenBefore = minecraft.options.hideGui;
		minecraft.options.hideGui = true;
		hudHiddenByUs = true;
		hudRestoreCountdown = HUD_RESTORE_TIMEOUT_TICKS;
	}

	private static void restoreHud(Minecraft minecraft) {
		if (!hudHiddenByUs) {
			return;
		}

		minecraft.options.hideGui = hudWasHiddenBefore;
		hudHiddenByUs = false;
		hudRestoreCountdown = 0;
	}

	private CoverCapture() {
	}

	/** /cci 指令入口 */
	public static void onCommand(FabricClientCommandSource source) {
		Minecraft minecraft = Minecraft.getInstance();

		// 存档封面只存在于单人存档里
		if (minecraft.getSingleplayerServer() == null) {
			source.sendError(Component.literal(CustomCoverImageClient.CHAT_PREFIX
					+ "§c只能在单人存档中使用（当前不是单人世界）"));
			return;
		}

		if (!CoverViewfinder.isAiming()) {
			// ---- 第一次：打开取景框，让玩家自由选择视角 ----
			CoverViewfinder.setAiming(true);
			source.sendFeedback(Component.literal(CustomCoverImageClient.CHAT_PREFIX
					+ "§f取景框已打开 —— 移动视角把想当封面的画面放进框内，"
					+ "§e再输入一次 /cci §f完成截图"));
			return;
		}

		// ---- 第二次：关闭取景框并安排截图 ----
		CoverViewfinder.setAiming(false);
		pendingSource = source;
		pendingTicks = DELAY_TICKS;
		hideHudForCapture(minecraft);
	}

	/** 由 ClientTickEvents.END_CLIENT_TICK 每 tick 调用一次 */
		public static void tick() {
		// 兜底还原：正常情况下截图回调里已经还原过了
		if (hudHiddenByUs && --hudRestoreCountdown <= 0) {
			restoreHud(Minecraft.getInstance());
		}

		if (pendingTicks <= 0) {
			return;
		}

		if (--pendingTicks > 0) {
			return;
		}

		FabricClientCommandSource source = pendingSource;
		pendingSource = null;

		if (source == null) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		IntegratedServer server = minecraft.getSingleplayerServer();

		if (server == null) {
			source.sendError(Component.literal(CustomCoverImageClient.CHAT_PREFIX + "§c存档已经关闭，取消截图"));
			return;
		}

		capture(minecraft, server, source);
	}

	private static void capture(Minecraft minecraft, IntegratedServer server, FabricClientCommandSource source) {
		RenderTarget target = minecraft.getMainRenderTarget();

		// takeScreenshot 把当前渲染目标的画面读成一张 NativeImage，然后回调给我们。
		// 回调给出的图像尺寸不一定等于 renderTarget 的尺寸，下面按比例换算裁切坐标。
		Screenshot.takeScreenshot(target, image -> {
			try {
				writeIcon(server, target, image);

				// 回到主线程发消息（回调不保证在主线程）
				minecraft.execute(() -> source.sendFeedback(Component.literal(
						CustomCoverImageClient.CHAT_PREFIX + "§a封面已更新！ §7(" + OUTPUT_SIZE + "×"
								+ OUTPUT_SIZE + " → icon.png)")));
			} catch (Throwable error) {
				CustomCoverImageClient.LOGGER.error("写入存档封面失败", error);
				String reason = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();

				minecraft.execute(() -> source.sendError(Component.literal(
						CustomCoverImageClient.CHAT_PREFIX + "§c封面保存失败：" + reason)));
			} finally {
				// NativeImage 占用堆外内存，必须释放（close 是幂等的）
				image.close();
				restoreHud(minecraft);
			}
		});
	}

	/**
	 * 把截图里取景框那块正方形缩到 64×64，写成存档的 icon.png。
	 */
	private static void writeIcon(IntegratedServer server, RenderTarget target, NativeImage shot) throws IOException {
		int imageWidth = shot.getWidth();
		int imageHeight = shot.getHeight();

		// 取景框对应的正方形边长（窗口比取景框还小时会被夹紧）
		int cropSize = Math.min(CoverViewfinder.FRAME_SIZE, Math.min(imageWidth, imageHeight));

		// 屏幕中央 cropSize×cropSize 的区域，换算到截图图像的坐标系
		double ratioX = (double) imageWidth / target.width;
		double ratioY = (double) imageHeight / target.height;

		int sourceX = (int) Math.round((target.width - cropSize) / 2.0 * ratioX);
		int sourceY = (int) Math.round((target.height - cropSize) / 2.0 * ratioY);

		// 夹紧，保证读取像素不越界
		sourceX = Math.max(0, Math.min(sourceX, imageWidth - cropSize));
		sourceY = Math.max(0, Math.min(sourceY, imageHeight - cropSize));

		NativeImage icon = new NativeImage(OUTPUT_SIZE, OUTPUT_SIZE, false);

		try {
			downscale(shot, sourceX, sourceY, cropSize, icon);

			Path iconPath = server.getWorldPath(LevelResource.ICON_FILE);
			Files.createDirectories(iconPath.getParent());
			icon.writeToFile(iconPath.toFile());

			CustomCoverImageClient.LOGGER.info("存档封面已更新: {} ({}×{})", iconPath, OUTPUT_SIZE, OUTPUT_SIZE);
		} finally {
			icon.close();
		}
	}

	/**
	 * 面积平均（box filter）缩小：每个目标像素 = 它在源图上覆盖的那一小块的平均颜色。
	 *
	 * 比最近邻采样平滑得多 —— 480 → 64 是 7.5 倍缩小，最近邻会有明显锯齿。
	 *
	 * 关于颜色通道：NativeImage.getPixel()/setPixel() 收发的是 0xAARRGGBB。
	 * 这里对四个字节位置分别求平均再按同样的位置拼回去，
	 * 所以即使通道顺序理解有偏差也不会串色。
	 */
	private static void downscale(NativeImage source, int sourceX, int sourceY, int sourceSize,
			NativeImage dest) {
		int destSize = dest.getWidth();

		for (int dy = 0; dy < destSize; dy++) {
			int y0 = sourceY + dy * sourceSize / destSize;
			int y1 = sourceY + (dy + 1) * sourceSize / destSize;
			if (y1 <= y0) {
				y1 = y0 + 1;
			}

			for (int dx = 0; dx < destSize; dx++) {
				int x0 = sourceX + dx * sourceSize / destSize;
				int x1 = sourceX + (dx + 1) * sourceSize / destSize;
				if (x1 <= x0) {
					x1 = x0 + 1;
				}

				long sumAlpha = 0L;
				long sumRed = 0L;
				long sumGreen = 0L;
				long sumBlue = 0L;
				int count = 0;

				for (int y = y0; y < y1; y++) {
					for (int x = x0; x < x1; x++) {
						int pixel = source.getPixel(x, y);
						sumAlpha += (pixel >>> 24) & 0xFF;
						sumRed += (pixel >>> 16) & 0xFF;
						sumGreen += (pixel >>> 8) & 0xFF;
						sumBlue += pixel & 0xFF;
						count++;
					}
				}

				int alpha = (int) (sumAlpha / count);
				int red = (int) (sumRed / count);
				int green = (int) (sumGreen / count);
				int blue = (int) (sumBlue / count);

				dest.setPixel(dx, dy, (alpha << 24) | (red << 16) | (green << 8) | blue);
			}
		}
	}
}
