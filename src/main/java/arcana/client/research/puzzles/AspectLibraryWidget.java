package arcana.client.research.puzzles;

import arcana.aspects.Aspect;
import arcana.aspects.AspectMap;
import arcana.aspects.AspectStack;
import arcana.aspects.Aspects;
import arcana.client.AspectRenderHelper;
import arcana.client.PostDrawable;
import arcana.research.puzzles.Chemistry;
import arcana.screens.ResearchTableScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

import static arcana.client.RenderHelper.highlightWithin;
import static arcana.client.RenderHelper.within;
import static arcana.client.research.puzzles.chemistry.ChemistryPuzzleDisplay.OVERLAY_TEXTURE;

public class AspectLibraryWidget implements Selectable, Element, PostDrawable{
	
	private final ResearchTableScreen screen;
	private final int x, y, width, height, combineX, combineY;
	private final CombineButtonWidget combineButton;
	
	private @NotNull AspectMap library;
	private @Nullable Aspect combineLeft, combineRight;
	
	public AspectLibraryWidget(ResearchTableScreen screen, int x, int y, int width, int height, int combineX, int combineY, @NotNull AspectMap library){
		this.screen = screen;
		this.x = x;
		this.y = y;
		this.width = width;
		this.height = height;
		this.combineX = combineX;
		this.combineY = combineY;
		this.library = library;
		combineButton = new CombineButtonWidget(combineX + 20, combineY + 3);
	}
	
	public void updateLibrary(@NotNull AspectMap library){
		this.library = library;
		if(!library.contains(screen.getCursorAspect()))
			screen.setCursorAspect(null);
		if(!library.contains(combineLeft))
			combineLeft = null;
		if(!library.contains(combineRight))
			combineRight = null;
	}
	
	public CombineButtonWidget getCombineButton(){
		return combineButton;
	}
	
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta){
		ctx.drawTexture(OVERLAY_TEXTURE, combineX - 26, combineY - 7, 0, 192, 100, 26); // sidebar bg
		
		handleSlots((stack, aspectX, aspectY, sort) -> {
			AspectRenderHelper.renderAspectStack(stack, ctx, aspectX, aspectY, 0);
			if(sort == 0)
				highlightWithin(ctx, mouseX, mouseY, aspectX, aspectY, 16);
			return false;
		});
		
		highlightWithin(ctx, mouseX, mouseY, combineX, combineY, 16);
		highlightWithin(ctx, mouseX, mouseY, combineX + 32, combineY, 16);
	}
	
	public void renderAfter(DrawContext ctx, int mouseX, int mouseY, float delta){
		handleSlots((stack, aspectX, aspectY, sort) -> {
			if(within(mouseX, mouseY, aspectX, aspectY, 16)){
				AspectRenderHelper.renderAspectTooltip(stack.type(), ctx, mouseX, mouseY);
				return true;
			}
			return false;
		});
	}
	
	public boolean mouseClicked(double dMouseX, double dMouseY, int button){
		int mouseX = (int)dMouseX, mouseY = (int)dMouseY;
		if(!screen.getScreenHandler().getCursorStack().isEmpty())
			return false;
		
		if(button == 0){
			if(screen.getCursorAspect() != null){
				if(within(mouseX, mouseY, combineX, combineY, 16)){
					combineLeft = screen.getCursorAspect();
					return true;
				}
				if(within(mouseX, mouseY, combineX + 32, combineY, 16)){
					combineRight = screen.getCursorAspect();
					return true;
				}
			}
			
			return handleSlots((stack, aspectX, aspectY, sort) -> {
				if(sort == 0 && within(mouseX, mouseY, aspectX, aspectY, 16)){
					screen.setCursorAspect(stack.type());
					return true;
				}
				return false;
			});
		}
		
		if(button == 1){
			if(combineLeft != null && within(mouseX, mouseY, combineX, combineY, 16)){
				combineLeft = null;
				return true;
			}
			if(combineRight != null && within(mouseX, mouseY, combineX + 32, combineY, 16)){
				combineRight = null;
				return true;
			}
		}
		
		return false;
	}
	
	private boolean handleSlots(SlotConsumer consumer){
		List<AspectStack> aspects = library.asStacks();
		aspects.sort(Comparator.comparing(AspectStack::type));
		for(int i = 0; i < Math.min(aspects.size(), width * height); i++)
			if(consumer.accept(aspects.get(i), x + (i % width) * 17, y + (i / width) * 18, 0))
				return true;
		
		if(combineLeft != null && consumer.accept(combineLeft.stack(1), combineX, combineY, 16))
			return true;
		if(combineRight != null && consumer.accept(combineRight.stack(1), combineX + 32, combineY, 16))
			return true;
		
		return false;
	}
	
	private interface SlotConsumer{
		boolean accept(AspectStack stack, int aspectX, int aspectY, int sort);
	}
	
	// consists of dynamic slots, so cannot be easily focused
	
	public void setFocused(boolean focused){}
	
	public boolean isFocused(){
		return false;
	}
	
	public SelectionType getType(){
		return SelectionType.NONE;
	}
	
	public void appendNarrations(NarrationMessageBuilder builder){}
	
	//
	
	public /* non-static */ class CombineButtonWidget extends ButtonWidget{
		
		public CombineButtonWidget(int x, int y){
			super(x, y, 8, 9, Text.literal(""), null, Supplier::get);
		}
		
		protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta){
			int x = getX(), y = getY();
			if(combineLeft == null || combineRight == null || Aspects.combined(combineLeft, combineRight).isEmpty())
				ctx.drawTexture(OVERLAY_TEXTURE, x, y, 30, 179, 8, 10);
			else{
				if(within(mouseX, mouseY, x, y, 8, 10))
					ctx.drawTexture(OVERLAY_TEXTURE, x, y, 30, 159, 8, 10);
				else
					ctx.drawTexture(OVERLAY_TEXTURE, x, y, 30, 169, 8, 10);
			}
		}
		
		public void onPress(){
			if(combineLeft != null && combineRight != null && Aspects.combined(combineLeft, combineRight).isPresent())
				screen.sendPuzzleInteraction(new Chemistry.Interaction.CombineAspects(combineLeft, combineRight));
		}
	}
}