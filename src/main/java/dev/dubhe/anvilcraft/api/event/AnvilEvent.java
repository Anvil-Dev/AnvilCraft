package dev.dubhe.anvilcraft.api.event;

import dev.dubhe.anvilcraft.entity.FallingGiantAnvilEntity;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;

@Getter
public class AnvilEvent extends EntityEvent {
    private final FallingBlockEntity entity;

    public AnvilEvent(FallingBlockEntity entity) {
        super(entity);
        this.entity = entity;
    }

    @Getter
    public static class OnLand extends AnvilEvent {
        private final Level level;
        private final BlockPos pos;
        private final float fallDistance;

        @Setter
        private boolean isAnvilDamage = false;

        /**
         * 铁砧落地事件
         *
         * @param level        世界
         * @param pos          位置
         * @param entity       铁砧
         * @param fallDistance 下落距离
         */
        public OnLand(Level level, BlockPos pos, FallingBlockEntity entity, float fallDistance) {
            super(entity);
            this.level = level;
            this.pos = pos;
            this.fallDistance = fallDistance;
        }
    }

    @Getter
    public static class CollisionBlock extends AnvilEvent implements ICancellableEvent {
        private static final double MIN_NORMAL_SPEED_RATIO = 0.25;

        private final Level level;
        private final BlockPos pos;
        private final double speed;
        private final double normalSpeed;

        @Setter
        private boolean isAnvilDamage = false;

        /** 仅提供速率时，将其作为正面撞击的速度。 */
        public CollisionBlock(Level level, BlockPos pos, FallingBlockEntity entity, double speed) {
            this(level, pos, entity, speed, speed);
        }

        /**
         * 铁砧接触方块时的入射速度。
         *
         * @param level       碰撞所在世界
         * @param pos         接触的方块位置
         * @param entity      撞击方块的铁砧
         * @param speed       碰撞前的总速率
         * @param normalSpeed 碰撞前沿撞击面法线朝向方块的速度分量
         */
        public CollisionBlock(Level level, BlockPos pos, FallingBlockEntity entity, double speed, double normalSpeed) {
            super(entity);
            this.level = level;
            this.pos = pos;
            this.speed = speed;
            this.normalSpeed = normalSpeed;
        }

        /** 高速擦过表面时只报告接触，配方和爆炸还需要足够的法向速度。 */
        public static boolean hasSufficientNormalSpeed(double speed, double normalSpeed) {
            return normalSpeed > 0 && normalSpeed >= speed * MIN_NORMAL_SPEED_RATIO;
        }

        public boolean hasSufficientNormalSpeed() {
            return hasSufficientNormalSpeed(this.speed, this.normalSpeed);
        }
    }

    @Getter
    public static class GiantOnLand extends AnvilEvent {
        private final Level level;
        private final BlockPos pos;
        private final float fallDistance;
        private final FallingGiantAnvilEntity entity;

        @Setter
        private boolean isAnvilDamage = false;

        /**
         * 铁砧落地事件
         *
         * @param level        世界
         * @param pos          位置
         * @param entity       铁砧
         * @param fallDistance 下落距离
         */
        public GiantOnLand(Level level, BlockPos pos, FallingGiantAnvilEntity entity, float fallDistance) {
            super(entity);
            this.level = level;
            this.pos = pos;
            this.fallDistance = fallDistance;
            this.entity = entity;
        }
    }

    /**
     * 世界内配方处理开始。在服务器线程、{@code handleNeoAnvilRecipe} 进入时发布。
     * 用于隔离同一落点上的多个实体锅批次。
     */
    @Getter
    public static class BeforeInWorldRecipe extends AnvilEvent {
        private final OnLand landing;

        public BeforeInWorldRecipe(OnLand landing) {
            super(landing.getEntity());
            this.landing = landing;
        }
    }

    /**
     * 世界内配方处理结束。无论成功与否都会在 {@code finally} 中发布。
     */
    @Getter
    public static class AfterInWorldRecipe extends AnvilEvent {
        private final OnLand landing;

        public AfterInWorldRecipe(OnLand landing) {
            super(landing.getEntity());
            this.landing = landing;
        }
    }

    @Getter
    public static class HurtEntity extends AnvilEvent {
        private final BlockPos pos;
        private final Level level;
        private final Entity hurtedEntity;
        private final float damage;

        /**
         * 铁砧伤害实体
         *
         * @param entity       铁砧
         * @param pos          位置
         * @param level        世界
         * @param hurtedEntity 被伤害的实体
         * @param damage       伤害
         */
        public HurtEntity(
            FallingBlockEntity entity,
            BlockPos pos,
            Level level,
            Entity hurtedEntity,
            float damage
        ) {
            super(entity);
            this.pos = pos;
            this.level = level;
            this.hurtedEntity = hurtedEntity;
            this.damage = damage;
        }
    }
}
