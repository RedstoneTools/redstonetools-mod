package tools.redstone.redstonetools.features.toggleable;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import tools.redstone.redstonetools.utils.CommandUtils;

import static net.minecraft.commands.Commands.literal;

public class AutoDustFeature extends ToggleableFeature {
	public static final AutoDustFeature INSTANCE = new AutoDustFeature();

	protected AutoDustFeature() {
	}

	public void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext registryAccess, Commands.CommandSelection registrationEnvironment) {
		var autodust = dispatcher.register(literal("autodust").requires(tools.redstone.redstonetools.Commands.getPerm("autodust")).executes(this::toggle));
		dispatcher.register(CommandUtils.createProperAlias("autowire", autodust));
		dispatcher.register(CommandUtils.createProperAlias("aw", autodust));
	}

	@Override
	public String getName() {
		return "AutoDust";
	}
}
