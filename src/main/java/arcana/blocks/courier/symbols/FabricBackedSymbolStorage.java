package arcana.blocks.courier.symbols;

import arcana.blocks.courier.SymbolContext;
import arcana.blocks.courier.SymbolStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.TransferVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.ResourceAmount;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// general fallback for anything fabric-transfer based
// since fabric storages can't generically be cached, this skips the courier's invalidation system
public class FabricBackedSymbolStorage implements SymbolStorage{
	
	private final StorageProvider provider;
	private final SymbolContext ctx;
	
	public FabricBackedSymbolStorage(StorageProvider provider, SymbolContext ctx){
		this.provider = provider;
		this.ctx = ctx;
	}
	
	public boolean valid(SymbolContext ctx){
		return ctx.equals(this.ctx);
	}
	
	public long version(){
		return provider.getItemStorage(ctx).map(Storage::getVersion).orElse(0L) + provider.getFluidStorage(ctx).map(Storage::getVersion).orElse(0L);
	}
	
	public List<ResourceHandle<ItemVariant>> getItems(){
		Storage<ItemVariant> itemStorage = provider.getItemStorage(ctx).orElse(null);
		if(itemStorage == null)
			return List.of();
		// doesn't return a stream oddly
		List<ResourceHandle<ItemVariant>> items = new ArrayList<>();
		for(StorageView<ItemVariant> view : itemStorage.nonEmptyViews())
			items.add(new FabricBackedResourceHandle<>(view));
		return items;
	}
	
	public List<ResourceHandle<FluidVariant>> getFluids(){
		Storage<FluidVariant> fluidStorage = provider.getFluidStorage(ctx).orElse(null);
		if(fluidStorage == null)
			return List.of();
		List<ResourceHandle<FluidVariant>> items = new ArrayList<>();
		for(StorageView<FluidVariant> view : fluidStorage.nonEmptyViews())
			items.add(new FabricBackedResourceHandle<>(view));
		return items;
	}
	
	public long insertItem(ResourceAmount<ItemVariant> stack, boolean simulate){
		Storage<ItemVariant> itemStorage = provider.getItemStorage(ctx).orElse(null);
		if(itemStorage == null)
			return 0;
		long amountInserted;
		try(Transaction transaction = Transaction.openOuter()){
			amountInserted = itemStorage.insert(stack.resource(), stack.amount(), transaction);
			if(!simulate)
				transaction.commit();
		}
		return amountInserted;
	}
	
	public long insertFluid(ResourceAmount<FluidVariant> stack, boolean simulate){
		Storage<FluidVariant> fluidStorage = provider.getFluidStorage(ctx).orElse(null);
		if(fluidStorage == null)
			return 0;
		long amountInserted;
		try(Transaction transaction = Transaction.openOuter()){
			amountInserted = fluidStorage.insert(stack.resource(), stack.amount(), transaction);
			if(!simulate)
				transaction.commit();
		}
		return amountInserted;
	}
	
	public interface StorageProvider{
		
		default Optional<Storage<ItemVariant>> getItemStorage(SymbolContext ctx){
			return Optional.empty();
		}
		
		default Optional<Storage<FluidVariant>> getFluidStorage(SymbolContext ctx){
			return Optional.empty();
		}
	}
	
	private record FabricBackedResourceHandle<T extends TransferVariant<?>>(StorageView<T> backing) implements ResourceHandle<T>{
		
		public ResourceAmount<T> getStack(){
			return new ResourceAmount<>(backing.getResource(), backing.getAmount());
		}
		
		public long take(long amount, boolean simulate){
			long amountExtracted;
			try(Transaction transaction = Transaction.openOuter()){
				amountExtracted = backing.extract(backing.getResource(), amount, transaction);
				if(!simulate)
					transaction.commit();
			}
			return amountExtracted;
		}
		
		public boolean valid(){
			// assume it won't stop existing
			return true;
		}
	}
}