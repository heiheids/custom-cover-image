package com.heishandashu.customcoverimage;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 自定义存档封面 / Custom cover image  ——  Minecraft 26.4.1 / Fabric
 *
 * 模组作者：黑山大叔
 * 主页：https://space.bilibili.com/19428259
 * GitHub：https://github.com/heiheids
 *
 * 26.x 相对 1.21.x 的改动：
 *   - HUD 绘制上下文 GuiGraphics 改名为 GuiGraphicsExtractor
 *   - HudElement 的方法名改成 extractRenderState（26.4 起只留 1 个参数，update 单独给）
 *   - Fabric API 的 ClientCommandManager 改名成 ClientCommands
 *
 * 用法：
 *   第一次 /cci  —— 屏幕出现 480×480 取景框，自由调整视角
 *   第二次 /cci  —— 截图、缩放到 64×64，写入当前单人存档的 icon.png，取景框关闭
 *   /cci cancel  —— 取消取景（不截图）
 */
public class CustomCoverImageClient implements ClientModInitializer {
	public static final String MOD_ID = "custom-cover-image";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		// ---- 1. 取景框 ----
		// 交给 HudMixin 注入 Hud.extractRenderState 的 RETURN 来画：
		// HudElementRegistry 挂在原版 HUD 的绘制链里，F1 隐藏 HUD 时会被整段跳过，
		// 取景框就会跟着消失。Mixin 注入点在隐藏判定之后，任何时候都会执行。

		// ---- 2. /cci 客户端指令 ----
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommands.literal("cci")
						.executes(context -> {
							CoverCapture.onCommand(context.getSource());
							return 1;
						})
						.then(ClientCommands.literal("cancel")
								.executes(context -> {
									FabricClientCommandSource source = context.getSource();

									if (CoverViewfinder.isAiming()) {
										CoverViewfinder.setAiming(false);
										source.sendFeedback(CoverMessages.chat("custom-cover-image.msg.cancelled"));
									} else {
										source.sendFeedback(CoverMessages.chat("custom-cover-image.msg.not-aiming"));
									}

									return 1;
								}))
				)
		);

		// ---- 3. 每 tick 检查是否有待执行的截图 ----
		ClientTickEvents.END_CLIENT_TICK.register(client -> CoverCapture.tick());

		LOGGER.info("自定义存档封面 (Custom cover image) 已加载 [26.4.1/Fabric] —— 输入 /cci 开始取景");
	}
}
