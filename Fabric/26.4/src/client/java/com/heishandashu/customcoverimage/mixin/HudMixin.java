package com.heishandashu.customcoverimage.mixin;

import com.heishandashu.customcoverimage.CoverViewfinder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 让取景框在「按 F1 隐藏 HUD」时也照样显示。
 *
 * 背景：Fabric 的 HudElementRegistry 是把元素挂进原版 HUD 的绘制链里的，
 * 而原版 Hud.extractRenderState 在 isHidden（F1）时整段跳过，元素自然不画。
 *
 * 所以这里直接注入 Hud.extractRenderState 的每个 RETURN：
 * 无论 HUD 是否隐藏，方法返回前都会调用一次，取景框因此始终可见，
 * 直到第二次 /cci 完成截图、CoverViewfinder 关闭取景模式为止。
 */
@Mixin(Hud.class)
public class HudMixin {
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void customCoverImage$renderViewfinder(GuiGraphicsExtractor graphics, CallbackInfo info) {
		CoverViewfinder.render(graphics);
	}
}
