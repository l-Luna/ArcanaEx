package arcana.blocks.courier;

import arcana.ArcanaRegistry;
import arcana.api.Attunable;
import arcana.blocks.courier.SymbolConfig.SymbolDirection;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.poi.PointOfInterest;
import net.minecraft.world.poi.PointOfInterestStorage;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static arcana.Arcana.arcId;

public class ControlSymbolBlock extends BlockWithEntity implements Attunable{
	
	private static final MapCodec<ControlSymbolBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			createSettingsCodec(),
			SymbolType.CODEC.fieldOf("symbol_type").forGetter(x -> x.symbolType)
	).apply(i, ControlSymbolBlock::new));
	
	public static final DirectionProperty FACING = Properties.FACING;
	protected static final Map<Direction, VoxelShape> SHAPES = Map.of(
			Direction.UP, Block.createCuboidShape(1, 0, 1, 15, 2, 15),
			Direction.DOWN, Block.createCuboidShape(1, 15, 1, 15, 16, 15),
			Direction.NORTH, Block.createCuboidShape(1, 1, 15, 15, 15, 16),
			Direction.SOUTH, Block.createCuboidShape(1, 1, 0, 15, 15, 1),
			Direction.EAST, Block.createCuboidShape(0, 1, 1, 1, 15, 15),
			Direction.WEST, Block.createCuboidShape(15, 1, 1, 16, 15, 15)
	);
	
	public final SymbolType symbolType;
	
	public ControlSymbolBlock(Settings settings, SymbolType symbolType){
		super(settings);
		this.symbolType = symbolType;
		setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.UP));
	}
	
	protected MapCodec<? extends BlockWithEntity> getCodec(){
		return CODEC;
	}
	
	protected void appendProperties(StateManager.Builder<Block, BlockState> builder){
		builder.add(FACING);
	}
	
	public BlockState getPlacementState(ItemPlacementContext ctx){
		return super.getPlacementState(ctx).with(FACING, ctx.getSide().getOpposite());
	}
	
	protected BlockRenderType getRenderType(BlockState state){
		return BlockRenderType.MODEL;
	}
	
	protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context){
		return SHAPES.get(state.get(FACING).getOpposite());
	}
	
	public BlockEntity createBlockEntity(BlockPos pos, BlockState state){
		BE be = new BE(pos, state);
		be.symbolType = symbolType;
		return be;
	}
	
	protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit){
		if(world.getBlockEntity(pos) instanceof BE be){
			if(player.isSneaking()){
				// temp flip direction
				be.config.direction = be.config.direction == SymbolDirection.SOURCE ? SymbolDirection.SINK : SymbolDirection.SOURCE;
				if(be.linkedCourierPos != null && world.getBlockEntity(be.linkedCourierPos) instanceof CourierBlock.BE courierBe){
					// TODO: keep these in sync better
					be.instance.config.direction = be.config.direction;
					courierBe.updateSymbol(be.instance);
				}
				be.markDirtyAndSync();
			}else if(world instanceof ServerWorld sw){
				// temp link to courier
				getNearestCourier(pos, sw).ifPresent(courierBe -> {
					if(be.linkedCourierPos != null){
						if(be.linkedCourierPos.equals(courierBe.getPos()))
							return;
						else if(world.getBlockEntity(be.linkedCourierPos) instanceof CourierBlock.BE oldCourierBe)
							oldCourierBe.removeSymbol(be.instance);
					}
					
					be.instance = courierBe.addSymbolFromBlock(be, state);
					be.linkedCourierPos = courierBe.getPos();
					be.markDirty();
				});
			}
			return ActionResult.SUCCESS;
		}
		return super.onUse(state, world, pos, player, hit);
	}
	
	protected void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved){
		if(!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof BE be)
			be.onRemoved();
		super.onStateReplaced(state, world, pos, newState, moved);
	}
	
	private static @NotNull Optional<CourierBlock.BE> getNearestCourier(BlockPos pos, ServerWorld sw){
		return sw.getPointOfInterestStorage().getInCircle(
						poiTy -> poiTy.matchesId(arcId("courier")),
						pos,
						24,
						PointOfInterestStorage.OccupationStatus.ANY
				)
				.min(Comparator.comparing(it -> it.getPos().getSquaredDistance(pos)))
				.map(PointOfInterest::getPos)
				.flatMap(p -> Optional.ofNullable(sw.getBlockEntity(p)))
				.flatMap(be -> be instanceof CourierBlock.BE c ? Optional.of(c) : Optional.empty());
	}
	
	public Set<BlockPos> getTargets(World world, BlockPos pos){
		return world.getBlockEntity(pos) instanceof BE be && be.linkedCourierPos != null ? Set.of(be.linkedCourierPos) : Set.of();
	}
	
	public Set<BlockPos> suggestTargets(World world, BlockPos pos){
		// how to suggest these on client? or do we just send it
		return Set.of();
	}
	
	public boolean hasMultiTarget(World world, BlockPos pos){
		return false;
	}
	
	public boolean attuneTo(World world, BlockPos pos, BlockPos targetPos, PlayerEntity player, boolean disconnect){
		// old connect logic goes here
		if(!(world.getBlockEntity(pos) instanceof BE be) || !(world.getBlockEntity(targetPos) instanceof CourierBlock.BE courierBe))
			return false;
		
		if(disconnect){
			if(!Objects.equals(be.linkedCourierPos, targetPos))
				return false;
			// courierBe here is the old courier
			courierBe.removeSymbol(be.instance);
			be.instance = null;
			be.linkedCourierPos = null;
		}else{
			// agonising suffering
			// disconnect from the old...
		}
		return true;
	}
	
	public static class BE extends BlockEntity{
		
		// saved data
		SymbolType symbolType;
		SymbolConfig config = new SymbolConfig();
		BlockBox relativeVolume = new BlockBox(0, 0, 0, 1, 1, 1);
		
		// supplied by courier BE on linkage
		@Nullable
		BlockPos linkedCourierPos;
		@Nullable
		SymbolInstance instance;
		
		public BE(BlockPos pos, BlockState state){
			super(ArcanaRegistry.CONTROL_SYMBOL_BE, pos, state);
			config.forceful = true;
		}
		
		public void onRemoved(){
			if(linkedCourierPos != null && world.getBlockEntity(linkedCourierPos) instanceof CourierBlock.BE courierBe)
				courierBe.removeSymbol(instance);
		}
		
		protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup){
			super.writeNbt(nbt, registryLookup);
			nbt.putString("symbol_type", symbolType.id().toString());
			SymbolConfig.CODEC.encodeStart(NbtOps.INSTANCE, config).ifSuccess(it -> nbt.put("config", it));
			BlockBox.CODEC.encodeStart(NbtOps.INSTANCE, relativeVolume).ifSuccess(it -> nbt.put("relative_volume", it));
		}
		
		protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup){
			super.readNbt(nbt, registryLookup);
			symbolType = SymbolType.TYPES.get(Identifier.of(nbt.getString("symbol_type")));
			if(nbt.contains("config", NbtElement.COMPOUND_TYPE))
				config = SymbolConfig.CODEC.decode(NbtOps.INSTANCE, nbt.getCompound("config")).getOrThrow().getFirst();
			if(nbt.contains("relative_volume", NbtElement.COMPOUND_TYPE))
				relativeVolume = BlockBox.CODEC.decode(NbtOps.INSTANCE, nbt.getCompound("relative_volume")).getOrThrow().getFirst();
		}
		
		public Packet<ClientPlayPacketListener> toUpdatePacket(){
			return BlockEntityUpdateS2CPacket.create(this);
		}
		
		public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registryLookup){
			return createNbt(registryLookup);
		}
		
		private void markDirtyAndSync(){
			markDirty();
			if(world instanceof ServerWorld sw)
				sw.getChunkManager().markForUpdate(pos);
		}
	}
}