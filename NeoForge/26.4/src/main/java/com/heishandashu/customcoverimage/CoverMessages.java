package com.heishandashu.customcoverimage;

import net.minecraft.network.chat.Component;

/**
 * 模组作者：黑山大叔
 * 主页：https://space.bilibili.com/19428259
 * GitHub：https://github.com/heiheids
 *
 * 聊天栏 / 取景框提示文字的集中出口（多语言）。
 *
 * 所有面向玩家的文字都放在语言文件里，代码只引用键：
 *   assets/custom-cover-image/lang/zh_cn.json
 *   assets/custom-cover-image/lang/en_us.json
 *
 * 游戏按当前语言环境自动切换；玩家在「选项 → 语言」里手动切换也会立即生效。
 * 禁止在代码里写死中文或英文句子。
 */
public final class CoverMessages {
	/** 聊天栏前缀（带颜色），语言文件里形如 "§a[自定义存档封面] §r" */
	public static final String PREFIX = "custom-cover-image.chat.prefix";

	private CoverMessages() {
	}

	/** 带前缀的聊天消息：前缀 + 正文 */
	public static Component chat(String key, Object... args) {
		return Component.empty()
				.append(Component.translatable(PREFIX))
				.append(Component.translatable(key, args));
	}

	/** 不带前缀的纯文本（用于 HUD 提示） */
	public static Component plain(String key, Object... args) {
		return Component.translatable(key, args);
	}

	/** 解析成纯字符串（HUD 里要先测宽度） */
	public static String plainString(String key, Object... args) {
		return Component.translatable(key, args).getString();
	}
}
