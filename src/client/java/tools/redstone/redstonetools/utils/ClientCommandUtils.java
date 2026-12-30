package tools.redstone.redstonetools.utils;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.datafixers.util.Pair;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import tools.redstone.redstonetools.config.Macros;

public class ClientCommandUtils {
	@SuppressWarnings("unchecked")
	public static void registerAliases(CommandDispatcher<? extends SharedSuggestionProvider> clientDispatcher, CommandDispatcher<? extends SharedSuggestionProvider> serverDispatcher) {
		CommandUtils.Thingyer<? extends SharedSuggestionProvider> thingyer = new CommandUtils.Thingyer<>(ClientCommands::literal, ClientCommands::argument);
		//noinspection DataFlowIssue
		thingyer.setRemote(serverDispatcher, command -> Minecraft.getInstance().getConnection().sendCommand(command));
		var arr = new CommandDispatcher[]{clientDispatcher, serverDispatcher};
		for (Pair<String, String> alias : Macros.getAliases()) {
			var node = thingyer.createProperAlias(alias.getFirst(), alias.getSecond(), arr);
			if (node == null) {
				Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal("Alias " + alias.getFirst() + " does not point to a valid command: " + alias.getSecond()));
			} else {
				clientDispatcher.register(node);
			}
		}
	}
}
