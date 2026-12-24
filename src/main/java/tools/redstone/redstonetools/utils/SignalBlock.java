package tools.redstone.redstonetools.utils;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class SignalBlock {
	public static final SignalBlock BARREL = new SignalBlock(Blocks.BARREL, SignalBlockSupplier.container(27, Blocks.BARREL.asItem()));
	public static final SignalBlock COMMAND_BLOCK = new SignalBlock(Blocks.COMMAND_BLOCK, SignalBlockSupplier.commandBlock());
	public static final SignalBlock AUTO = new SignalBlock(null, null);

	public static final List<SignalBlock> values = new ArrayList<>();

	static {
		values.addAll(List.of(
			BARREL,
			COMMAND_BLOCK,
			AUTO
		));

		values.addAll(List.of(
			ofContainer(Blocks.CHEST, 27),
			ofContainer(Blocks.TRAPPED_CHEST, 27),
			ofContainer(Blocks.SHULKER_BOX, 27),
			ofContainer(Blocks.DISPENSER, 9),
			ofContainer(Blocks.DROPPER, 9),
			ofContainer(Blocks.HOPPER, 5),
			ofContainer(Blocks.BREWING_STAND, 5),
			ofContainer(Blocks.FURNACE, 5),
			ofContainer(Blocks.SMOKER, 3),
			ofContainer(Blocks.BLAST_FURNACE, 3)
		));

		values.addAll(List.of(
			of(Blocks.JUKEBOX, SignalBlockSupplier.jukeBox()),
			of(Blocks.LECTERN, SignalBlockSupplier.lectern())
		));

		values.addAll(List.of(
			of(Blocks.CHISELED_BOOKSHELF, SignalBlockSupplier.chiseledBookshelf()),
			of(Blocks.CAKE, SignalBlockSupplier.cake()),
			of(Blocks.COMPOSTER, SignalBlockSupplier.composter()),
			of(Blocks.BEE_NEST, SignalBlockSupplier.beehive(Items.BEE_NEST)),
			of(Blocks.BEEHIVE, SignalBlockSupplier.beehive(Items.BEEHIVE)),
			ofContainer(Blocks.DECORATED_POT, 1)
		));

		values.add(of(Blocks.CRAFTER, SignalBlockSupplier.crafter()));

		//? if >=26.2 {
		Block copperChest = Blocks.COPPER_CHEST.weathering().unaffected();
		Block statue = Blocks.COPPER_GOLEM_STATUE.weathering().unaffected();
		//?} elif >=1.21.10 {
       /*Block bulb = Blocks.COPPER_BULB;
       Block copperChest = Blocks.COPPER_CHEST;
       Block statue = Blocks.COPPER_GOLEM_STATUE;
       *///?}

		//? if >=1.21.10 {
		values.add(ofContainer(copperChest, 27));
		values.add(of(statue, SignalBlockSupplier.copperGolemStatue(statue.asItem())));
		//?}
	}

	private static SignalBlock ofContainer(Block block, int slots) {
		return new SignalBlock(block, SignalBlockSupplier.container(slots, block.asItem()));
	}

	public static SignalBlock of(Block block, SignalBlockSupplier supplier) {
		return new SignalBlock(block, supplier);
	}

	/**
	 * Signal strength at which {@code /ssb} switches from a container to a command block.
	 *
	 * <p>26.2 validates container contents strictly, so overstacked slots are dropped and a
	 * container can no longer exceed 15. Below 26.2 the overstacking trick still works, so the
	 * container is used up to the point where a comparator can no longer read it.
	 */
	//? if <26.2 {
	/*private static final int COMMAND_BLOCK_THRESHOLD = 1780;
	 *///?} else
	private static final int COMMAND_BLOCK_THRESHOLD = 16;

	private final Block block;
	private final SignalBlockSupplier supplier;

	SignalBlock(Block block, SignalBlockSupplier supplier) {
		this.block = block;
		this.supplier = supplier;
	}

	public static SignalBlock getBestBlock(int signal) {
		return signal < COMMAND_BLOCK_THRESHOLD
				? BARREL
				: COMMAND_BLOCK;
	}

	public ItemStack getItemStack(int signal) {
		if (block == null || supplier == null)
			return getBestBlock(signal).getItemStack(signal);

		return supplier.getItemStack(block, signal);
	}

	public Block block() {
		return this.block;
	}

	@Override
	public String toString() {
		return this.block().toString();
	}

}
