package arcana.items.foci.attune_detune;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.GlobalPos;
import net.minecraft.world.World;

public record AttuneState(GlobalPos selectedPos, BlockState rememberedState){

	public static final Codec<AttuneState> CODEC = RecordCodecBuilder.create(i -> i.group(
			GlobalPos.CODEC.fieldOf("selected_pos").forGetter(AttuneState::selectedPos),
			BlockState.CODEC.fieldOf("remembered_state").forGetter(AttuneState::rememberedState)
	).apply(i, AttuneState::new));
	
	public boolean validIn(World world){
		return selectedPos.dimension().equals(world.getRegistryKey()) && world.getBlockState(selectedPos.pos()) == rememberedState;
	}
}