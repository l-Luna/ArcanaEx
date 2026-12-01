package arcana.mixin.fluids;

import arcana.ArcanaRegistry;
import arcana.duck.ArcanaFluidEntity;
import arcana.fluids.ArcanaFluid;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.unimi.dsi.fastutil.objects.Object2DoubleMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
public abstract class EntityMixin implements ArcanaFluidEntity{
	
	@Shadow
	protected Object2DoubleMap<TagKey<Fluid>> fluidHeight;
	
	@Shadow
	public abstract boolean isRegionUnloaded();
	
	@Shadow
	public abstract Box getBoundingBox();
	
	@Shadow
	public abstract World getWorld();
	
	@Shadow
	public abstract boolean isPushedByFluids();
	
	@Shadow
	public abstract Vec3d getVelocity();
	
	@Shadow
	public abstract void setVelocity(Vec3d velocity);
	
	@Unique
	private ArcanaFluid maxSubmergedFluid;
	@Unique
	private double maxFluidHeight;
	
	@ModifyReturnValue(method = "updateWaterState", at = @At("TAIL"))
	private boolean updateWaterState(boolean original){
		Entity self = (Entity)(Object)this;
		maxSubmergedFluid = null;
		maxFluidHeight = 0;
		boolean inAny = false;
		for(ArcanaFluid fluid : ArcanaRegistry.STILL_FLUIDS){
			TagKey<Fluid> tag = fluid.getTag();
			boolean submerged = updateMovementInCustomFluids(tag, fluid.getEntityPushStrength(self));
			if(submerged){
				fluid.onEntityInteractTick(self);
				double thisHeight = fluidHeight.getDouble(tag);
				if(thisHeight > maxFluidHeight){
					maxSubmergedFluid = fluid;
					maxFluidHeight = thisHeight;
				}
				inAny = true;
			}
		}
		return original || inAny;
	}
	
	public @Nullable ArcanaFluid arcana$getMaxSubmergedFluid(){
		return maxSubmergedFluid;
	}
	
	public double arcana$getMaxFluidHeight(){
		return maxFluidHeight;
	}
	
	@Unique
	public boolean updateMovementInCustomFluids(TagKey<Fluid> tag, double speed){
		if(isRegionUnloaded())
			return false;
		else{
			Box box = getBoundingBox().contract(0.001);
			int minX = MathHelper.floor(box.minX);
			int maxX = MathHelper.ceil(box.maxX);
			int minY = MathHelper.floor(box.minY);
			int maxY = MathHelper.ceil(box.maxY);
			int minZ = MathHelper.floor(box.minZ);
			int maxZ = MathHelper.ceil(box.maxZ);
			double maxDepth = 0;
			boolean pushable = isPushedByFluids();
			boolean touching = false;
			Vec3d totalPush = Vec3d.ZERO;
			int blocksTouched = 0;
			BlockPos.Mutable cursor = new BlockPos.Mutable();
			
			for(int x = minX; x < maxX; x++)
				for(int y = minY; y < maxY; y++)
					for(int z = minZ; z < maxZ; z++){
						cursor.set(x, y, z);
						FluidState fluid = getWorld().getFluidState(cursor);
						if(fluid.isIn(tag)){
							double fluidHeight = y + fluid.getHeight(getWorld(), cursor);
							if(fluidHeight >= box.minY){
								touching = true;
								maxDepth = Math.max(fluidHeight - box.minY, maxDepth);
								if(pushable){
									Vec3d fluidSpeed = fluid.getVelocity(getWorld(), cursor);
									if(maxDepth < 0.4)
										fluidSpeed = fluidSpeed.multiply(maxDepth);
									
									totalPush = totalPush.add(fluidSpeed);
									blocksTouched++;
								}
							}
						}
					}
			
			if(totalPush.length() > 0){
				if(blocksTouched > 0)
					totalPush = totalPush.multiply(1f / blocksTouched);
				
				if(!(((Object)this) instanceof PlayerEntity))
					totalPush = totalPush.normalize();
				
				Vec3d velocity = getVelocity();
				totalPush = totalPush.multiply(speed);
				double minSpeed = 0.003;
				if(Math.abs(velocity.x) < minSpeed && Math.abs(velocity.z) < minSpeed && totalPush.length() < 0.0045)
					totalPush = totalPush.normalize().multiply(0.0045);
				
				setVelocity(getVelocity().add(totalPush));
			}
			
			fluidHeight.put(tag, maxDepth);
			return touching;
		}
	}
}