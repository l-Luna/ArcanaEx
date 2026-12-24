package arcana.items.foci.attune_detune;

import net.minecraft.text.MutableText;
import net.minecraft.text.Text;

import java.util.Locale;

public enum ConfigureMode{
	ATTUNE,
	DETUNE,
	DIFFUSE,
	CONFUSE;
	
	public MutableText locName(){
		return Text.translatable("message.arcana.configure_focus." + name().toLowerCase(Locale.ROOT));
	}
}