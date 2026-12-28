package com.vanillafight.mixin;

import com.vanillafight.Anims;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses the vanilla player model. Rotations are radians; negative xRot raises an arm or leg forward. */
@Mixin(PlayerModel.class)
public class PlayerModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void vanillafight$pose(AvatarRenderState state, CallbackInfo ci) {
        Anims.Playing a = Anims.get(state.id);
        if (a == null) return;
        if (a.id() >= 20 && state.walkAnimationSpeed > 0.2f) { Anims.play(state.id, 0); return; }

        PlayerModel m = (PlayerModel) (Object) this;
        ModelPart head = m.head, body = m.body, ra = m.rightArm, la = m.leftArm, rl = m.rightLeg, ll = m.leftLeg;
        float t = a.seconds();
        float snap = (float) Math.sin(Math.min(t / 0.3f, 1f) * Math.PI); // out and back
        float wave = (float) Math.sin(t * 10);
        float ease = Math.min(t * 6, 1f);

        switch (a.id()) {
            case 1, 3 -> { rot(ra, -1.6f * snap, -0.2f, 0); body.yRot = -0.5f * snap; rot(la, -0.9f, 0.5f, 0); }
            case 2 -> { rot(la, -1.6f * snap, 0.2f, 0); body.yRot = 0.5f * snap; rot(ra, -0.9f, -0.5f, 0); }
            case 4 -> { rot(rl, -1.6f * snap, 0, 0); rot(ra, 0.5f, 0, 0.6f); rot(la, -0.5f, 0, -0.6f); }
            case 5, 12 -> { rot(ra, -1.7f, -0.7f, 0); rot(la, -1.7f, 0.7f, 0); head.xRot += 0.2f; }
            case 6 -> {
                float p = (float) Math.sin(t * 30);
                rot(ra, -1.5f + 0.5f * p, -0.1f, 0); rot(la, -1.5f - 0.5f * p, 0.1f, 0); body.yRot = 0.3f * p;
            }
            case 7 -> { rot(ra, 0.6f - 3.6f * Math.min(t / 0.25f, 1f), 0, 0.1f); rot(la, 0.4f, 0, -0.3f); rot(rl, -0.6f, 0, 0); }
            case 8 -> {
                float x = t < 0.35f ? -3.0f : -0.8f;
                rot(ra, x, -0.2f, 0); rot(la, x, 0.2f, 0); rot(rl, -0.5f, 0, 0.1f); rot(ll, 0.5f, 0, -0.1f);
            }
            case 9 -> { rot(rl, -1.6f * ease, 0, 0); rot(ll, 0.6f, 0, 0); rot(ra, 0.9f, 0, 0.5f); rot(la, 0.9f, 0, -0.5f); }
            case 10 -> {
                if (t < 1.4f) {
                    float shake = 0.06f * (float) Math.sin(t * 60);
                    rot(ra, -0.4f + shake, 0, 1.0f); rot(la, -0.4f - shake, 0, -1.0f); head.xRot = -0.5f;
                    rot(rl, 0, 0, 0.3f); rot(ll, 0, 0, -0.3f);
                } else { rot(ra, -1.6f, -0.25f, 0); rot(la, -1.6f, 0.25f, 0); }
            }
            case 11 -> { rot(ra, 1.2f, 0, 0.2f); rot(la, 1.2f, 0, -0.2f); rot(rl, -0.7f, 0, 0); rot(ll, 0.9f, 0, 0); }
            case 20 -> rot(ra, 0, 0, 2.6f + 0.4f * wave);
            case 21 -> {
                body.xRot = 0.7f * ease; head.xRot = 0.8f * ease;
                head.z = -7f * ease; head.y += 1.5f * ease;
                ra.z = la.z = -6f * ease; rot(ra, 0.2f, 0, 0); rot(la, 0.2f, 0, 0);
                rl.z = ll.z = 0;
            }
            case 22 -> { float c = 0.5f + 0.25f * (float) Math.sin(t * 16); rot(ra, -1.4f, -c, 0); rot(la, -1.4f, c, 0); }
            case 23 -> {
                rot(ra, -2.5f + 0.6f * wave, 0, 0.3f); rot(la, -2.5f - 0.6f * wave, 0, -0.3f);
                rot(rl, 0.5f * wave, 0, 0); rot(ll, -0.5f * wave, 0, 0); body.yRot = 0.4f * wave; head.zRot = 0.3f * wave;
            }
            case 24 -> { rot(rl, -1.5f, 0.2f, 0); rot(ll, -1.5f, -0.2f, 0); rot(ra, -0.6f, 0, 0); rot(la, -0.6f, 0, 0); }
            case 25 -> { rot(ra, 0, 0, 1.57f); rot(la, 0, 0, -1.57f); }
            case 26 -> rot(ra, -1.57f + head.xRot, head.yRot, 0);
            case 27 -> {
                float f = 0.2f * (float) Math.sin(t * 5);
                rot(ra, -0.3f, 0, 2.0f + f); rot(la, -0.3f, 0, -2.0f - f);
            }
            default -> {}
        }
    }

    private static void rot(ModelPart p, float x, float y, float z) {
        p.xRot = x; p.yRot = y; p.zRot = z;
    }
}
