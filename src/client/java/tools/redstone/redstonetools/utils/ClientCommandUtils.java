package tools.redstone.redstonetools.utils;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;

////? if >=26.1 {
//import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
//import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;
////? } else {
///*import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
//import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;
//*///? }

public class ClientCommandUtils {
	@SuppressWarnings("unchecked")
	public static void registerAliases(CommandDispatcher<? extends SharedSuggestionProvider> clientDispatcher, CommandDispatcher<? extends SharedSuggestionProvider> serverDispatcher) {
		CommandUtils.Thingyer<? extends SharedSuggestionProvider> thingyer = new CommandUtils.Thingyer<>(ClientCommands::literal, ClientCommands::argument);
		thingyer.setRemote(serverDispatcher, command -> Minecraft.getInstance().getConnection().sendCommand(command));
		var arr = new CommandDispatcher[]{clientDispatcher, serverDispatcher};
		clientDispatcher.register(thingyer.createProperAlias("client2server", "give @s stone", arr));
		clientDispatcher.register(thingyer.createProperAlias("client2client", "print shit ", arr));
	}
}
