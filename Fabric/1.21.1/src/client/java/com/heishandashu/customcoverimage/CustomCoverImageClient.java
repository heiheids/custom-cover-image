package com.heishandashu.customcoverimage;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 自定义存档封面 / Custom cover image  ——  Minecraft 1.21.1 / Fabric
 *
 * 模组作者：黑山大叔
 *
 * 用法：
 *   第一次 /cci  —— 屏幕出现 480×480 取景框，自由调整视角
 *   第二次 /cci  —— 截图、缩放到 64×64，写入当前单人存档的 icon.png，取景框关闭
 *   /cci cancel  —— 取消取景（不截图）
 */
public class CustomCoverImageClient implements ClientModInitializer {
	public static final String MOD_ID = "custom-cover-image";

	/** 聊天栏消息统一前缀 */
	public static final String CHAT_PREFIX = "§a[自定义存档封面] §r";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitializeClient() {
		// ---- 1. 取景框 ----
		// 1.21.1 用 HudRenderCallback；1.21.6 起换成了 HudElementRegistry。
		// 取景框本身只认 GuiGraphics，所以两边共用同一份渲染代码。
		HudRenderCallback.EVENT.register((graphics, tickCounter) -> CoverViewfinder.render(graphics));

		// ---- 2. /cci 客户端指令 ----
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommandManager.literal("cci")
						.executes(context -> {
							CoverCapture.onCommand(context.getSource());
							return 1;
						})
						.then(ClientCommandManager.literal("cancel")
								.executes(context -> {
									FabricClientCommandSource source = context.getSource();

									if (CoverViewfinder.isAiming()) {
										CoverViewfinder.setAiming(false);
										source.sendFeedback(Component.literal(CHAT_PREFIX + "§e已取消取景"));
									} else {
										source.sendFeedback(Component.literal(CHAT_PREFIX + "§7当前不在取景模式"));
									}

									return 1;
								}))
				)
		);

		// ---- 3. 每 tick 检查是否有待执行的截图 ----
		ClientTickEvents.END_CLIENT_TICK.register(client -> CoverCapture.tick());

		LOGGER.info("自定义存档封面 (Custom cover image) 已加载 [1.21.1/Fabric] —— 输入 /cci 开始取景");
	}
}
