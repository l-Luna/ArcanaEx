package arcana.items.foci.attune_detune;

import arcana.ArcanaRegistry;
import arcana.api.AttunableBlock;
import arcana.api.FineTunableItem;
import arcana.aspects.AspectMap;
import arcana.client.ArcanaClient;
import arcana.client.particles.CubeParticleEffect;
import arcana.client.particles.CubeParticleStyle;
import arcana.items.FocusItem;
import arcana.items.components.ArcanaDataComponents;
import arcana.research.Icon;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Formatting;
import net.minecraft.util.Util;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

public class ConfigureFocusItem extends FocusItem implements FineTunableItem{
	
	private final List<Choice> MODE_CHOICES = Arrays.stream(ConfigureMode.values()).map(mode -> new Choice(
			new Icon(Util.make(getDefaultStack(), stack -> stack.set(ArcanaDataComponents.CONFIGURE_FOCUS_MODE, mode))),
			mode.locName(),
			stack -> stack.set(ArcanaDataComponents.CONFIGURE_FOCUS_MODE, mode))).toList();
	
	public ConfigureFocusItem(Settings settings){
		super(settings);
	}
	
	public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> tooltip, TooltipType type){
		tooltip.add(Text.translatable("tooltip.arcana.mode", modeFrom(stack).locName().formatted(Formatting.AQUA)).formatted(Formatting.GRAY));
		super.appendTooltip(stack, ctx, tooltip, type);
	}
	
	public void appendWandTooltip(ItemStack stack, List<Text> tooltip){
		tooltip.add(Text.translatable("tooltip.arcana.mode", modeFrom(stack).locName().formatted(Formatting.AQUA)).formatted(Formatting.GRAY));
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
		ConfigureMode mode = modeFrom(focus);
		
		boolean success = false;
		Text notifyText = null;
		MutableText blockName = Text.translatable(blockState.getBlock().getTranslationKey()).formatted(Formatting.WHITE);
		
		switch(mode){
			case ATTUNE -> {
				AttuneState attState = focus.get(ArcanaDataComponents.CONFIGURE_FOCUS_ATTUNE_STATE);
				if(attState == null || !attState.validIn(world)){
					if(blockState.getBlock() instanceof AttunableBlock attunable && attunable.supportsAttunement(world, pos)){
						focus.set(ArcanaDataComponents.CONFIGURE_FOCUS_ATTUNE_STATE, new AttuneState(GlobalPos.create(world.getRegistryKey(), pos), blockState));
						success = true;
					}
					notifyText = Text.translatable("message.arcana.configure_focus.attune." + (success ? "start" : "start_fail"), blockName);
				}else if(attState.validIn(world) && attState.rememberedState().getBlock() instanceof AttunableBlock attunable){
					BlockPos sourcePos = attState.selectedPos().pos();
					boolean disconnect = attunable.getTargets(world, sourcePos).contains(pos);
					success = attunable.attuneTo(world, sourcePos, pos, player, disconnect);
					focus.remove(ArcanaDataComponents.CONFIGURE_FOCUS_ATTUNE_STATE);
					notifyText = Text.translatable(
							"message.arcana.configure_focus.attune." + (success ? (disconnect ? "disconnect" : "connect") : "fail"),
							Text.translatable(attState.rememberedState().getBlock().getTranslationKey()).formatted(Formatting.AQUA),
							blockName
					);
				}
			}
			case DETUNE -> {
				if(blockState.getBlock() instanceof AttunableBlock attunable){
					List<BlockPos> connected = attunable.getTargets(world, pos),
							suggestions = attunable.suggestTargets(world, pos);
					boolean empty = connected.isEmpty();
					if(attunable.hasMultiTarget(world, pos)){
						// connect/disconnect from all
						for(BlockPos suggestion : empty ? suggestions : connected)
							success |= attunable.attuneTo(world, pos, suggestion, player, !empty);
						
						notifyText = Text.translatable("message.arcana.configure_focus.detune." + (success ? (empty ? "connect" : "disconnect") : "fail"), blockName);
					}else if(!suggestions.isEmpty()){
						// cycle through suggested connections
						if(empty)
							success = attunable.attuneTo(world, pos, suggestions.getFirst(), player, false);
						else{
							BlockPos current = connected.getFirst();
							int idx = suggestions.indexOf(current);
							BlockPos next = idx != -1 ? suggestions.get((idx + 1) % suggestions.size()) : suggestions.getFirst();
							if(!current.equals(next))
								success = attunable.attuneTo(world, pos, next, player, false);
						}
						notifyText = Text.translatable("message.arcana.configure_focus.detune." + (success ? "cycle" : "fail"), blockName);
					}
				}
			}
			case DIFFUSE -> {
				notifyText = Text.translatable("message.arcana.configure_focus.diffuse.fail", blockName);
			}
			case CONFUSE -> {
				success = tryRotate(ctx);
				notifyText = Text.translatable("message.arcana.configure_focus.confuse." + (success ? "rotate" : "fail"), blockName);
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
	
	private boolean tryRotate(ItemUsageContext ctx){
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
	
	public List<Option> getOptions(ItemStack stack){
		return List.of(new Option("tooltip.arcana.mode", MODE_CHOICES, modeFrom(stack).ordinal()));
	}
	
	private static ConfigureMode modeFrom(ItemStack stack){
		return stack.getOrDefault(ArcanaDataComponents.CONFIGURE_FOCUS_MODE, ConfigureMode.ATTUNE);
	}
}