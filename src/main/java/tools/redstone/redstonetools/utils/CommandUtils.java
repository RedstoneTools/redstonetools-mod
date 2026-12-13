package tools.redstone.redstonetools.utils;

import com.mojang.brigadier.*;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.CommandContextBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import static net.minecraft.commands.Commands.literal;
import static net.minecraft.commands.Commands.argument;

public class CommandUtils {
	public static LiteralArgumentBuilder<CommandSourceStack> createProperAlias(String aliasName, CommandNode<CommandSourceStack> redirectTo) {
		return literal(aliasName).requires(redirectTo.getRequirement()).redirect(redirectTo).executes(redirectTo.getCommand());
	}

	public static LiteralArgumentBuilder<CommandSourceStack> createProperAlias(CommandDispatcher<CommandSourceStack> dispatcher, String aliasName, String redirectTo) {
		String prefix = redirectTo.strip();

		Resolved resolved = resolve(dispatcher, prefix);
		CommandNode<CommandSourceStack> end = resolved.node();

		RedirectModifier<CommandSourceStack> modifier = prefixModifier(dispatcher, prefix);

		LiteralArgumentBuilder<CommandSourceStack> alias = literal(aliasName).requires(resolved.requirement());
		if (end.getCommand() != null) {
			alias.executes(ctx -> perform(dispatcher, ctx, prefix));
		}

		if (end.getRedirect() != null) {
			return alias.forward(end.getRedirect(), modifier, resolved.forks());
		}
		if (!resolved.tailHasArguments()) {
			return alias.forward(end, modifier, resolved.forks());
		}

		for (CommandNode<CommandSourceStack> child : end.getChildren()) {
			alias.then(copyNode(dispatcher, prefix, modifier, resolved.forks(), child));
		}
		return alias;
	}

	private record Resolved(CommandNode<CommandSourceStack> node, Predicate<CommandSourceStack> requirement, boolean tailHasArguments, boolean forks) {}

	private static Resolved resolve(CommandDispatcher<CommandSourceStack> dispatcher, String input) {
		StringReader reader = new StringReader(input);
		CommandNode<CommandSourceStack> node = dispatcher.getRoot();
		Predicate<CommandSourceStack> requirement = s -> true;
		boolean tailHasArgs = false;
		boolean forks = false;

		while (reader.canRead()) {
			CommandNode<CommandSourceStack> parent = node;
			if (node.getRedirect() != null) {
				parent = node.getRedirect();
				tailHasArgs = false;
			}

			CommandNode<CommandSourceStack> next = null;
			for (CommandNode<CommandSourceStack> candidate : parent.getRelevantNodes(reader)) {
				StringReader attempt = new StringReader(reader);
				try {
					if (candidate instanceof ArgumentCommandNode<CommandSourceStack, ?> arg) {
						arg.getType().parse(attempt);
					} else {
						candidate.parse(attempt, new CommandContextBuilder<>(dispatcher, null, dispatcher.getRoot(), reader.getCursor()));
					}
				} catch (CommandSyntaxException e) {
					continue;
				}
				if (attempt.canRead() && attempt.peek() != ' ') continue;

				next = candidate;
				reader.setCursor(attempt.getCursor());
				break;
			}

			if (next == null) {
				throw new IllegalArgumentException("Cannot resolve '" + input + "' at position " + reader.getCursor());
			}

			node = next;
			requirement = requirement.and(node.getRequirement());
			if (node instanceof ArgumentCommandNode<?, ?>) tailHasArgs = true;
			if (node.isFork()) forks = true;
			if (reader.canRead()) reader.skip();
		}

		return new Resolved(node, requirement, tailHasArgs, forks);
	}

	// https://buymeacoffee.com/alyssavt/how-i-start-voice-training-start-here
	// https://docs.google.com/document/d/1JDQhtb7Looa7HTlmfG9EXSBA2OrnLiYbcHzO8y3prks/edit?usp=sharing
	// https://www.reddit.com/r/transvoice/comments/d3clhe/

