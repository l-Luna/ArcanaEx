package arcana.api;

import arcana.aspects.AspectMap;
import arcana.aspects.ScaledAspectMap;
import arcana.items.WandItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * @see arcana.items.FocusItem
 */
public interface Focus{
	
	default ScaledAspectMap castCost(@Nullable ItemStack wand, ItemStack focus, PlayerEntity user){
		return new ScaledAspectMap(deciCastCost(wand, focus, user), 0.1f);
	}
	
	AspectMap deciCastCost(@Nullable ItemStack wand, ItemStack focus, PlayerEntity user);
	
	default ActionResult cast(ItemStack wand, ItemStack focus, PlayerEntity user){
		return ActionResult.PASS;
	}
	
	default ActionResult castOnBlock(ItemStack wand, ItemStack focus, ItemUsageContext ctx){
		return ActionResult.PASS;
	}
	
	default ActionResult castOnEntity(ItemStack wand, ItemStack focus, PlayerEntity user, LivingEntity target){
		return ActionResult.PASS;
	}
	
	default boolean isContinuous(){
		return false;
	}
	
	default void startContinuousCast(ContinuousCastContext ccc){}
	default void tickContinuousCast(ContinuousCastContext ccc){}
	default void endContinuousCast(ContinuousCastContext ccc){}
	
	default void appendWandTooltip(ItemStack stack, List<Text> tooltip){}
	
	@Environment(EnvType.CLIENT)
	default void heldRender(ItemStack wandStack, ItemStack focusStack, WorldRenderContext ctx){}
	
	final class ContinuousCastContext{
		public final ItemStack wand;
		public final ItemStack focus;
		public final PlayerEntity user;
		public final NbtCompound state;
		public final int castTime;
		
		private boolean stopping = false;
		
		public ContinuousCastContext(ItemStack wand, ItemStack focus, PlayerEntity user, NbtCompound state, int castTime){
			this.wand = wand;
			this.focus = focus;
			this.user = user;
			this.state = state;
			this.castTime = castTime;
		}
		
		public boolean requestDrainDeci(AspectMap required){
			return requestDrain(new ScaledAspectMap(required, 0.1f));
		}
		
		public boolean requestDrain(ScaledAspectMap required){
			if(WandItem.aspectsFrom(wand).contains(required)){
				WandItem.updateAspects(wand, stored -> stored.take(required));
				return true;
			}
			return false;
		}
		
		public void rechargeDeci(AspectMap added){
			recharge(new ScaledAspectMap(added, 0.1f));
		}
		
		public void recharge(ScaledAspectMap added){
			WandItem.updateAspects(wand, stored -> stored.addCapped(added, WandItem.capacity(wand)));
		}
		
		public void stop(){
			stopping = true;
		}
		
		public boolean isStopping(){
			return stopping;
		}
	}
}