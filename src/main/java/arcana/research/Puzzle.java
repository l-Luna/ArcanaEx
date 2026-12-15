package arcana.research;

import com.google.common.collect.BiMap;
import com.google.common.collect.HashBiMap;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import java.util.function.Function;

public abstract class Puzzle<P, I>{
	
	public static final BiMap<String, MapCodec<? extends Puzzle<?, ?>>> TYPES = HashBiMap.create();
	public static final Codec<Puzzle<?, ?>> TYPE_CODEC = Codec
			.<MapCodec<? extends Puzzle<?, ?>>>stringResolver(TYPES.inverse()::get, TYPES::get)
			.dispatch(Puzzle::getCodec, Function.identity());
	
	//
	
	private final Identifier id;
	
	protected Puzzle(Identifier id){
		this.id = id;
	}
	
	public Identifier id(){
		return id;
	}
	
	public boolean visible(){
		return true;
	}
	
	public abstract MapCodec<? extends Puzzle<P, I>> getCodec();
	
	public abstract ComponentType<P> getProgressType();
	
	public abstract Codec<I> getInteractionCodec();
	
	public abstract P createInitialProgress(ServerWorld world, PlayerEntity player, Random rng);
	
	public abstract P applyInteraction(P progress, I interaction, ServerWorld world, PlayerEntity player, Random rng);
	
	public abstract boolean isComplete(P progress);
}