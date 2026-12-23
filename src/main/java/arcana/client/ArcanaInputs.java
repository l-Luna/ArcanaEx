package arcana.client;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class ArcanaInputs{
	
	private static final String CAT = "key.category.arcana";
	
	public static final KeyBinding FINE_TUNE = KeyBindingHelper.registerKeyBinding(new KeyBinding(arcBind("fine_tune"), InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, CAT));
	
	public static void setup(){
		// it's just static init
	}
	
	private static String arcBind(String s){
		return "key.arcana." + s;
	}
}