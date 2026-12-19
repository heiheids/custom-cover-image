package com.heishandashu.customcoverimage;

import net.minecraft.commands.Commands;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderHudEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 自定义存档封面 / Custom cover image  ——  Minecraft 26.4.1 / NeoForge
 *
 * 模组作者：黑山大叔
 * 主页：https://space.bilibili.com/19428259
 * GitHub：https://github.com/heiheids
 *
 * NeoForge 与 Fabric 的差别（本类集中体现）：
 *   - 入口是 @Mod 注解的类，构造子里挂监听器（Fabric 是 ModInitializer 接口）
 *   - 事件走 NeoForge.EVENT_BUS.addListener(...)（Fabric 是各种 Event.register(...)）
 *   - HUD 用 RenderHudEvent.Post（26.4.1 起由 RenderGuiEvent 改名而来），
 *     从 event.getGuiGraphics() 拿绘制上下文；它由 NeoForge 的 HudLayerManager 发出，
 *     即使按 F1 隐藏 HUD 也照常触发
 *   - 客户端指令用 RegisterClientCommandsEvent，source 类型是 CommandSourceStack
 *
 * 用法：
 *   第一次 /cci  —— 屏幕出现 480×480 取景框，自由调整视角
 *   第二次 /cci  —— 截图、缩放到 64×64，写入当前单人存档的 icon.png，取景框关闭
 *   /cci cancel  —— 取消取景（不截图）
 */
@Mod(value = CustomCoverImageNeoForge.MOD_ID, dist = Dist.CLIENT)
public class CustomCoverImageNeoForge {
	public static final String MOD_ID = "custom_cover_image";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public CustomCoverImageNeoForge(IEventBus modBus, Dist dist) {
		// 指令注册、每 tick 检查、HUD 绘制 -- 都挂在游戏事件总线上
		NeoForge.EVENT_BUS.addListener(CustomCoverImageNeoForge::onRegisterClientCommands);
		NeoForge.EVENT_BUS.addListener(CustomCoverImageNeoForge::onClientTick);
		NeoForge.EVENT_BUS.addListener(CustomCoverImageNeoForge::onRenderGui);

		LOGGER.info("自定义存档封面 (Custom cover image) 已加载 [NeoForge] —— 输入 /cci 开始取景");
	}

	private static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
		event.getDispatcher().register(
				Commands.literal("cci")
						.executes(context -> {
							CoverCapture.onCommand(context.getSource());
							return 1;
						})
						.then(Commands.literal("cancel")
								.executes(context -> {
									if (CoverViewfinder.isAiming()) {
										CoverViewfinder.setAiming(false);
										context.getSource().sendSuccess(
												() -> CoverMessages.chat("custom-cover-image.msg.cancelled"), false);
									} else {
										context.getSource().sendSuccess(
												() -> CoverMessages.chat("custom-cover-image.msg.not-aiming"), false);
									}

									return 1;
								}))
		);
	}

	private static void onClientTick(ClientTickEvent.Post event) {
		CoverCapture.tick();
	}

	private static void onRenderGui(RenderHudEvent.Post event) {
		CoverViewfinder.render(event.getGuiGraphics());
	}
}
