package arcana.integration.connector;

import arcana.api.CustomCreativePresentationItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;

import static arcana.Arcana.arcId;

public final class SubGroupProxy{
	
	// fractal uses different names on fabric and neoforge, causing incompatibility with neoforge mods that also use fractal
	// ...unless we also conditionally use those names
	
	// (ItemGroup, Identifier, Text, EntryCollector) -> ItemGroup
	private static final MethodHandle CONFIGURE_HANDLE;
	static{
		String baseName = "de.dafuqs.fractal.api." + (Connector.isInstalled() ? "CreativeSubTab" : "ItemSubGroup");
		
		MethodHandles.Lookup lookup = MethodHandles.lookup();
		try{
			Class<?> groupClass = lookup.findClass(baseName), builderClass = lookup.findClass(baseName + "$Builder");
			MethodHandle ctorH = lookup.findConstructor(builderClass, MethodType.methodType(void.class, ItemGroup.class, Identifier.class, Text.class));
			MethodHandle entriesH = lookup.findVirtual(builderClass, "entries", MethodType.methodType(builderClass, ItemGroup.EntryCollector.class));
			MethodHandle buildH = lookup.findVirtual(builderClass, "build", MethodType.methodType(groupClass));
			CONFIGURE_HANDLE = MethodHandles.collectArguments(MethodHandles.collectArguments(buildH, 0, entriesH), 0, ctorH);
		}catch(Exception e){
			throw new RuntimeException("Could not find expected Fractal class/method", e);
		}
	}
	
	public static void createSubGroup(ItemGroup owner, List<Item> items, String name){
		try{
			CONFIGURE_HANDLE.invoke(owner, arcId(name), Text.translatable("item_group.arcana." + name), new SubTabEntryCollector(items));
		}catch(Throwable e){
			throw new RuntimeException("Could not construct Fractal sub-tab", e);
		}
	}
	
	public static List<? extends ItemGroup> getSubGroups(ItemGroup owner){
		// doesn't need modifying due to erasure, but still good to group with other code
		return owner.fractal$getChildren();
	}
	
	private record SubTabEntryCollector(List<Item> items) implements ItemGroup.EntryCollector{
		public void accept(ItemGroup.DisplayContext ctx, ItemGroup.Entries entries){
			for(Item item : items)
				if(item instanceof CustomCreativePresentationItem presentation)
					presentation.addToTab(entries);
				else
					entries.add(item.getDefaultStack());
		}
	}
}