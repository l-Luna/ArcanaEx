package arcana.worldgen;

import arcana.ArcanaRegistry;
import com.terraformersmc.biolith.api.biome.BiomePlacement;
import com.terraformersmc.biolith.api.biome.sub.CriterionBuilder;
import com.terraformersmc.biolith.api.surface.SurfaceGeneration;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.noise.DoublePerlinNoiseSampler.NoiseParameters;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.biome.source.util.MultiNoiseUtil;
import net.minecraft.world.gen.surfacebuilder.MaterialRules;

import static arcana.Arcana.arcId;

public class ArcanaOverworldBiomes{
	
	public static final RegistryKey<Biome> MAGICAL_FOREST = arcBiomeKey("magical_forest");
	public static final RegistryKey<Biome> CRYSTAL_CAVERNS = arcBiomeKey("crystal_caverns");
	
	private static final RegistryKey<NoiseParameters> CRYSTAL_CAVERNS_BANDS = arcNoiseKey("crystal_caverns_stone");
	
	public static void setup(){
		BiomePlacement.addSubOverworld(BiomeKeys.OLD_GROWTH_BIRCH_FOREST, MAGICAL_FOREST, CriterionBuilder.NEAR_INTERIOR);
		
		BiomePlacement.addOverworld(CRYSTAL_CAVERNS, MultiNoiseUtil.createNoiseHypercube(
				MultiNoiseUtil.ParameterRange.of(-1, 1),
				MultiNoiseUtil.ParameterRange.of(-1, 1),
				MultiNoiseUtil.ParameterRange.of(0.3f, 1), // requires some continentalness
				MultiNoiseUtil.ParameterRange.of(-1, 1),
				MultiNoiseUtil.ParameterRange.of(0.3f, 0.9f), // caves depth
				MultiNoiseUtil.ParameterRange.of(0.7f, 1), // requires weirdness
				0
		));
		SurfaceGeneration.addOverworldSurfaceRules(arcId("crystal_caverns"), MaterialRules.condition(
				MaterialRules.biome(CRYSTAL_CAVERNS),
				MaterialRules.sequence(
						MaterialRules.condition(
								MaterialRules.noiseThreshold(CRYSTAL_CAVERNS_BANDS, -0.1, 0.1),
								MaterialRules.block(ArcanaRegistry.BALANCED_CRYSTAL.getDefaultState())
						),
						MaterialRules.block(ArcanaRegistry.NORITE.getDefaultState())
				)
		));
	}
	
	public static RegistryKey<Biome> arcBiomeKey(String path){
		return RegistryKey.of(RegistryKeys.BIOME, arcId(path));
	}
	
	public static RegistryKey<NoiseParameters> arcNoiseKey(String path){
		return RegistryKey.of(RegistryKeys.NOISE_PARAMETERS, arcId(path));
	}
}