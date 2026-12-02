package arcana.blocks.be;

import arcana.ArcanaRegistry;
import arcana.aspects.Aspect;
import arcana.aspects.AspectMap;
import arcana.aspects.Aspects;
import arcana.aspects.ItemAspectRegistry;
import arcana.cca_components.Researcher;
import arcana.research.BuiltinResearch;
import arcana.research.Research;
import arcana.screens.DistilleryPathfinderScreen;
import arcana.util.ArrayInventory;
import arcana.world.AuraWorld;
import arcana.world.FluxOrigin;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.joml.Vector3f;

import java.util.Optional;
import java.util.UUID;

public class DistilleryPathfinderBlockEntity extends BlockEntity implements NamedScreenHandlerFactory{
	
	private static final Text title = Text.translatable("block.arcana.distillery_pathfinder");
	
	public ArrayInventory inventory = new ArrayInventory(2);
	public int burnTime, maxBurnTime, progress;
	public Optional<UUID> ownerUuid = Optional.empty();
	
	public final PropertyDelegate propertyDelegate = new PropertyDelegate(){
		// [burn time, max burn time, progress]
		public int get(int index){
			return switch(index){
				case 0 -> burnTime;
				case 1 -> maxBurnTime;
				case 2 -> progress;
				default -> -1;
			};
		}
		
		public void set(int index, int value){
			switch(index){
				case 0 -> burnTime = index;
				case 1 -> maxBurnTime = value;
				case 2 -> progress = value;
			}
		}
		
		public int size(){
			return 3;
		}
	};
	
	public DistilleryPathfinderBlockEntity(BlockPos pos, BlockState state){
		super(ArcanaRegistry.DISTILLERY_PATHFINDER_BE, pos, state);
		inventory.addListener(__ -> markDirty());
	}
	
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup){
		super.writeNbt(nbt, registryLookup);
		nbt.put("inventory", inventory.toNbtList(registryLookup));
		
		nbt.putInt("burnTime", burnTime);
		nbt.putInt("maxBurnTime", maxBurnTime);
		nbt.putInt("progress", progress);
		
		ownerUuid.ifPresent(uuid -> nbt.putUuid("owner", uuid));
	}
	
	public void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup){
		super.readNbt(nbt, lookup);
		inventory.readNbtList(nbt.getList("inventory", NbtElement.COMPOUND_TYPE), lookup);
		
		burnTime = nbt.getInt("burnTime");
		maxBurnTime = nbt.getInt("maxBurnTime");
		progress = nbt.getInt("progress");
		
		if(nbt.containsUuid("owner"))
			ownerUuid = Optional.of(nbt.getUuid("owner"));
	}
	
	public void tick(World world, BlockPos pos){
		// no material? no problem
		ItemStack material = inventory.getStack(0), fuel = inventory.getStack(1);
		boolean canActivate = !material.isEmpty()
				&& (burnTime > 0 || (!fuel.isEmpty() && FuelRegistry.INSTANCE.get(fuel.getItem()) > 0))
				&& !ItemAspectRegistry.get(material).isEmpty();
		
		if(canActivate){
			progress++;
			if(burnTime == 0){
				maxBurnTime = burnTime = FuelRegistry.INSTANCE.get(fuel.getItem());
				fuel.decrement(1);
			}
			markDirty();
		}else if(progress > 0){
			progress--;
			markDirty();
		}
		if(burnTime > 0){
			burnTime--;
			markDirty();
		}
		
		// now explode!
		if(progress > 13 * 20){
			AspectMap materialAspects = ItemAspectRegistry.get(material);
			// pick 3 random aspects the item has to generate crystals for
			Vector3f center = getPos().toCenterPos().toVector3f();
			Random rng = world.random;
			for(int i = 0; i < 3; i++){
				Aspect a = materialAspects.aspectByIndex(rng.nextInt(materialAspects.size()));
				ItemStack crystalStack = new ItemStack(Aspects.crystals.get(a));
				ItemEntity crystalEntity = new ItemEntity(world, center.x, center.y, center.z, crystalStack);
				crystalEntity.addVelocity((rng.nextFloat() - 0.5f) / 4f, 0.3f + rng.nextFloat() / 3f, (rng.nextFloat() - 0.5f) / 4f);
				world.spawnEntity(crystalEntity);
			}
			
			material.decrement(1);
			markDirty(); // lol
			world.setBlockState(pos, ArcanaRegistry.TAINT_GOO.getDefaultState());
			AuraWorld.from(world).incrementFlux(12, FluxOrigin.DISTILLERY_FAILURE, pos);
			
			world.playSound(center.x, center.y, center.z, SoundEvents.ENTITY_GENERIC_EXPLODE.value(), SoundCategory.BLOCKS, 1.4f, 1.1f, true);
			world.addParticle(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0);
			for(int i = 0; i < 5; i++)
				world.addParticle(ArcanaRegistry.FLUX_BUBBLE, center.x + rng.nextFloat(), center.y + rng.nextFloat(), center.z + rng.nextFloat(), 0, 0.02, 0);
			
			// TODO: close any screens of this block
			
			if(ownerUuid.isPresent() && world instanceof ServerWorld sw && sw.getEntity(ownerUuid.get()) instanceof PlayerEntity pe){
				Researcher researcher = Researcher.from(pe);
				researcher.completePuzzle(Research.getPuzzle(BuiltinResearch.distilleryPathfinderPuzzle));
				researcher.doSync();
			}
		}
	}
	
	public Text getDisplayName(){
		return title;
	}
	
	public ScreenHandler createMenu(int syncId, PlayerInventory inv, PlayerEntity player){
		return new DistilleryPathfinderScreen.Handler(syncId, inv, inventory, propertyDelegate);
	}
	
	public void markDirty(){
		super.markDirty();
		if(world instanceof ServerWorld sw)
			sw.getChunkManager().markForUpdate(pos);
	}
	
	public Packet<ClientPlayPacketListener> toUpdatePacket(){
		return BlockEntityUpdateS2CPacket.create(this);
	}
	
	public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registryLookup){
		return createNbt(registryLookup);
	}
}