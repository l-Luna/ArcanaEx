package arcana.entities.crimson;

import arcana.ArcanaRegistry;
import arcana.ArcanaTags;
import arcana.cca_components.CaArrow;
import arcana.entities.goal.AnyBowAttackGoal;
import arcana.items.CrimsonLongbowItem;
import net.minecraft.block.BlockState;
import net.minecraft.entity.*;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.BowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.*;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class CrimsonArcherEntity extends CrimsonEntity implements RangedAttackMob{
	
	private final AnyBowAttackGoal<CrimsonArcherEntity> bowAttackGoal = new AnyBowAttackGoal<>(this, 1, 30, 15);
	private final MeleeAttackGoal meleeAttackGoal = new MeleeAttackGoal(this, 1.3, false){
		public void start(){
			super.start();
			setAttacking(true);
		}
		
		public void stop(){
			super.stop();
			setAttacking(false);
		}
	};
	
	public CrimsonArcherEntity(EntityType<? extends HostileEntity> entityType, World world){
		super(entityType, world);
		updateAttackType();
	}
	
	// setup
	
	protected void initEquipment(Random random, LocalDifficulty localDifficulty){
		super.initEquipment(random, localDifficulty);
		equipStack(EquipmentSlot.MAINHAND, new ItemStack(ArcanaRegistry.CRIMSON_LONGBOW));
	}
	
	public EntityData initialize(ServerWorldAccess world, LocalDifficulty difficulty, SpawnReason spawnReason, @Nullable EntityData entityData){
		EntityData i = super.initialize(world, difficulty, spawnReason, entityData);
		updateAttackType();
		return i;
	}
	
	// "if you don't have a bow, don't try to use it"
	public void updateAttackType(){
		if(getWorld() != null && !getWorld().isClient){
			goalSelector.remove(meleeAttackGoal);
			goalSelector.remove(bowAttackGoal);
			ItemStack itemStack = getStackInHand(getBowHand());
			if(itemStack.getItem() instanceof BowItem)
				goalSelector.add(4, bowAttackGoal);
			else
				goalSelector.add(4, meleeAttackGoal);
		}
	}
	
	// attributes
	
	public static DefaultAttributeContainer.Builder createArcherAttributes(){
		return CrimsonEntity.createCrimsonAttributes().add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3);
	}
	
	// behaviour
	
	public void shootAt(LivingEntity target, float pullProgress){
		Hand hand = getBowHand();
		ItemStack bowStack = getStackInHand(hand);
		ItemStack arrowStack = getProjectileType(bowStack);
		PersistentProjectileEntity arrow = createArrowProjectile(arrowStack, pullProgress, bowStack);
		double diffX = target.getX() - getX();
		double diffY = target.getBodyY(0.3333333333333333) - arrow.getY();
		double diffZ = target.getZ() - getZ();
		double dist = Math.sqrt(diffX * diffX + diffZ * diffZ);
		arrow.setVelocity(diffX, diffY + dist * 0.2f, diffZ, 1.6f, 14f - getWorld().getDifficulty().getId() * 4);
		if(arrow instanceof ArrowEntity ae && bowStack.getItem() instanceof CrimsonLongbowItem)
			CaArrow.setProjected(ae, true);
		playSound(SoundEvents.ENTITY_SKELETON_SHOOT, 1, 1 / (getRandom().nextFloat() * .4f + .8f));
		getWorld().spawnEntity(arrow);
	}
	
	private @NotNull Hand getBowHand(){
		return getMainHandStack().getItem() instanceof BowItem ? Hand.MAIN_HAND : Hand.OFF_HAND;
	}
	
	protected PersistentProjectileEntity createArrowProjectile(ItemStack arrow, float damageModifier, ItemStack shotFrom){
		return ProjectileUtil.createArrowProjectile(this, arrow, damageModifier, shotFrom);
	}
	
	public void equipStack(EquipmentSlot slot, ItemStack stack){
		super.equipStack(slot, stack);
		if(!getWorld().isClient)
			updateAttackType();
	}
	
	// target enemies through thin blocks when using the crimson longbow
	public boolean canSee(Entity entity){
		boolean canShootThrough = getMainHandStack().getItem() instanceof CrimsonLongbowItem
		                       || getOffHandStack().getItem() instanceof CrimsonLongbowItem;
		if(canShootThrough){
			Vec3d src = new Vec3d(getX(), getEyeY(), getZ());
			Vec3d dst = new Vec3d(entity.getX(), entity.getEyeY(), entity.getZ());
			if(entity.getWorld() != getWorld() || src.distanceTo(dst) > 128)
				return false;
			return this.getWorld().raycast(new RaycastContext(src, dst, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this){
				// allow seeing through thin blocks
				public VoxelShape getBlockShape(BlockState state, BlockView world, BlockPos pos){
					return state.isIn(ArcanaTags.PROJECTED_ARROW_IGNORES) ? VoxelShapes.empty() : super.getBlockShape(state, world, pos);
				}
			}).getType() == HitResult.Type.MISS;
		}
		return super.canSee(entity);
	}
	
	// serialization
	
	public void readCustomDataFromNbt(NbtCompound nbt){
		super.readCustomDataFromNbt(nbt);
		updateAttackType();
	}
	
	// work with custom bows
	
}