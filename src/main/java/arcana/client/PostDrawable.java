package arcana.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;

public interface PostDrawable extends Drawable{
	
	void renderAfter(DrawContext context, int mouseX, int mouseY, float delta);
}