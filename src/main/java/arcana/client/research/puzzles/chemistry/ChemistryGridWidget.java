package arcana.client.research.puzzles.chemistry;

import arcana.aspects.Aspect;
import arcana.client.AspectRenderHelper;
import arcana.client.PostDrawable;
import arcana.research.puzzles.Chemistry;
import arcana.screens.ResearchTableScreen;
import arcana.util.HexPos;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static arcana.client.RenderHelper.highlight;
import static arcana.client.RenderHelper.within;
import static arcana.client.research.puzzles.chemistry.ChemistryPuzzleDisplay.OVERLAY_TEXTURE;

public class ChemistryGridWidget implements Selectable, Element, PostDrawable{
	
	private final Chemistry puzzle;
	private final int x, y;
	private final ResearchTableScreen screen;
	private Map<HexPos, Aspect> grid;
	private boolean complete;
	
	public ChemistryGridWidget(Chemistry puzzle, int x, int y, ResearchTableScreen screen, Map<HexPos, Aspect> grid){
		this.x = x;
		this.y = y;
		this.puzzle = puzzle;
		this.screen = screen;
		this.grid = grid;
	}
	
	public void updateGrid(Map<HexPos, Aspect> grid){
		this.grid = grid;
	}
	
	public void setComplete(){
		complete = true;
	}
	
	//
	
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta){
		// paper bg
		ctx.drawTexture(OVERLAY_TEXTURE, x, y, 0, 25, 198, 134);
		
		// render slots
		handleSlots((aspect, aspectX, aspectY, pos, isNode) -> {
			if(!(complete || isNode))
				ctx.drawTexture(OVERLAY_TEXTURE, aspectX, aspectY, 0, 0, 20, 20);
			return false;
		});
		
		// show connections underneath
		handleSlots((aspect, aspectX, aspectY, pos, isNode) -> {
			if(aspect != null){
				int turn = 0; // right, upper-right, upper-left
				for(HexPos offset : HexPos.HALF_NEIGHBORS){
					HexPos neighbor = pos.add(offset);
					Aspect there = puzzle.getNodes().containsKey(neighbor) ? puzzle.getNodes().get(neighbor) : grid.get(neighbor);
					if(there != null && there.relatedTo(aspect)){
						switch(turn){
							case 0 -> ctx.drawTexture(OVERLAY_TEXTURE, aspectX + 17, aspectY + 8, 42, 11, 8, 5);
							case 1 -> ctx.drawTexture(OVERLAY_TEXTURE, aspectX + 12, aspectY - 2, 37, 0, 7, 7);
							case 2 -> ctx.drawTexture(OVERLAY_TEXTURE, aspectX + 1, aspectY - 2, 26, 0, 7, 7);
						}
					}
					turn++;
				}
			}
			return false;
		});
		
		// render aspects
		handleSlots((aspect, aspectX, aspectY, pos, isNode) -> {
			if(aspect != null)
				AspectRenderHelper.renderAspect(aspect, ctx, aspectX + 2, aspectY + 2, 0);
			return false;
		});
		
		// and highlights on top
		if(!complete)
			handleSlots((aspect, aspectX, aspectY, pos, isNode) -> {
				if(!puzzle.getNodes().containsKey(pos) && within(mouseX, mouseY, aspectX + 1, aspectY + 2, 18, 16)){
					highlight(ctx, aspectX + 1, aspectY + 2, 18, 16);
					return true;
				}
				return false;
			});
	}
	
	public void renderAfter(DrawContext ctx, int mouseX, int mouseY, float delta){
		handleSlots((aspect, aspectX, aspectY, pos, isNode) -> {
			if(aspect != null && within(mouseX, mouseY, aspectX + 1, aspectY + 2, 18, 16)){
				AspectRenderHelper.renderAspectTooltip(aspect, ctx, mouseX, mouseY);
				return true;
			}
			return false;
		});
	}
	
	public boolean mouseClicked(double mouseX, double mouseY, int button){
		if(complete)
			return false;
		if(!screen.getScreenHandler().getCursorStack().isEmpty())
			return false;
		if(button == 0 && screen.getCursorAspect() == null)
			return false;
		return handleSlots((aspect, aspectX, aspectY, pos, isNode) -> {
			if(within((int)mouseX, (int)mouseY, aspectX + 1, aspectY + 2, 18, 16)){
				if(button == 1 && grid.containsKey(pos)){
					screen.sendPuzzleInteraction(new Chemistry.Interaction.TakeAspect(pos));
					return true;
				}
				if(button == 0 && !grid.containsKey(pos)){
					screen.sendPuzzleInteraction(new Chemistry.Interaction.PutAspect(screen.getCursorAspect(), pos));
					return true;
				}
			}
			return false;
		});
	}
	
	//
	
	private boolean handleSlots(SlotConsumer consumer){
		int gridX = x + 88, gridY = y + 58;
		Set<HexPos> positions = new HashSet<>(HexPos.withinRadius(puzzle.getSize() - 1));
		// in case any nodes are outside of the regular area
		positions.addAll(puzzle.getNodes().keySet());
		for(HexPos pos : positions){
			// not a regular hex grid
			int aspectX = gridX + 20 * pos.q() + 11 * pos.r(), aspectY = gridY + 17 * pos.r();
			if(puzzle.getNodes().containsKey(pos)){
				if(consumer.accept(puzzle.getNodes().get(pos), aspectX, aspectY, pos, true))
					return true;
			}else{
				if(consumer.accept(grid.getOrDefault(pos, null), aspectX, aspectY, pos, false))
					return true;
			}
		}
		
		return false;
	}
	
	private interface SlotConsumer{
		boolean accept(@Nullable Aspect aspect, int aspectX, int aspectY, HexPos pos, boolean isNode);
	}
	
	//
	
	public void setFocused(boolean focused){}
	
	public boolean isFocused(){
		return false;
	}
	
	public SelectionType getType(){
		return SelectionType.NONE;
	}
	
	public void appendNarrations(NarrationMessageBuilder builder){}
}