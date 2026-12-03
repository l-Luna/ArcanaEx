package arcana.entities.goal;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.RangedAttackMob;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.BowItem;
import net.minecraft.util.Hand;

import java.util.EnumSet;

// very few changes relative to vanilla, but copy the full vanilla class for connector compatibility & possible future customisations
// (since forge modifies BowAttackGoal in non-ABI-compatible ways)
public class AnyBowAttackGoal<T extends MobEntity & RangedAttackMob> extends Goal{
	
	protected final T actor;
	protected final double speed;
	protected int attackInterval;
	protected final float squaredRange;
	protected int cooldown = -1;
	protected int targetSeeingTicker;
	protected boolean movingToLeft;
	protected boolean backward;
	protected int combatTicks = -1;
	
	public AnyBowAttackGoal(T actor, double speed, int attackInterval, float range){
		this.actor = actor;
		this.speed = speed;
		this.attackInterval = attackInterval;
		squaredRange = range * range;
		setControls(EnumSet.of(Goal.Control.MOVE, Goal.Control.LOOK));
	}
	
	public void setAttackInterval(int attackInterval){
		this.attackInterval = attackInterval;
	}
	
	public boolean canStart(){
		return actor.getTarget() != null && isHoldingBow();
	}
	
	protected boolean isHoldingBow(){
		return actor.isHolding(x -> x.getItem() instanceof BowItem);
	}
	
	public boolean shouldContinue(){
		return (canStart() || !actor.getNavigation().isIdle()) && isHoldingBow();
	}
	
	public void start(){
		super.start();
		actor.setAttacking(true);
	}
	
	public void stop(){
		super.stop();
		actor.setAttacking(false);
		targetSeeingTicker = 0;
		cooldown = -1;
		actor.clearActiveItem();
	}
	
	public boolean shouldRunEveryTick(){
		return true;
	}
	
	public void tick(){
		LivingEntity target = actor.getTarget();
		if(target != null){
			double dist = actor.squaredDistanceTo(target.getX(), target.getY(), target.getZ());
			boolean canSee = actor.getVisibilityCache().canSee(target);
			boolean bl2 = targetSeeingTicker > 0;
			if(canSee != bl2)
				targetSeeingTicker = 0;
			
			if(canSee)
				++targetSeeingTicker;
			else
				--targetSeeingTicker;
			
			if(!(dist > squaredRange) && targetSeeingTicker >= 20){
				actor.getNavigation().stop();
				++combatTicks;
			}else{
				actor.getNavigation().startMovingTo(target, speed);
				combatTicks = -1;
			}
			
			if(combatTicks >= 20){
				if(actor.getRandom().nextFloat() < 0.3){
					movingToLeft = !movingToLeft;
				}
				
				if(actor.getRandom().nextFloat() < 0.3){
					backward = !backward;
				}
				
				combatTicks = 0;
			}
			
			if(combatTicks > -1){
				if(dist > squaredRange * 0.75F)
					backward = false;
				else if(dist < squaredRange * 0.25F)
					backward = true;
				
				actor.getMoveControl().strafeTo(backward ? -0.5F : 0.5F, movingToLeft ? 0.5F : -0.5F);
				actor.lookAtEntity(target, 30.0F, 30.0F);
			}else
				actor.getLookControl().lookAt(target, 30.0F, 30.0F);
			
			if(actor.isUsingItem()){
				if(!canSee && targetSeeingTicker < -60)
					actor.clearActiveItem();
				else if(canSee){
					int i = actor.getItemUseTime();
					if(i >= 20){
						actor.clearActiveItem();
						actor.shootAt(target, BowItem.getPullProgress(i));
						cooldown = attackInterval;
					}
				}
			}else if(--cooldown <= 0 && targetSeeingTicker >= -60)
				actor.setCurrentHand(actor.getMainHandStack().getItem() instanceof BowItem ? Hand.MAIN_HAND : Hand.OFF_HAND);
		}
	}
}