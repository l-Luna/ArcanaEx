package arcana.network;

import arcana.ReflectivelyUtilized;
import arcana.research.Book;
import arcana.research.Puzzle;
import arcana.research.Research;
import arcana.util.NbtUtil;
import com.unascribed.lib39.tunnel.api.NetworkContext;
import com.unascribed.lib39.tunnel.api.S2CMessage;
import com.unascribed.lib39.tunnel.api.annotation.field.MarshalledAs;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PkSyncResearchData extends S2CMessage{
	
	@MarshalledAs("nbt-list")
	List<NbtCompound> bookNbts = new ArrayList<>();
	
	@MarshalledAs("nbt-list")
	List<NbtCompound> puzzleNbts = new ArrayList<>();
	
	@ReflectivelyUtilized
	public PkSyncResearchData(NetworkContext ctx){
		super(ctx);
	}
	
	public PkSyncResearchData(){
		super(Networking.context);
		bookNbts = Research.books.values().stream().map(Book::toNbt).toList();
		puzzleNbts = Research.puzzles.values().stream().map(puzzle -> NbtUtil.from(Map.of("puzzle", Puzzle.TYPE_CODEC.encodeStart(NbtOps.INSTANCE, puzzle).getOrThrow()))).toList();
	}
	
	@Environment(EnvType.CLIENT)
	protected void handle(MinecraftClient client, ClientPlayerEntity player){
		Research.books.clear();
		for(NbtCompound nbt : bookNbts){
			Book book = Book.fromNbt(nbt);
			Research.books.put(book.id(), book);
		}
		
		Research.puzzles.clear();
		for(NbtCompound nbt : puzzleNbts){
			NbtElement element = nbt.get("puzzle");
			Puzzle<?, ?> puzzle = Puzzle.TYPE_CODEC.decode(NbtOps.INSTANCE, element).getOrThrow().getFirst();
			Research.puzzles.put(puzzle.id(), puzzle);
		}
	}
}