	private static String typed(CommandContext<CommandSourceStack> ctx) {
		int from = ctx.getNodes().getFirst().getRange().getEnd(); // end of the alias literal
		int to = ctx.getRange().getEnd();
		return ctx.getInput().substring(from, to);
	}

	private static int perform(CommandDispatcher<CommandSourceStack> dispatcher, CommandContext<CommandSourceStack> ctx, String prefix) throws CommandSyntaxException {
		int from = ctx.getNodes().getFirst().getRange().getEnd();
		int to = ctx.getRange().getEnd();
		String command = prefix + ctx.getInput().substring(from, to);

		ParseResults<CommandSourceStack> parse = dispatcher.parse(command, ctx.getSource());
		if (parse.getReader().canRead()) {
			if (parse.getExceptions().size() == 1) {
				throw parse.getExceptions().values().iterator().next();
			}
			throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().createWithContext(parse.getReader());
		}

		CommandContext<CommandSourceStack> built = parse.getContext().build(command);
		Command<CommandSourceStack> executor = built.getCommand();
		if (executor == null) {
			throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().createWithContext(parse.getReader());
		}
		return executor.run(built);
	}

	private static RedirectModifier<CommandSourceStack> prefixModifier(CommandDispatcher<CommandSourceStack> dispatcher, String prefix) {
		return ctx -> {
			String command = prefix + typed(ctx);
			ParseResults<CommandSourceStack> parse = dispatcher.parse(command, ctx.getSource());
			if (parse.getReader().canRead()) {
				if (parse.getExceptions().size() == 1) {
					throw parse.getExceptions().values().iterator().next();
				}
				throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().createWithContext(parse.getReader());
			}

			Collection<CommandSourceStack> sources = List.of(ctx.getSource());
			CommandContext<CommandSourceStack> context = parse.getContext().build(command);

			while (context != null) {
				RedirectModifier<CommandSourceStack> modifier = context.getRedirectModifier();
				if (modifier != null) {
					List<CommandSourceStack> next = new ArrayList<>();
					for (CommandSourceStack source : sources) {
						next.addAll(modifier.apply(context.copyFor(source)));
					}
					sources = next;
				}
				context = context.getChild();
			}
			return sources;
		};
	}

	private static ArgumentBuilder<CommandSourceStack, ?> copyNode(CommandDispatcher<CommandSourceStack> dispatcher, String prefix, RedirectModifier<CommandSourceStack> modifier, boolean prefixForks, CommandNode<CommandSourceStack> node) {
		ArgumentBuilder<CommandSourceStack, ?> builder;
		if (node instanceof LiteralCommandNode<CommandSourceStack> lit) {
			builder = literal(lit.getLiteral());
		} else if (node instanceof ArgumentCommandNode<CommandSourceStack, ?> arg) {
			builder = copyArgument(arg);
		} else {
			throw new IllegalArgumentException("Unsupported node type: " + node.getClass());
		}

		builder.requires(node.getRequirement());
		if (node.getCommand() != null) {
			builder.executes(ctx -> perform(dispatcher, ctx, prefix));
		}
		if (node.getRedirect() != null) {
			builder.forward(node.getRedirect(), modifier, prefixForks || node.isFork());
		}
		for (CommandNode<CommandSourceStack> child : node.getChildren()) {
			builder.then(copyNode(dispatcher, prefix, modifier, prefixForks, child));
		}
		return builder;
	}

	private static <T> RequiredArgumentBuilder<CommandSourceStack, T> copyArgument(ArgumentCommandNode<CommandSourceStack, T> arg) {
		ArgumentType<T> type = arg.getType();
		RequiredArgumentBuilder<CommandSourceStack, T> builder = argument(arg.getName(), type);
		if (arg.getCustomSuggestions() != null) {
			builder.suggests(arg.getCustomSuggestions());
		}
		return builder;
	}
}
