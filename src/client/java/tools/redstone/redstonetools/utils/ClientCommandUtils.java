package tools.redstone.redstonetools.utils;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.commands.SharedSuggestionProvider;

////? if >=26.1 {
//import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
//import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;
////? } else {
///*import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
//import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;
//*///? }

public class ClientCommandUtils {
	public static void registerAliases(CommandDispatcher<? extends SharedSuggestionProvider> clientDispatcher, CommandDispatcher<? extends SharedSuggestionProvider> serverDispatcher) {
		CommandUtils.Thingyer<? extends SharedSuggestionProvider> thingyer = new CommandUtils.Thingyer<>(ClientCommands::literal, ClientCommands::argument);
		var arr = new CommandDispatcher[]{clientDispatcher, serverDispatcher};
		clientDispatcher.register(thingyer.createProperAlias("testuwu", "say hi", arr));
		clientDispatcher.register(thingyer.createProperAlias("test2", "give @s", arr));
	}
}
