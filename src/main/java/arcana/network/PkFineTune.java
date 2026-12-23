package arcana.network;

import arcana.ReflectivelyUtilized;
import arcana.api.FineTunableItem;
import com.unascribed.lib39.tunnel.api.C2SMessage;
import com.unascribed.lib39.tunnel.api.NetworkContext;
import com.unascribed.lib39.tunnel.api.annotation.field.MarshalledAs;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;

public class PkFineTune extends C2SMessage{
	
	@MarshalledAs("varint")
	int optionIdx, choiceIdx;
	
	public PkFineTune(int optionIdx, int choiceIdx){
		super(Networking.context);
		this.optionIdx = optionIdx;
		this.choiceIdx = choiceIdx;
	}
	
	@ReflectivelyUtilized
	public PkFineTune(NetworkContext ctx){
		super(ctx);
	}
	
	protected void handle(ServerPlayerEntity player){
		if(optionIdx < 0 || choiceIdx < 0)
			return;
		
		FineTunableItem.chooseItem(player).ifPresent(stack -> {
			if(stack.getItem() instanceof FineTunableItem fii){
				List<FineTunableItem.Option> options = fii.getOptions(stack);
				if(options.size() > optionIdx && options.get(optionIdx).choices().size() > choiceIdx)
					options.get(optionIdx).choices().get(choiceIdx).apply().accept(stack);
			}
		});
	}
}