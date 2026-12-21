package arcana.items.trinkets;

import arcana.api.WarpingItem;
import dev.emi.trinkets.api.TrinketItem;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public class WarpingTrinketItem extends TrinketItem implements WarpingItem{
	
	public WarpingTrinketItem(Settings settings){
		super(settings);
	}
	
	public int warping(ItemStack stack, PlayerEntity player){
		return 2;
	}
}