package arcana.client.entity;

import arcana.entities.wisps.WispLikeEntity;
import arcana.items.GogglesOfRevealingItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.random.Random;
import org.joml.Matrix4f;

import static arcana.Arcana.arcId;

public class WispLikeEntityRenderer<T extends WispLikeEntity> extends EntityRenderer<T>{
	
	private Identifier texture = arcId("textures/entity/wisp.png");
	private final RenderLayer layer;
	private final RenderLayer layerDark;
	
	private final int rings;
	private final float ringTime;
	private final boolean ringDir;
	private final float ringRad;
	
	public WispLikeEntityRenderer(EntityRendererFactory.Context ctx, int rings, float ringTime, boolean ringDir, float ringRad, Identifier texture){
		super(ctx);
		this.rings = rings;
		this.ringTime = ringTime;
		this.ringDir = ringDir;
		this.ringRad = ringRad;
		
		if(texture != null)
			this.texture = texture;
		layer = RenderLayer.getText(this.texture);
		layerDark = RenderLayer.getTextSeeThrough(this.texture);
	}
	
	public Identifier getTexture(WispLikeEntity entity){
		return texture;
	}
	
	public void render(T entity, float yaw, float tickDelta, MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light){
		float entityTime = entity.age + tickDelta;
		boolean hasGoggles = GogglesOfRevealingItem.hasRevealing(MinecraftClient.getInstance().player);
		
		matrices.push();
		matrices.translate(0, 0.75f, 0);
		matrices.scale(0.08f, 0.08f, 0.08f);
		matrices.multiply(dispatcher.getRotation());
		float birthLerp = entityTime > 60 ? 1 : 1 - (float)Math.pow(2, -entityTime / 10);
		float deathLerp = entity.deathTime > 0 ? 1 - (entity.deathTime + tickDelta) / 20f : 1;
		float hurtLerp = entity.hurtTime > 0 ? MathHelper.clamp(entity.hurtTime - tickDelta - 1, 0, 8) / 8f : 0;
		
		if(hasGoggles)
			renderInner(entity, matrices, entityTime, birthLerp, deathLerp, hurtLerp, 0.8f, vertexConsumers.getBuffer(layer));
		renderInner(entity, matrices, entityTime, birthLerp, deathLerp, hurtLerp, 0.2f, vertexConsumers.getBuffer(hasGoggles ? layerDark : layer));
		
		matrices.pop();
		super.render(entity, yaw, tickDelta, matrices, vertexConsumers, light);
	}
	
	private void renderInner(T entity, MatrixStack matrices, float entityTime, float birthLerp, float deathLerp, float hurtLerp, float alphaMul, VertexConsumer vc){
		float finAlpha = birthLerp * deathLerp * alphaMul;
		for(int i = 0; i < rings; i++){
			float localTime = (entityTime + i * (ringTime / rings)) % ringTime;
			if(ringDir)
				localTime = ringTime - localTime;
			float radHere = birthLerp * ((ringRad * localTime / ringTime) + ringRad + 5*(1- deathLerp)),
			      alphaHere = MathHelper.sin(localTime * MathHelper.PI / ringTime) * finAlpha;
			matrices.push();
			matrices.scale(radHere, radHere, radHere);
			if(hurtLerp != 0)
				matrices.multiply(RotationAxis.POSITIVE_Z.rotation(-hurtLerp * MathHelper.HALF_PI / 2));
			int v = entity.angry() ? 32 : 0;
			quad(vc, matrices, -16, -16, 0, v, 32, 32, alphaHere);
			matrices.pop();
		}
		
		matrices.push();
		if(entity.hurtTime > 0){
			Random rng = entity.getWorld().random;
			float scale = Math.min(entity.hurtTime, 10) / 10f;
			matrices.translate(scale * rng.nextBetween(-10, 10) / 10f, scale * rng.nextBetween(-10, 10) / 10f, scale * rng.nextBetween(-10, 10) / 10f);
		}
		
		matrices.push();
		matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((entityTime * 4) % 90));
		matrices.translate(0, 0, -0.001);
		matrices.scale(1.2f, 1.2f, 1);
		quad(vc, matrices, -5, -5, 61, 12, 10, 10, 0.3f * finAlpha);
		matrices.pop();
		
		matrices.push();
		float innerScale = 0.2f * MathHelper.sin(entityTime / 55f) + 0.9f;
		matrices.scale(innerScale, innerScale, 1);
		quad(vc, matrices, -4, -4, 61, 0, 8, 8, 1 * finAlpha);
		matrices.pop();
		
		matrices.pop();
	}
	
	private void quad(VertexConsumer vc,
	                  MatrixStack matrices,
	                  float x,
	                  float y,
	                  int texU,
	                  int texV,
	                  int width,
	                  int height,
	                  float alpha){
		MatrixStack.Entry entry = matrices.peek();
		Matrix4f posMat = entry.getPositionMatrix();
		
		vertex(vc, posMat, x, y, texU / 128f, texV / 128f, alpha);
		vertex(vc, posMat, x + width, y, (texU + width) / 128f, texV / 128f, alpha);
		vertex(vc, posMat, x + width, y + height, (texU + width) / 128f, (texV + height) / 128f, alpha);
		vertex(vc, posMat, x, y + height, texU / 128f, (texV + height) / 128f, alpha);
	}
	
	private void vertex(VertexConsumer vc,
	                    Matrix4f posMat,
	                    float x,
	                    float y,
	                    float texU,
	                    float texV,
	                    float alpha){
		vc.vertex(posMat, x, y, 0)
				.color(1, 1, 1, alpha)
				.texture(texU, texV)
				.light(LightmapTextureManager.MAX_LIGHT_COORDINATE);
	}
}