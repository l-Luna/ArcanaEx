package arcana.research.puzzles;

import arcana.research.Puzzle;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

public class Fieldwork extends Puzzle<Void, Void>{
	
	public static final MapCodec<Fieldwork> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Identifier.CODEC.fieldOf("key").forGetter(Puzzle::id)
	).apply(i, Fieldwork::new));
	
	protected Fieldwork(Identifier id){
		super(id);
	}
	
	public MapCodec<Fieldwork> getCodec(){
		return CODEC;
	}
	
	public ComponentType<Void> getProgressType(){
		throw new UnsupportedOperationException("Notes should not be created for fieldwork puzzles");
	}
	
	public Codec<Void> getInteractionCodec(){
		throw new UnsupportedOperationException("Notes should not be created for fieldwork puzzles");
	}
	
	public Void createInitialProgress(ServerWorld world, PlayerEntity player, Random rng){
		throw new UnsupportedOperationException("Notes should not be created for fieldwork puzzles");
	}
	
	public Void applyInteraction(Void progress, Void interaction, ServerWorld world, PlayerEntity player, Random rng){
		return null;
	}
	
	public boolean isComplete(Void progress){
		return false;
	}
	
	public boolean visible(){
		return false;
	}
}