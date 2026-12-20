package arcana.items.foci;

import arcana.ArcanaRegistry;
import arcana.aspects.AspectMap;
import arcana.aspects.AspectStack;
import arcana.aspects.Aspects;
import arcana.items.FocusItem;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import static arcana.blocks.WaterloggableBlock.WATERLOGGED;

public class LightFocusItem extends FocusItem{
	
	public LightFocusItem(Settings settings){
		super(settings);
	}
	
	public AspectMap deciCastCost(@Nullable ItemStack wand, ItemStack focus, PlayerEntity user){
		return AspectMap.fromAspectStacks(new AspectStack(Aspects.AIR, 2), new AspectStack(Aspects.FIRE, 2));
	}
	
	public ActionResult castOnBlock(ItemStack wand, ItemStack focus, ItemUsageContext ctx){
		BlockPos toSet = ctx.getBlockPos().offset(ctx.getSide());
		BlockState there = ctx.getWorld().getBlockState(toSet);
		if(there.isAir() || there.isReplaceable()){
			boolean wet = ctx.getWorld().getFluidState(toSet).isOf(Fluids.WATER);
			ctx.getWorld().setBlockState(toSet, ArcanaRegistry.TEMPORARY_LIGHT_BLOCK.getDefaultState().with(WATERLOGGED, wet));
			return ActionResult.SUCCESS;
		}
		return ActionResult.PASS;
	}
}