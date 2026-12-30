package tools.redstone.redstonetools.utils;

import com.mojang.brigadier.*;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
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
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.MessageArgument;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

public class CommandUtils {
	public static LiteralArgumentBuilder<CommandSourceStack> createProperAlias(CommandDispatcher<CommandSourceStack> dispatcher, String aliasName, String redirectTo) {
		Thingyer<CommandSourceStack> thingyer = new Thingyer<>(Commands::literal, Commands::argument);
		return thingyer.createProperAlias(aliasName, redirectTo, dispatcher);
	}

	public static LiteralArgumentBuilder<CommandSourceStack> createProperAlias(String aliasName, CommandNode<CommandSourceStack> redirectTo) {
		return Commands.literal(aliasName).requires(redirectTo.getRequirement()).redirect(redirectTo).executes(redirectTo.getCommand());
	}

	public static class Thingyer<T extends SharedSuggestionProvider> {
		private final Function<String, LiteralArgumentBuilder<T>> literal;
		private final BiFunction<String, ArgumentType<?>, RequiredArgumentBuilder<T, ?>> argument;

		public Thingyer(Function<String, LiteralArgumentBuilder<T>> literal, BiFunction<String, ArgumentType<?>, RequiredArgumentBuilder<T, ?>> argument) {
			this.literal = literal;
			this.argument = argument;
		}

		@SafeVarargs
		public final LiteralArgumentBuilder<T> createProperAlias(String aliasName, String redirectTo, CommandDispatcher<T>... dispatchers) {
			String prefix = redirectTo.strip();

			Resolved resolved = null;
			CommandDispatcher<T> dispatcher = null;
			for (CommandDispatcher<T> candidate : dispatchers) {
				resolved = resolve(candidate, prefix);
				if (resolved != null) {
					dispatcher = candidate;
					break;
				}
			}
			if (resolved == null) throw new IllegalArgumentException("Could not find a suiting command");

			CommandNode<T> end = resolved.node();

			RedirectModifier<T> modifier = prefixModifier(dispatcher, prefix);

			LiteralArgumentBuilder<T> alias = literal(aliasName).requires(resolved.requirement());
			if (end.getCommand() != null) {
				alias.executes(performer(dispatcher, prefix));
			}

			if (end instanceof ArgumentCommandNode<T, ?> arg) {
				ArgumentType<?> type = arg.getType();
				if (type instanceof MessageArgument || (type instanceof StringArgumentType string && string.getType() == StringArgumentType.StringType.GREEDY_PHRASE)) {
					alias.then(argument(arg.getName(), StringArgumentType.greedyString()).executes(performer(dispatcher, prefix)));
					return alias;
				}
			}

			if (end.getRedirect() != null) {
				return alias.forward(end.getRedirect(), modifier, resolved.forks());
			}
			if (!resolved.tailHasArguments()) {
				return alias.forward(end, modifier, resolved.forks());
			}

			for (CommandNode<T> child : end.getChildren()) {
				alias.then(copyNode(dispatcher, prefix, modifier, resolved.forks(), child));
			}
			return alias;
		}

		private final class Resolved {
			private final CommandNode<T> node;
			private final Predicate<T> requirement;
			private final boolean tailHasArguments;
			private final boolean forks;

			private Resolved(CommandNode<T> node, Predicate<T> requirement, boolean tailHasArguments, boolean forks) {
				this.node = node;
				this.requirement = requirement;
				this.tailHasArguments = tailHasArguments;
				this.forks = forks;
			}

			public CommandNode<T> node() {
				return node;
			}

			public Predicate<T> requirement() {
				return requirement;
			}

			public boolean tailHasArguments() {
				return tailHasArguments;
			}

			public boolean forks() {
				return forks;
			}
		}

