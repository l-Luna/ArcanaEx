package arcana.api;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Set;

// implemented on blocks that are valid targets for attune/detune
public interface Attunable{
	
	boolean supportsAttunement(World world, BlockPos pos);
	Set<BlockPos> getTargets(World world, BlockPos pos);
	Set<BlockPos> suggestTargets(World world, BlockPos pos);
	boolean hasMultiTarget(World world, BlockPos pos);
	boolean attuneTo(World world, BlockPos pos, BlockPos targetPos, PlayerEntity player, boolean disconnect);
}