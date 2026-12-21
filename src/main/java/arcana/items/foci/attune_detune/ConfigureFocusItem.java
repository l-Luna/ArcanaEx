package arcana.items.foci.attune_detune;

import arcana.ArcanaRegistry;
import arcana.api.Attunable;
import arcana.aspects.AspectMap;
import arcana.client.ArcanaClient;
import arcana.client.particles.CubeParticleEffect;
import arcana.client.particles.CubeParticleStyle;
import arcana.items.FocusItem;
import arcana.items.components.ArcanaDataComponents;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

public class ConfigureFocusItem extends FocusItem{
	
	public ConfigureFocusItem(Settings settings){
		super(settings);
	}
	
	public AspectMap deciCastCost(@Nullable ItemStack wand, ItemStack focus, PlayerEntity user){
		return new AspectMap();
	}
	
	public ActionResult castOnBlock(ItemStack wand, ItemStack focus, ItemUsageContext ctx){
		BlockPos pos = ctx.getBlockPos();
		World world = ctx.getWorld();
		PlayerEntity player = ctx.getPlayer();
		if(player == null)
			return ActionResult.PASS;
		BlockState blockState = world.getBlockState(pos);
		ConfigureMode mode = focus.getOrDefault(ArcanaDataComponents.CONFIGURE_FOCUS_MODE, ConfigureMode.ATTUNE);
		
		boolean success = false;
		Text notifyText = null;
		
		switch(mode){
			case ATTUNE -> {
				AttuneState attState = focus.get(ArcanaDataComponents.CONFIGURE_FOCUS_ATTUNE_STATE);
				if(attState == null){
					if(blockState.getBlock() instanceof Attunable attunable && attunable.canAttune(world, pos)){
						focus.set(ArcanaDataComponents.CONFIGURE_FOCUS_ATTUNE_STATE, new AttuneState(GlobalPos.create(world.getRegistryKey(), pos), blockState));
						success = true;
					}
					notifyText = Text.translatable(
							"message.arcana.configure_focus.attune." + (success ? "start" : "start_fail"),
							Text.translatable(blockState.getBlock().getTranslationKey()).formatted(Formatting.AQUA)
					);
				}else if(attState.validIn(world) && attState.rememberedState().getBlock() instanceof Attunable attunable){
					BlockPos sourcePos = attState.selectedPos().pos();
					boolean disconnect = attunable.getTargets(world, sourcePos).contains(pos);
					success = attunable.attuneTo(world, sourcePos, pos, player, disconnect);
					focus.remove(ArcanaDataComponents.CONFIGURE_FOCUS_ATTUNE_STATE);
					notifyText = Text.translatable(
							"message.arcana.configure_focus.attune." + (success ? (disconnect ? "disconnect" : "connect") : "fail"),
							Text.translatable(attState.rememberedState().getBlock().getTranslationKey()).formatted(Formatting.AQUA),
							Text.translatable(blockState.getBlock().getTranslationKey()).formatted(Formatting.AQUA)
					);
				}
			}
			case DETUNE -> {
				success = detuneRotate(ctx);
			}
			case DIFFUSE -> {
			
			}
			case CONFUSE -> {
			
			}
			default -> {
				// space intentionally left empty
			}
		}
		
		if(notifyText != null && world.isClient)
			player.sendMessage(notifyText, true);
		if(success){
			world.addParticle(new CubeParticleEffect(ArcanaRegistry.DETUNE_EFFECT, CubeParticleStyle.APPEAR_FAST), pos.getX(), pos.getY(), pos.getZ(), 0, 0, 0);
			return ActionResult.SUCCESS;
		}
		return ActionResult.PASS;
	}
	
	private boolean detuneRotate(ItemUsageContext ctx){
		BlockPos pos = ctx.getBlockPos();
		World world = ctx.getWorld();
		BlockState state = world.getBlockState(pos);
		
		BlockState rotate = state.rotate(BlockRotation.CLOCKWISE_90);
		for(Direction value : Direction.values()){
			BlockPos neighbor = pos.offset(value);
			rotate = rotate.getStateForNeighborUpdate(value, world.getBlockState(neighbor), world, pos, neighbor);
		}
		if(rotate != state && rotate.canPlaceAt(world, pos)){
			world.setBlockState(pos, rotate);
			world.updateNeighbors(pos, rotate.getBlock());
			return true;
		}
		
		return false;
	}
	
	@Environment(EnvType.CLIENT)
	public void heldRender(ItemStack wandStack, ItemStack focusStack, WorldRenderContext ctx){
		AttuneState state = focusStack.get(ArcanaDataComponents.CONFIGURE_FOCUS_ATTUNE_STATE);
		if(state != null && state.validIn(ctx.world())){
			BlockPos pos = state.selectedPos().pos();
			if(pos.toCenterPos().squaredDistanceTo(ctx.camera().getPos()) < 1_000_000){
				float osc = 1 - Math.abs(ArcanaClient.osc2(1, 0));
				Box box = Box.enclosing(pos, pos).offset(ctx.camera().getPos().negate());
				// Box box2 = state.rememberedState().getOutlineShape(ctx.world(), pos).getBoundingBox().offset(Vec3d.of(pos).subtract(ctx.camera().getPos()));
				Vec3d color = new Vec3d(116/255f, 250/255f, 184/255f).lerp(new Vec3d(1, 1, 1), osc);
				WorldRenderer.drawBox(ctx.matrixStack(), ctx.consumers().getBuffer(RenderLayer.LINES), box, (float)color.x, (float)color.y, (float)color.z, 0.5f * (1 - osc) + 0.5f);
			}
		}
	}
}