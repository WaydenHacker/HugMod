package ru.hugmod.mixin.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ru.hugmod.client.ClientConfig;
import ru.hugmod.client.HugClientState;
import ru.hugmod.client.HugPose;

/** После обычной расстановки частей тела подменяем позу рук/головы, если игрок обнимается. */
@Mixin(PlayerEntityModel.class)
public abstract class PlayerEntityModelMixin<T extends LivingEntity> extends BipedEntityModel<T> {
    @Shadow @Final public ModelPart leftSleeve;
    @Shadow @Final public ModelPart rightSleeve;

    public PlayerEntityModelMixin(ModelPart root) {
        super(root);
    }

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void hugmod$applyHugPose(T entity, float limbAngle, float limbDistance, float animationProgress,
                                     float headYaw, float headPitch, CallbackInfo ci) {
        HugClientState.Pose pose = HugClientState.get(entity.getUuid());
        if (pose == null || !ClientConfig.get().animation) return;

        if (Float.isNaN(pose.startAnim)) pose.startAnim = animationProgress;
        float elapsed = Math.max(0f, animationProgress - pose.startAnim);

        HugPose.apply(this.head, this.rightArm, this.leftArm, elapsed, pose.total);

        this.hat.copyTransform(this.head);
        this.leftSleeve.copyTransform(this.leftArm);
        this.rightSleeve.copyTransform(this.rightArm);
    }
}
