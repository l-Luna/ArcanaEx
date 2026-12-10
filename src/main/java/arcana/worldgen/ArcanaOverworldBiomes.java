package arcana.worldgen;

import arcana.ArcanaRegistry;
import com.terraformersmc.biolith.api.biome.BiomePlacement;
import com.terraformersmc.biolith.api.biome.sub.CriterionBuilder;
import com.terraformersmc.biolith.api.surface.SurfaceGeneration;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.gen.surfacebuilder.MaterialRules;

import static arcana.Arcana.arcId;

public class ArcanaOverworldBiomes{
	
	public static void setup(){
		BiomePlacement.addSubOverworld(BiomeKeys.OLD_GROWTH_BIRCH_FOREST, arcBiomeKey("magical_forest"), CriterionBuilder.NEAR_INTERIOR);
		
		RegistryKey<Biome> cavernsKey = arcBiomeKey("crystal_caverns");
		BiomePlacement.addOverworld(cavernsKey, MultiNoiseUtil.createNoiseHypercube(
				MultiNoiseUtil.ParameterRange.of(-1, 1),
				MultiNoiseUtil.ParameterRange.of(-1, 1),
				MultiNoiseUtil.ParameterRange.of(0.3f, 1), // requires some continentalness
				MultiNoiseUtil.ParameterRange.of(-1, 1),
				MultiNoiseUtil.ParameterRange.of(0.3f, 0.9f), // caves depth
				MultiNoiseUtil.ParameterRange.of(0.7f, 1), // requires weirdness
				0
		));
		SurfaceGeneration.addOverworldSurfaceRules(arcId("crystal_caverns"), MaterialRules.condition(
				MaterialRules.biome(cavernsKey),
				MaterialRules.block(ArcanaRegistry.NORITE.getDefaultState()))
		);
	}
	
	public static RegistryKey<Biome> arcBiomeKey(String path){
		return RegistryKey.of(RegistryKeys.BIOME, arcId(path));
	}
}