package arcana.client.renderers;

import arcana.api.FineTunableItem;
import arcana.client.ArcanaInputs;
import arcana.client.RenderHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.item.ItemStack;

import java.util.List;

public class FineTuneHudRenderer{
	
	public static void renderHud(DrawContext ctx, RenderTickCounter counter){
		if(!ArcanaInputs.FINE_TUNE.isPressed())
			return;
		
		MinecraftClient client = MinecraftClient.getInstance();
		ItemStack fineTuneStack = FineTunableItem.chooseItem(client.player).orElse(null);
		if(fineTuneStack == null)
			return;
		FineTunableItem fii = (FineTunableItem)fineTuneStack.getItem();
		List<FineTunableItem.Option> options = fii.getOptions(fineTuneStack);
		for(int o = 0; o < options.size(); o++){
			FineTunableItem.Option option = options.get(o);
			List<FineTunableItem.Choice> choices = option.choices();
			for(int c = 0; c < choices.size(); c++){
				FineTunableItem.Choice choice = choices.get(c);
				int xx = 25 + o * 30, yy = 25 + c * 20;
				if(c == option.current())
					xx += 10;
				RenderHelper.renderIcon(ctx, choice.icon(), xx, yy, 0);
				ctx.drawText(client.textRenderer, choice.name(), xx + 18, yy + 5, 0xFFFFFF, true);
			}
		}
		
		// capture scrolls...
	}
}