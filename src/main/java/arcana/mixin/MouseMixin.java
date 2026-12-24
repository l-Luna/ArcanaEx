package arcana.mixin;

import arcana.client.ArcanaInputs;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.Mouse;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Mouse.class)
@Environment(EnvType.CLIENT)
public class MouseMixin{
	
	@Shadow
	@Final
	private MinecraftClient client;
	
	@WrapWithCondition(method = "onMouseScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/PlayerInventory;scrollInHotbar(D)V"))
	boolean onMouseScrolledInGame(PlayerInventory instance, double scrollAmount){
		return !ArcanaInputs.onScroll(client.player, scrollAmount);
	}
}