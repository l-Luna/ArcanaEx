package arcana.screens;

import arcana.ArcanaRegistry;
import arcana.aspects.Aspect;
import arcana.blocks.ResearchTableBlock;
import arcana.blocks.be.ResearchTableBlockEntity;
import arcana.client.AspectRenderHelper;
import arcana.client.PostDrawable;
import arcana.client.research.PuzzleDisplay;
import arcana.items.ResearchNotesItem;
import arcana.items.components.ArcanaDataComponents;
import arcana.network.PkPuzzleInteraction;
import arcana.research.Puzzle;
import arcana.research.Research;
import arcana.util.ArrayInventory;
import arcana.util.InventoryUtil;
import net.minecraft.block.BlockState;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Drawable;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerListener;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static arcana.Arcana.arcId;

public class ResearchTableScreen extends HandledScreen<ResearchTableScreen.Handler> implements ScreenHandlerListener{
	
	private record DisplayedPuzzle<P, T extends Puzzle<P, ?>>(T puzzle, PuzzleDisplay<P, T> display){}
	
	private static final Identifier TEXTURE = arcId("textures/gui/container/research_table.png");
	public static final int BG_WIDTH = 338, BG_HEIGHT = 241;
	
	private @Nullable Aspect cursorAspect;
	private @Nullable ResearchTableScreen.DisplayedPuzzle<?, ?> displayed;
	private final List<Element> puzzleElements = new ArrayList<>();
	
	public ResearchTableScreen(Handler handler, PlayerInventory inventory, Text title){
		super(handler, inventory, title);
	}
	
	protected void init(){
		backgroundWidth = 338;
		backgroundHeight = 241;
		super.init();
		titleY = -100;
		handler.addListener(this);
	}
	
	protected void drawBackground(DrawContext ctx, float delta, int mouseX, int mouseY){
		ctx.drawTexture(TEXTURE, x, y, 0, (float)0, (float)0, backgroundWidth, backgroundHeight, 338, 338);
	}
	
	public void render(DrawContext ctx, int mouseX, int mouseY, float delta){
		renderBackground(ctx, mouseX, mouseY, delta);
		super.render(ctx, mouseX, mouseY, delta);
		if(cursorAspect == null)
			drawMouseoverTooltip(ctx, mouseX, mouseY);
		if(cursorAspect != null)
			AspectRenderHelper.renderAspect(cursorAspect, ctx, mouseX, mouseY, 1000);
		if(handler.getCursorStack().isEmpty() && cursorAspect == null)
			for(Element child : children())
				if(child instanceof PostDrawable pd)
					pd.renderAfter(ctx, mouseX, mouseY, delta);
	}
	
	protected void drawForeground(DrawContext ctx, int mouseX, int mouseY){}
	
	public boolean mouseClicked(double mouseX, double mouseY, int button){
		if(button == 1 && getCursorAspect() != null){
			setCursorAspect(null);
			return true;
		}
		boolean response = super.mouseClicked(mouseX, mouseY, button);
		if(!handler.getCursorStack().isEmpty())
			setCursorAspect(null);
		return response;
	}
	
	private void clearPuzzleElements(){
		cursorAspect = null;
		displayed = null;
		for(Element element : puzzleElements)
			remove(element);
		puzzleElements.clear();
	}
	
	public @Nullable Aspect getCursorAspect(){
		return cursorAspect;
	}
	
	public void setCursorAspect(@Nullable Aspect cursorAspect){
		this.cursorAspect = cursorAspect;
	}
	
	public void sendPuzzleInteraction(Object interaction){
		if(displayed != null)
			sendPuzzleInteraction(displayed.puzzle, interaction);
	}
	
	private <I> void sendPuzzleInteraction(Puzzle<?, I> puzzle, Object interaction){
		new PkPuzzleInteraction(puzzle, (I)interaction).sendToServer();
	}
	
	public <T extends Element & Drawable & Selectable> void addPuzzleElement(T element){
		puzzleElements.add(addDrawableChild(element));
	}
	
	public void remove(Element child){
		super.remove(child);
	}
	
