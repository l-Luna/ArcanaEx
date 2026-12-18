package arcana.items.foci;

import arcana.ArcanaRegistry;
import arcana.aspects.AspectMap;
import arcana.client.particles.CubeParticleEffect;
import arcana.client.particles.CubeParticleStyle;
import arcana.items.FocusItem;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class AttuneDetuneFocusItem extends FocusItem{
	
	public AttuneDetuneFocusItem(Settings settings){
		super(settings);
	}
	
	public AspectMap deciCastCost(@Nullable ItemStack wand, ItemStack focus, PlayerEntity user){
		return new AspectMap();
	}
	
	public ActionResult castOnBlock(ItemUsageContext ctx){
		BlockPos pos = ctx.getBlockPos();
		World world = ctx.getWorld();
		BlockState state = world.getBlockState(pos);
		BlockState rotate = state.rotate(BlockRotation.CLOCKWISE_90);
		for(Direction value : Direction.values()){
			BlockPos neighbor = pos.offset(value);
			rotate = rotate.getStateForNeighborUpdate(value, world.getBlockState(neighbor), world, pos, neighbor);
		}
		if(rotate != state && rotate.canPlaceAt(world, pos)){
			world.setBlockState(pos, rotate);
			world.updateNeighbors(pos, rotate.getBlock());
			world.addParticle(new CubeParticleEffect(ArcanaRegistry.DETUNE_EFFECT, CubeParticleStyle.APPEAR_FAST), pos.getX(), pos.getY(), pos.getZ(), 0, 0, 0);
			return ActionResult.SUCCESS;
		}
		return super.castOnBlock(ctx);
	}
}