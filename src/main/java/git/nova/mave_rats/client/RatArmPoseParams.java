package git.nova.mave_rats.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

public final class RatArmPoseParams {

    public static final EnumProxy<HumanoidModel.ArmPose> RAT_HOLD = new EnumProxy<>(
            HumanoidModel.ArmPose.class,
            false,
            (IArmPoseTransformer) RatArmPoseParams::applyRatHoldPose
    );

    private static void applyRatHoldPose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        part.xRot = (float) (-Math.PI / 2) + model.head.xRot + 0.1F;
        part.yRot = 0.0F;
        part.zRot = 0.0F;
    }

    private RatArmPoseParams() {
    }
}
