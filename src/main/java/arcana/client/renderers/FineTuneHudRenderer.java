package arcana.client.renderers;

import arcana.api.FineTunableItem;
import arcana.client.ArcanaInputs;
import arcana.client.RenderHelper;
import arcana.network.PkFineTune;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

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
		if(options.isEmpty())
			return;
		
		final int space = 20, buffer = (space - 16) / 2;
		int x = ctx.getScaledWindowWidth() / 2, y = ctx.getScaledWindowHeight() - 65;
		ctx.getMatrices().push();
		ctx.getMatrices().translate(x, y, 0);
		
		for(int o = 0; o < options.size(); o++){
			FineTunableItem.Option option = options.get(o);
			List<FineTunableItem.Choice> choices = option.choices();
			int oX = -choices.size() * (space/2);
			
			Text currentName = Text.translatable(option.key(), choices.get(option.current()).name());
			ctx.drawText(client.textRenderer, currentName, -client.textRenderer.getWidth(currentName)/2, -18, 0xFFFFFF, true);
			
			for(int c = 0; c < choices.size(); c++){
				FineTunableItem.Choice choice = choices.get(c);
				int xx = oX + c * space + buffer, yy = o * 20;
				if(c == option.current())
					yy -= 4;
				RenderHelper.renderIcon(ctx, choice.icon(), xx, yy, 0);
			}
		}
		
		ctx.getMatrices().pop();
	}
	
	public static boolean tryScroll(PlayerEntity player, double scrollAmount){
		int dir = (int)Math.signum(scrollAmount);
		if(dir == 0) // probably move this check up?
			return false;
		
		ItemStack fineTuneStack = FineTunableItem.chooseItem(player).orElse(null);
		if(fineTuneStack == null)
			return false;
		
		FineTunableItem fii = (FineTunableItem)fineTuneStack.getItem();
		List<FineTunableItem.Option> options = fii.getOptions(fineTuneStack);
		if(options.isEmpty())
			return false;
		
		int selectedOption = 0; // TODO: option switching
		FineTunableItem.Option option = options.get(selectedOption);
		int size = option.choices().size();
		if(size <= 1)
			return false;
		
		int nextChoice = (option.current() - dir + /* stay positive */ size) % size;
		option.choices().get(nextChoice).apply().accept(fineTuneStack);
		new PkFineTune(selectedOption, nextChoice).sendToServer();
		return true;
	}
}