		private Resolved resolve(CommandDispatcher<T> dispatcher, String input) {
			StringReader reader = new StringReader(input);
			CommandNode<T> node = dispatcher.getRoot();
			Predicate<T> requirement = ignored -> true;
			boolean tailHasArgs = false;
			boolean forks = false;

			while (reader.canRead()) {
				CommandNode<T> parent = node;
				if (node.getRedirect() != null) {
					parent = node.getRedirect();
					tailHasArgs = false;
				}

				CommandNode<T> next = null;
				for (CommandNode<T> candidate : parent.getRelevantNodes(reader)) {
					StringReader attempt = new StringReader(reader);
					try {
						if (candidate instanceof ArgumentCommandNode<T, ?> arg) {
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
					return null;
//					throw new IllegalArgumentException("Cannot resolve '" + input + "' at position " + reader.getCursor());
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

		private String typed(CommandContext<T> ctx) {
			int from = ctx.getNodes().getFirst().getRange().getEnd(); // end of the alias literal
			int to = ctx.getRange().getEnd();
			return ctx.getInput().substring(from, to);
		}

		private CommandDispatcher<?> remote;
		private Consumer<String> sender;

		public void setRemote(CommandDispatcher<?> remote, Consumer<String> sender) {
			this.remote = remote;
			this.sender = sender;
		}

		private String argsOf(CommandContext<T> ctx) {
			int from = ctx.getNodes().getFirst().getRange().getEnd();
			return ctx.getInput().substring(from);
		}

		private Command<T> performer(CommandDispatcher<T> dispatcher, String prefix) {
			return ctx -> {
				String command = prefix + argsOf(ctx);
				if (dispatcher == remote) {
					sender.accept(command);
					return 1;
				}
				return dispatcher.execute(command, ctx.getSource());
			};
		}

		private RedirectModifier<T> prefixModifier(CommandDispatcher<T> dispatcher, String prefix) {
			if (dispatcher == remote) {
				return ctx -> {
					sender.accept(prefix + argsOf(ctx));
					return List.of();
				};
			}
			return ctx -> {
				String command = prefix + typed(ctx);
				ParseResults<T> parse = dispatcher.parse(command, ctx.getSource());
				if (parse.getReader().canRead()) {
					if (parse.getExceptions().size() == 1) {
						throw parse.getExceptions().values().iterator().next();
					}
					throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownCommand().createWithContext(parse.getReader());
				}

				Collection<T> sources = List.of(ctx.getSource());
				CommandContext<T> context = parse.getContext().build(command);

				while (context != null) {
					RedirectModifier<T> modifier = context.getRedirectModifier();
					if (modifier != null) {
						List<T> next = new ArrayList<>();
						for (T source : sources) {
							next.addAll(modifier.apply(context.copyFor(source)));
						}
						sources = next;
					}
					context = context.getChild();
				}
				return sources;
			};
		}

		private ArgumentBuilder<T, ?> copyNode(CommandDispatcher<T> dispatcher, String prefix, RedirectModifier<T> modifier, boolean prefixForks, CommandNode<T> node) {
			ArgumentBuilder<T, ?> builder;
			if (node instanceof LiteralCommandNode<T> lit) {
				builder = literal(lit.getLiteral());
			} else if (node instanceof ArgumentCommandNode<T, ?> arg) {
				builder = copyArgument(arg);
			} else {
				throw new IllegalArgumentException("Unsupported node type: " + node.getClass());
			}

			builder.requires(node.getRequirement());
			if (node.getCommand() != null) {
				builder.executes(performer(dispatcher, prefix));
			}
			if (node.getRedirect() != null) {
				builder.forward(node.getRedirect(), modifier, prefixForks || node.isFork());
			}
			for (CommandNode<T> child : node.getChildren()) {
				builder.then(copyNode(dispatcher, prefix, modifier, prefixForks, child));
			}
			return builder;
		}

		private <S> RequiredArgumentBuilder<T, S> copyArgument(ArgumentCommandNode<T, S> arg) {
			ArgumentType<S> type = arg.getType();
			RequiredArgumentBuilder<T, S> builder = argument(arg.getName(), type);
			if (arg.getCustomSuggestions() != null) {
				builder.suggests(arg.getCustomSuggestions());
			}
			return builder;
		}

		public LiteralArgumentBuilder<T> literal(String literal) {
			return this.literal.apply(literal);
		}

		@SuppressWarnings("unchecked")
		public <S> RequiredArgumentBuilder<T, S> argument(String name, ArgumentType<S> type) {
			return (RequiredArgumentBuilder<T, S>) this.argument.apply(name, type);
		}
	}
}
