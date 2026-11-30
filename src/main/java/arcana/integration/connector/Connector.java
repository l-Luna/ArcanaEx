package arcana.integration.connector;

import net.fabricmc.loader.api.FabricLoader;

public final class Connector{
	
	public static final String MODID = "connector";
	
	public static boolean isInstalled(){
		return FabricLoader.getInstance().isModLoaded(MODID);
	}
}