package arcana.client.renderers;

import arcana.items.FocusItem;
import arcana.items.WandItem;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public final class HeldFocusRenderer{
	
	public static void render(WorldRenderContext ctx){
		PlayerEntity player = MinecraftClient.getInstance().player;
		if(player == null || player.isSpectator())
			return;
		
		ItemStack wandStack = null;
		if(player.getMainHandStack().getItem() instanceof WandItem)
			wandStack = player.getMainHandStack();
		else if(player.getOffHandStack().getItem() instanceof WandItem)
			wandStack = player.getOffHandStack();
		if(wandStack == null)
			return;
		ItemStack focusStack = WandItem.focusFrom(wandStack);
		if(focusStack.isEmpty() || !(focusStack.getItem() instanceof FocusItem focusItem))
			return;
		
		ctx.profiler().push("arcana:held_focus");
		focusItem.heldRender(wandStack, focusStack, ctx);
		ctx.profiler().pop();
	}
}