package arcana.api;

import arcana.research.Icon;
import arcana.util.InventoryUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public interface FineTunableItem{

	record Choice(Icon icon, Text name, Consumer<ItemStack> apply){}
	record Option(String key, List<Choice> choices, int current){}
	
	List<Option> getOptions(ItemStack stack);
	
	private static boolean isFineTunable(ItemStack stack){
		return stack.getItem() instanceof FineTunableItem fii && !fii.getOptions(stack).isEmpty();
	}
	
	static Optional<ItemStack> chooseItem(PlayerEntity player){
		for(ItemStack stack : player.getHandItems())
			if(isFineTunable(stack))
				return Optional.of(stack);
		return InventoryUtil.fromFirstTrinket(player, stack -> isFineTunable(stack) ? stack : null);
	}
}