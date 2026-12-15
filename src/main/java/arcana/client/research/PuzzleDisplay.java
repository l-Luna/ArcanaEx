package arcana.client.research;

import arcana.client.research.puzzles.chemistry.ChemistryPuzzleDisplay;
import arcana.research.Puzzle;
import arcana.research.puzzles.Chemistry;
import arcana.screens.ResearchTableScreen;

public interface PuzzleDisplay<P, T extends Puzzle<P, ?>>{
	
	@SuppressWarnings("unchecked") // java can't narrow the types of P, T in switch branches, even if another method is used
	static <P, T extends Puzzle<P, ?>> PuzzleDisplay<P, T> createDisplay(T puzzle){
		return (PuzzleDisplay<P, T>)switch(puzzle){
			case Chemistry __ -> new ChemistryPuzzleDisplay();
			default -> throw new IllegalStateException("Unexpected value: " + puzzle);
		};
	}
	
	void populate(T puzzle, P progress, ResearchTableScreen screen);
	
	void update(T puzzle, P progress, ResearchTableScreen screen, boolean complete);
}