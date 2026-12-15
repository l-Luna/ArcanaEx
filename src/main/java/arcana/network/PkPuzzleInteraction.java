package arcana.network;

import arcana.ArcanaRegistry;
import arcana.ReflectivelyUtilized;
import arcana.items.components.ArcanaDataComponents;
import arcana.research.Puzzle;
import arcana.research.Research;
import arcana.screens.ResearchTableScreen;
import com.unascribed.lib39.tunnel.api.C2SMessage;
import com.unascribed.lib39.tunnel.api.NetworkContext;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class PkPuzzleInteraction extends C2SMessage{
	
	Identifier puzzleId;
	NbtCompound interactionTag;
	
	@ReflectivelyUtilized
	public PkPuzzleInteraction(NetworkContext ctx){
		super(ctx);
	}
	
	public <I> PkPuzzleInteraction(Puzzle<?, I> puzzle, I interaction){
		super(Networking.context);
		puzzleId = puzzle.id();
		NbtElement interactionElem = puzzle.getInteractionCodec().encodeStart(NbtOps.INSTANCE, interaction).getOrThrow();
		interactionTag = new NbtCompound();
		interactionTag.put("interaction", interactionElem);
	}
	
	protected void handle(ServerPlayerEntity player){
		if(!(player.currentScreenHandler instanceof ResearchTableScreen.Handler handler))
			return;
		
		Inventory inventory = handler.inventory;
		ItemStack notesStack = inventory.getStack(1);
		if(!notesStack.isOf(ArcanaRegistry.RESEARCH_NOTES))
			return;
		Identifier puzzleId = notesStack.get(ArcanaDataComponents.RESEARCH_NOTE_PUZZLE_ID);
		Puzzle<?, ?> puzzle = Research.getPuzzle(puzzleId);
		if(puzzle == null || !this.puzzleId.equals(puzzleId))
			return;
		
		handlePuzzle(puzzle, notesStack, inventory, player);
	}
	
	private <P, I> void handlePuzzle(Puzzle<P, I> puzzle, ItemStack stack, Inventory inventory, ServerPlayerEntity player){
		NbtElement interactionElem = interactionTag.get("interaction");
		I interaction = puzzle.getInteractionCodec().decode(NbtOps.INSTANCE, interactionElem).getOrThrow().getFirst();
		P progress = stack.get(puzzle.getProgressType());
		P nextProgress = puzzle.applyInteraction(progress, interaction, player.getServerWorld(), player, player.getRandom());
		ItemStack nextStack;
		if(puzzle.isComplete(nextProgress))
			nextStack = stack.copyComponentsToNewStack(ArcanaRegistry.COMPLETE_RESEARCH_NOTES, 1);
		else
			nextStack = stack;
		nextStack.set(puzzle.getProgressType(), nextProgress);
		inventory.setStack(1, nextStack);
	}
}