	public void onSlotUpdate(ScreenHandler handler, int slot, ItemStack stack){
		if(slot != 37)
			return;
		
		if(stack.isEmpty()
				|| !(stack.isOf(ArcanaRegistry.RESEARCH_NOTES) || stack.isOf(ArcanaRegistry.COMPLETE_RESEARCH_NOTES))
				|| !stack.getComponents().contains(ArcanaDataComponents.RESEARCH_NOTE_PUZZLE_ID)){
			clearPuzzleElements();
			return;
		}
		
		Puzzle<?, ?> newPuzzle = Research.getPuzzle(stack.get(ArcanaDataComponents.RESEARCH_NOTE_PUZZLE_ID));
		if(newPuzzle == null){
			clearPuzzleElements();
			return;
		}
		
		if(displayed != null && Objects.equals(displayed.puzzle.id(), newPuzzle.id()))
			updateDisplay(displayed, stack);
		else{
			clearPuzzleElements();
			createDisplay(newPuzzle, stack);
		}
	}
	
	private <P, T extends Puzzle<P, ?>> void createDisplay(T puzzle, ItemStack stack){
		P progress = stack.get(puzzle.getProgressType());
		PuzzleDisplay<P, T> puzzleDisplay = PuzzleDisplay.createDisplay(puzzle);
		displayed = new DisplayedPuzzle<>(puzzle, puzzleDisplay);
		puzzleDisplay.populate(puzzle, progress, this);
		if(stack.isOf(ArcanaRegistry.COMPLETE_RESEARCH_NOTES))
			puzzleDisplay.update(puzzle, progress, this, true);
	}
	
	private <P, T extends Puzzle<P, ?>> void updateDisplay(DisplayedPuzzle<P, T> displayed, ItemStack stack){
		P progress = stack.get(displayed.puzzle.getProgressType());
		boolean complete = stack.isOf(ArcanaRegistry.COMPLETE_RESEARCH_NOTES);
		displayed.display.update(displayed.puzzle, progress, this, complete);
		if(complete)
			setCursorAspect(null);
	}
	
	public void onPropertyUpdate(ScreenHandler handler, int property, int value){}
	
	public static class Handler extends ScreenHandler{
		
		public final Inventory inventory;
		
		public Handler(int syncId, PlayerInventory playerInv){
			this(syncId, playerInv, ScreenHandlerContext.EMPTY);
		}
		
		public Handler(int syncId, PlayerInventory inv, ScreenHandlerContext ctx){
			super(ArcanaRegistry.RESEARCH_TABLE_SCREEN_HANDLER, syncId);
			
			// player inventory
			for(int i = 0; i < 3; ++i)
				for(int j = 0; j < 9; ++j)
					addSlot(new Slot(inv, j + i * 9 + 9, 119 + j * 18, 181 + i * 18));
			
			// compact hotbar
			for(int i = 0; i < 3; i++)
				for(int j = 0; j < 3; j++)
					addSlot(new Slot(inv, j + i * 3, 59 + j * 18, 181 + i * 18));
			
			// TODO: sketchy
			ArrayInventory inventory = ctx.get((world, pos) -> {
				BlockState state = world.getBlockState(pos);
				if(!state.get(ResearchTableBlock.LEFT))
					pos = pos.offset(state.get(ResearchTableBlock.FACING));
				return ((ResearchTableBlockEntity)world.getBlockEntity(pos)).inventory;
			}).orElse(new ArrayInventory(2));
			
			addSlot(new Slot(inventory, 0, 74, 10){
				public boolean canInsert(ItemStack stack){
					return stack.getItem() == ArcanaRegistry.SCRIBING_TOOLS;
				}
				
				public void markDirty(){
					super.markDirty();
					onContentChanged(inventory);
				}
			});
			addSlot(new Slot(inventory, 1, 92, 10){
				public boolean canInsert(ItemStack stack){
					return stack.getItem() instanceof ResearchNotesItem;
				}
				
				public void markDirty(){
					super.markDirty();
					onContentChanged(inventory);
				}
			});
			
			this.inventory = inventory;
		}
		
		public ItemStack quickMove(PlayerEntity player, int index){
			return InventoryUtil.quickMove(this, inventory, index);
		}
		
		public boolean canUse(PlayerEntity player){
			return inventory.canPlayerUse(player);
		}
	}
}