package arcana.blocks.be;

import arcana.ArcanaRegistry;
import arcana.blocks.ResearchTableBlock;
import arcana.util.ArrayInventory;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ResearchTableBlockEntity extends BlockEntity{
	
	// [scribing tools, notes]
	public ArrayInventory inventory = new ArrayInventory(2);
	
	public ResearchTableBlockEntity(BlockPos pos, BlockState state){
		super(ArcanaRegistry.RESEARCH_TABLE_BE, pos, state);
		inventory.addListener(inv -> {
			World w = getWorld();
			if(w != null && w.getBlockState(getPos()).isOf(ArcanaRegistry.RESEARCH_TABLE))
				w.setBlockState(getPos(), w.getBlockState(getPos()).with(ResearchTableBlock.HAS_INK, !inv.getStack(0).isEmpty()));
			markDirty();
		});
	}
	
	protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup){
		super.writeNbt(nbt, lookup);
		nbt.put("inventory", inventory.toNbtList(lookup));
	}
	
	public void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup){
		super.readNbt(nbt, lookup);
		inventory.readNbtList(nbt.getList("inventory", NbtElement.COMPOUND_TYPE), lookup);
	}
}