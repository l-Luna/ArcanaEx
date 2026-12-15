package arcana.research.puzzles;

import arcana.aspects.Aspect;
import arcana.aspects.AspectMap;
import arcana.aspects.Aspects;
import arcana.cca_components.Researcher;
import arcana.items.components.ArcanaDataComponents;
import arcana.research.BuiltinResearch;
import arcana.research.Puzzle;
import arcana.research.Research;
import arcana.util.CodecUtil;
import arcana.util.HexPos;
import com.google.common.graph.GraphBuilder;
import com.google.common.graph.MutableGraph;
import com.google.common.graph.Traverser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.random.Random;

import java.util.*;


public class Chemistry extends Puzzle<Chemistry.Progress, Chemistry.Interaction>{
	
	public record Progress(AspectMap library, Map<HexPos, Aspect> grid){
		public static final Codec<Progress> CODEC = RecordCodecBuilder.create(i -> i.group(
				AspectMap.CODEC.fieldOf("library").forGetter(Progress::library),
				CodecUtil.assocListCodec(HexPos.CODEC, Aspect.CODEC).fieldOf("grid").forGetter(Progress::grid)
		).apply(i, Progress::new));
	}
	
	public sealed interface Interaction{
		Codec<Interaction> CODEC = CodecUtil.classDispatch(Map.of(
				CombineAspects.class, CombineAspects.CODEC,
				PutAspect.class, PutAspect.CODEC,
				TakeAspect.class, TakeAspect.CODEC
		));
		
		record CombineAspects(Aspect left, Aspect right) implements Interaction{
			private static final MapCodec<CombineAspects> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
					Aspect.CODEC.fieldOf("left").forGetter(CombineAspects::left),
					Aspect.CODEC.fieldOf("right").forGetter(CombineAspects::right)
			).apply(i, CombineAspects::new));
		}
		record PutAspect(Aspect aspect, HexPos pos) implements Interaction{
			private static final MapCodec<PutAspect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
					Aspect.CODEC.fieldOf("aspect").forGetter(PutAspect::aspect),
					HexPos.CODEC.fieldOf("pos").forGetter(PutAspect::pos)
			).apply(i, PutAspect::new));
		}
		record TakeAspect(HexPos pos) implements Interaction{
			private static final MapCodec<TakeAspect> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
					HexPos.CODEC.fieldOf("pos").forGetter(TakeAspect::pos)
			).apply(i, TakeAspect::new));
		}
	}
	
	public static final MapCodec<Chemistry> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Identifier.CODEC.fieldOf("key").forGetter(Puzzle::id),
			Codec.unboundedMap(HexPos.STRING_CODEC, Aspect.CODEC).fieldOf("nodes").forGetter(Chemistry::getNodes),
			Codec.INT.optionalFieldOf("size", 4).forGetter(Chemistry::getSize)
	).apply(i, Chemistry::new));
	
	private final LinkedHashMap<HexPos, Aspect> nodes;
	private final int size;
	
	protected Chemistry(Identifier id, Map<HexPos, Aspect> nodes, int size){
		super(id);
		this.nodes = new LinkedHashMap<>(nodes);
		this.size = size;
	}
	
	public Map<HexPos, Aspect> getNodes(){
		return nodes;
	}
	
	public int getSize(){
		return size;
	}
	
	public MapCodec<Chemistry> getCodec(){
		return CODEC;
	}
	
	public ComponentType<Progress> getProgressType(){
		return ArcanaDataComponents.CHEMISTRY_PROGRESS;
	}
	
	public Codec<Interaction> getInteractionCodec(){
		return Interaction.CODEC;
	}
	
	public Progress createInitialProgress(ServerWorld world, PlayerEntity player, Random rng){
		boolean hasMastery = Researcher.from(player).isEntryComplete(Research.getEntry(BuiltinResearch.researchMasteryEntry));
		AspectMap aspects = new AspectMap();
		for(Aspect primal : Aspects.primals)
			aspects.add(primal, hasMastery ? rng.nextBetween(11, 19) : rng.nextBetween(9, 17));
		return new Progress(aspects, Map.of());
	}
	
	public Progress applyInteraction(Progress progress, Interaction interaction, ServerWorld world, PlayerEntity player, Random rng){
		return switch(interaction){
			case Interaction.CombineAspects(Aspect left, Aspect right) -> {
				Aspect combined = Aspects.combined(left, right).orElse(null);
				if(combined != null && progress.library.contains(left) && progress.library.contains(right)){
					AspectMap newLibrary = progress.library.copy();
					newLibrary.take(left, 1);
					newLibrary.take(right, 1);
					newLibrary.add(combined, 1);
					yield new Progress(newLibrary, progress.grid);
				}
				yield progress;
			}
			case Interaction.PutAspect(Aspect aspect, HexPos pos) -> {
				if(!progress.grid.containsKey(pos) && !nodes.containsKey(pos) && progress.library.contains(aspect) && pos.length() < size){
					AspectMap newLibrary = progress.library.copy();
					Map<HexPos, Aspect> newGrid = new HashMap<>(progress.grid);
					newLibrary.take(aspect, 1);
					newGrid.put(pos, aspect);
					yield new Progress(newLibrary, newGrid);
				}
				yield progress;
			}
			case Interaction.TakeAspect(HexPos pos) -> {
				if(progress.grid.containsKey(pos)){
					Map<HexPos, Aspect> newGrid = new HashMap<>(progress.grid);
					AspectMap newLibrary = progress.library.copy();
					Aspect removed = newGrid.remove(pos);
					
					if(removed != null){
						Researcher r = Researcher.from(player);
						boolean hasExpertise = r.isEntryComplete(Research.getEntry(BuiltinResearch.researchExpertiseEntry));
						boolean hasMastery = r.isEntryComplete(Research.getEntry(BuiltinResearch.researchMasteryEntry));
						float returnChance = hasMastery ? 0.5f : hasExpertise ? 0.25f : 0;
						if(rng.nextFloat() < returnChance)
							newLibrary.add(removed, 1);
					}
					
					yield new Progress(newLibrary, newGrid);
				}
				yield progress;
			}
		};
	}
	
	@SuppressWarnings("UnstableApiUsage")
	public boolean isComplete(Progress progress){
		if(nodes.size() <= 1)
			return true; // don't do this
		// build graph of the grid
		Map<HexPos, Aspect> combinedGrid = new HashMap<>(progress.grid);
		combinedGrid.putAll(nodes);
		MutableGraph<HexPos> graph = GraphBuilder.undirected().build();
		for(Map.Entry<HexPos, Aspect> entry : combinedGrid.entrySet())
			for(HexPos offset : HexPos.HALF_NEIGHBORS){
				HexPos neighbor = entry.getKey().add(offset);
				Aspect there = combinedGrid.get(neighbor);
				if(there != null && entry.getValue().relatedTo(there))
					graph.putEdge(entry.getKey(), neighbor);
			}
		// check that all nodes are reachable from first node
		Set<HexPos> reachable = new HashSet<>();
		HexPos root = nodes.firstEntry().getKey();
		if(graph.nodes().contains(root))
			Traverser.forGraph(graph).breadthFirst(root).forEach(reachable::add);
		return reachable.containsAll(nodes.keySet());
	}
}