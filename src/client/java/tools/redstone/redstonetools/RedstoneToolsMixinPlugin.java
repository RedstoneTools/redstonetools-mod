package tools.redstone.redstonetools;

import net.fabricmc.loader.api.FabricLoader;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;

public class RedstoneToolsMixinPlugin implements IMixinConfigPlugin {
	public RedstoneToolsMixinPlugin() {
		boolean malilibPresent = FabricLoader.getInstance().isModLoaded("malilib");
		boolean malilibApiPresent = FabricLoader.getInstance().isModLoaded("malilib-api");

		if (!malilibPresent || !malilibApiPresent) {

			String mods;
			if (!malilibPresent && !malilibApiPresent) {
				mods = "MaLiLib and MaLiLib API";
			} else if (!malilibPresent) {
				mods = "MaLiLib";
			} else {
				mods = "MaLiLib API";
			}
			System.out.printf("[Redstone Tools] [Error] %s not present, trying to display message%n", mods);

			String message = "%s not present!\nPlease install %s if you want to use Redstone Tools.".formatted(mods, mods);
			if (!malilibApiPresent) message += "\n\nNOTE: MaLiLib API is NOT the same as MaLiLib. It is a separate mod.";

			//? if <26.3 {
			/*//~ if <26.1 '0' -> 'false'
			org.lwjgl.util.tinyfd.TinyFileDialogs.tinyfd_messageBox("(Redstone Tools) Error", message, "ok", "error", 0);
			*///? } else {
			boolean shown = org.lwjgl.sdl.SDLMessageBox.SDL_ShowSimpleMessageBox(org.lwjgl.sdl.SDLMessageBox.SDL_MESSAGEBOX_ERROR, "(Redstone Tools) Error", message, 0L);
			if (!shown) throw new RuntimeException(message);
			//? }
			System.exit(1);
		}
	}
}
