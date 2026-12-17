package arcana.client.ber;

import arcana.blocks.courier.*;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.BlockEntityRenderer;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class CourierBlockEntityRenderer implements BlockEntityRenderer<CourierBlock.BE>{
	
	public void render(CourierBlock.BE entity,
	                   float tickDelta,
	                   MatrixStack matrices,
	                   VertexConsumerProvider vertexConsumers,
	                   int light,
	                   int overlay){
		World world = entity.getWorld();
		BlockPos pos = entity.getPos();
		Vec3d cPos = pos.toCenterPos();
		matrices.push();
		// get model...
		// get last/next pos...
		// get lerp...
		float stateLerp = Math.clamp((entity.getStateTicks() + tickDelta) / 14f, 0, 1) /*CourierBlock.STATE_TIME*/;
		stateLerp *= stateLerp;
		QueuedTransfer<?> transfer = entity.getCurrentTransfer();
		switch(entity.getState()){
			case SLEEP -> {
			}
			case SPIN_UP -> {
			}
			case MOVE_TO_SOURCE -> {
			}
			case PICKUP -> {
				if(transfer != null && transfer.stack().resource() instanceof ItemVariant iv){
					ItemStack stack = iv.toStack((int)transfer.stack().amount());
					
					Vec3d sourcePos = transfer.source().pos.toCenterPos().subtract(cPos).add(symbolDirection(world, transfer.source()).multiply(0.48f * (1 - stateLerp)));
					matrices.translate(0.5f, 0.5f + stateLerp, 0.5f);
					matrices.translate(sourcePos.x, sourcePos.y, sourcePos.z);
					
					ItemRenderer renderer = MinecraftClient.getInstance().getItemRenderer();
					renderer.renderItem(
							stack,
							ModelTransformationMode.GROUND,
							light,
							overlay,
							matrices,
							vertexConsumers,
							world,
							0
					);
				}
			}
			case MOVE_TO_SINK -> {
				if(transfer != null && transfer.stack().resource() instanceof ItemVariant iv){
					ItemStack stack = iv.toStack((int)transfer.stack().amount());
					
					Vec3d lerpPos = transfer.source().pos.toCenterPos().lerp(transfer.sink().pos.toCenterPos(), stateLerp).subtract(cPos);
					matrices.translate(0.5f, 1.5f, 0.5f);
					matrices.translate(lerpPos.x, lerpPos.y, lerpPos.z);
					
					ItemRenderer renderer = MinecraftClient.getInstance().getItemRenderer();
					renderer.renderItem(
							stack,
							ModelTransformationMode.GROUND,
							light,
							overlay,
							matrices,
							vertexConsumers,
							world,
							0
					);
				}
			}
			case DROP -> {
				if(transfer != null && transfer.stack().resource() instanceof ItemVariant iv){
					ItemStack stack = iv.toStack((int)transfer.stack().amount());
					
					Vec3d sinkPos = transfer.sink().pos.toCenterPos().subtract(cPos).add(symbolDirection(world, transfer.sink()).multiply(0.48f * stateLerp));
					matrices.translate(0.5f, 1.5f - stateLerp, 0.5f);
					matrices.translate(sinkPos.x, sinkPos.y, sinkPos.z);
					
					ItemRenderer renderer = MinecraftClient.getInstance().getItemRenderer();
					renderer.renderItem(
							stack,
							ModelTransformationMode.GROUND,
							light,
							overlay,
							matrices,
							vertexConsumers,
							world,
							0
					);
					
				}
			}
		}
		matrices.pop();
		
		// draw connections to symbols
		matrices.push();
		matrices.translate(0.5f, 0.5f, 0.5f);
		MatrixStack.Entry entry = matrices.peek();
		VertexConsumer buffer = vertexConsumers.getBuffer(RenderLayer.getLines());
		for(SymbolInstance symbol : entity.getSymbols()){
			BlockPos symPos = symbol.pos;
			boolean source = symbol.config.direction == SymbolConfig.SymbolDirection.SOURCE;
			float osc = (Util.getMeasuringTimeMs() / 500f) * (source ? 1 : -1);
			Vec3d from = symPos.toCenterPos().add(symbolDirection(world, symbol).multiply(0.48f)), to = pos.toCenterPos();
			Vec3d diff = from.subtract(to);
			long segments = Math.max(1, Math.round(diff.length()) * 20);
			for(int i = 0; i < segments; i++){
				float d1 = (float)i / segments, d2 = (float)(i + 1) / segments;
				Vec3d segStart = diff.multiply(d1).add(0, 2 * d1 * (1 - d1) * Math.sin(8 * d1 + osc), 0), segEnd = diff.multiply(d2).add(0, 2 * d2 * (1 - d2) * Math.sin(8 * d2 + osc), 0);
				Vec3d normal = diff.normalize();
				buffer.vertex(entry, segStart.toVector3f())
						.color(source ? 1f : 0.1f, 1f, source ? 0.1f : 1f, 1f)
						.normal(entry, (float)normal.x, (float)normal.y, (float)normal.z);
				buffer.vertex(entry, segEnd.toVector3f())
						.color(1f, 1f, 1f, 1f)
						.normal(entry, (float)normal.x, (float)normal.y, (float)normal.z);
			}
		}
		matrices.pop();
	}
	
	private Vec3d symbolDirection(World world, SymbolInstance symbol){
		BlockState symState = world.getBlockState(symbol.pos);
		Direction symDir = symState.getProperties().contains(ControlSymbolBlock.FACING) ? symState.get(ControlSymbolBlock.FACING) : Direction.DOWN;
		return new Vec3d(symDir.getUnitVector());
	}
}