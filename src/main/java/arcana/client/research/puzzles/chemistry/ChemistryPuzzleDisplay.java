package arcana.client.research.puzzles.chemistry;

import arcana.client.research.PuzzleDisplay;
import arcana.client.research.puzzles.AspectLibraryWidget;
import arcana.research.puzzles.Chemistry;
import arcana.screens.ResearchTableScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.util.Identifier;

import static arcana.Arcana.arcId;
import static arcana.screens.ResearchTableScreen.BG_HEIGHT;
import static arcana.screens.ResearchTableScreen.BG_WIDTH;

public class ChemistryPuzzleDisplay implements PuzzleDisplay<Chemistry.Progress, Chemistry>{
	
	public static final Identifier OVERLAY_TEXTURE = arcId("textures/research/chemistry_overlay.png");
	
	private AspectLibraryWidget library;
	private ButtonWidget combineButton;
	private ChemistryGridWidget grid;
	
	public void populate(Chemistry puzzle, Chemistry.Progress progress, ResearchTableScreen screen){
		int x = (screen.width - BG_WIDTH) / 2, y = (screen.height - BG_HEIGHT) / 2;
		screen.addPuzzleElement(grid = new ChemistryGridWidget(puzzle, x + 119, y + 19, screen, progress.grid()));
		screen.addPuzzleElement(library = new AspectLibraryWidget(screen, x + 9, y + 30, 6, 6, x + 35, y + 144, progress.library()));
		screen.addPuzzleElement(combineButton = library.getCombineButton());
	}
	
	public void update(Chemistry puzzle, Chemistry.Progress progress, ResearchTableScreen screen, boolean complete){
		grid.updateGrid(progress.grid());
		if(complete){
			grid.setComplete();
			screen.remove(library);
			screen.remove(combineButton);
		}else
			library.updateLibrary(progress.library());
	}
}