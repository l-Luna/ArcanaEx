package arcana.items.components;

import arcana.ArcanaRegistry;
import arcana.aspects.AspectMap;
import arcana.aspects.AspectStack;
import arcana.items.foci.attune_detune.AttuneState;
import arcana.items.foci.attune_detune.ConfigureMode;
import arcana.research.puzzles.Chemistry;
import arcana.util.ArrayInventory;
import arcana.util.CodecUtil;
import arcana.world.NodeType;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.component.ComponentType;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;

import java.util.UUID;

import static arcana.Arcana.arcId;

public class ArcanaDataComponents{
	
	// initialised before ArcanaRegistry, so items are still nonexistent
	
	// generic
	public static final ComponentType<Integer> RADIUS = create(Codec.INT);
	public static final ComponentType<NodeType> NODE_TYPE = create(NodeType.CODEC);
	public static final ComponentType<ResearchCompletionComponent> RESEARCH_COMPLETION = create(ResearchCompletionComponent.CODEC);
	
	public static final ComponentType<AspectMap> STORED_ASPECTS = create(AspectMap.CODEC);
	public static final ComponentType<AspectStack> STORED_SINGLE_ASPECT = create(AspectStack.CODEC);
	
	// behavioral
	public static final ComponentType<ArcanaRegistry.Tab> SUBTAB = create(CodecUtil.enumCodec(ArcanaRegistry.Tab.values()));
	public static final ComponentType<FragileComponent> FRAGILE = create(FragileComponent.CODEC);
	
	// item specific
	public static final ComponentType<ArrayInventory> FOCUS_POUCH_INVENTORY = create(ArrayInventory.CODEC);
	
	public static final ComponentType<StorageMapComponent> HOLDING_JUG_CONTENTS = create(StorageMapComponent.CODEC);
	
	public static final ComponentType<UUID> MAGIC_MIRROR_TAG = create(Uuids.CODEC);
	public static final ComponentType<UUID> MAGIC_MIRROR_ID = create(Uuids.CODEC);
	public static final ComponentType<Boolean> MAGIC_MIRROR_BUNDLED_FLAG = create(Codec.BOOL);
	
	public static final ComponentType<Identifier> RESEARCH_NOTE_PUZZLE_ID = create(Identifier.CODEC);
	public static final ComponentType<NbtCompound> RESEARCH_NOTE_PUZZLE_DATA = create(NbtCompound.CODEC);
	
	public static final ComponentType<WandDataComponent> WAND_DATA = create(WandDataComponent.CODEC);
	
	public static final ComponentType<ConfigureMode> CONFIGURE_FOCUS_MODE = create(CodecUtil.enumCodec(ConfigureMode.values()));
	public static final ComponentType<AttuneState> CONFIGURE_FOCUS_ATTUNE_STATE = create(AttuneState.CODEC);
	
	// research puzzles (stored on notes)
	public static final ComponentType<Chemistry.Progress> CHEMISTRY_PROGRESS = create(Chemistry.Progress.CODEC);
	
	// attachments
	public static final AttachmentType<FollowMeTargetComponent> FOLLOW_ME_TARGET = AttachmentRegistry.create(arcId("follow_me_target"), b -> b
			.persistent(FollowMeTargetComponent.CODEC)
			.syncWith(FollowMeTargetComponent.PACKET_CODEC, AttachmentSyncPredicate.targetOnly()));
	
	public static void setup(){
		register("radius", RADIUS);
		register("node_type", NODE_TYPE);
		register("research_completion", RESEARCH_COMPLETION);
		register("stored_aspects", STORED_ASPECTS);
		register("stored_single_aspect", STORED_SINGLE_ASPECT);
		
		register("subtab", SUBTAB);
		register("fragile", FRAGILE);
		
		register("focus_pouch_inventory", FOCUS_POUCH_INVENTORY);
		register("holding_jug_contents", HOLDING_JUG_CONTENTS);
		register("magic_mirror_tag", MAGIC_MIRROR_TAG);
		register("magic_mirror_id", MAGIC_MIRROR_ID);
		register("magic_mirror_bundled_flag", MAGIC_MIRROR_BUNDLED_FLAG);
		register("research_note_puzzle_id", RESEARCH_NOTE_PUZZLE_ID);
		register("research_note_puzzle_data", RESEARCH_NOTE_PUZZLE_DATA);
		register("wand_data", WAND_DATA);
		
		register("configure_focus/mode", CONFIGURE_FOCUS_MODE);
		register("configure_focus/attune_state", CONFIGURE_FOCUS_ATTUNE_STATE);
		
		register("puzzle/chemistry", CHEMISTRY_PROGRESS);
	}
	
	private static <T> ComponentType<T> create(Codec<T> codec){
		return ComponentType.<T>builder().codec(codec).build();
	}
	
	private static void register(String id, ComponentType<?> type){
		Registry.register(Registries.DATA_COMPONENT_TYPE, arcId(id), type);
	}
}