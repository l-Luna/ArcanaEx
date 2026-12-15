package arcana.network;

import arcana.ArcanaRegistry;
import arcana.ReflectivelyUtilized;
import arcana.items.components.ArcanaDataComponents;
import arcana.research.Puzzle;
import arcana.research.Research;
import com.unascribed.lib39.tunnel.api.C2SMessage;
import com.unascribed.lib39.tunnel.api.NetworkContext;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.NotNull;

public class PkGetNote extends C2SMessage{
	
	Identifier puzzleId;
	
	@ReflectivelyUtilized
	public PkGetNote(NetworkContext ctx){
		super(ctx);
	}
	
	public PkGetNote(Identifier puzzleId){
		super(Networking.context);
		this.puzzleId = puzzleId;
	}
	
	protected void handle(ServerPlayerEntity player){
		if(!canGetNote(player))
			return;
		Puzzle<?, ?> puzzle = Research.getPuzzle(puzzleId);
		ItemStack noteStack = getInitialStack(player, puzzle);
		if(!player.giveItemStack(noteStack)){
			ItemEntity itemEntity = player.dropItem(noteStack, false);
			if(itemEntity != null){
				itemEntity.resetPickupDelay();
				itemEntity.setOwner(player.getUuid());
			}
		}
		
		player.getInventory().remove(x -> x.isOf(Items.PAPER), 1, player.playerScreenHandler.getCraftingInput());
	}
	
	private @NotNull <P> ItemStack getInitialStack(ServerPlayerEntity player, Puzzle<P, ?> puzzle){
		ItemStack noteStack = new ItemStack(ArcanaRegistry.RESEARCH_NOTES);
		noteStack.set(ArcanaDataComponents.RESEARCH_NOTE_PUZZLE_ID, puzzleId);
		noteStack.set(puzzle.getProgressType(), puzzle.createInitialProgress(player.getServerWorld(), player, player.getRandom()));
		return noteStack;
	}
	
	public static boolean canGetNote(PlayerEntity player){
		return player.getInventory().contains(new ItemStack(Items.PAPER));
	}
}