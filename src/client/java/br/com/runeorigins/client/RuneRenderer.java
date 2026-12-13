package br.com.runeorigins.client;

import br.com.runeorigins.RuneMob;
import br.com.runeorigins.RuneOrigins;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

final class RuneRenderer extends MobRenderer<RuneMob, RuneRenderer.RuneModel> {
    private final ResourceLocation texture;

    RuneRenderer(EntityRendererProvider.Context context, RuneMob.Role role) {
        super(context, new RuneModel(role), role.width * .43f);
        texture = RuneOrigins.id("textures/entity/" + role.id() + ".png");
    }

    @Override public ResourceLocation getTextureLocation(RuneMob entity) { return texture; }

    static final class RuneModel extends EntityModel<RuneMob> {
        private final ModelPart root;
        private final RuneMob.Role role;

        RuneModel(RuneMob.Role role) {
            this.role = role;
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            switch (role) {
                case ENDERFISH -> {
                    cube(root, "body", 0, 0, 0, 21, 0, -3, -3, -5, 6, 5, 10);
                    cube(root, "head", 32, 0, 0, 20, -5, -2, -2, -3, 4, 4, 4);
                    for (int i = 0; i < 3; i++) cube(root, "fin" + i, 0, 24, 0, 21, i * 3 - 2, -5, -3, 0, 10, 1, 2);
                }
                case DRONE -> {
                    cube(root, "body", 0, 0, 0, 20, 0, -3, -3, -3, 6, 6, 6);
                    cube(root, "fin0", 0, 24, 0, 17, 0, -8, 0, -.5f, 16, 1, 1);
                    cube(root, "fin1", 0, 24, 0, 17, 0, -.5f, 0, -8, 1, 1, 16);
                    cube(root, "head", 32, 0, 0, 20, -3, -2, -2, -2, 4, 4, 2);
                }
                case ITEM_SPIDER, SQUIRREL, PORO, FROST_BEAST, HEX_HOUND -> {
                    float size = role == RuneMob.Role.FROST_BEAST ? 1.65f : role == RuneMob.Role.HEX_HOUND ? 1.16f : .75f;
                    float y = 24 - 7 * size;
                    cube(root, "body", 0, 0, 0, y, 0, -4 * size, -4 * size, -6 * size, 8 * size, 7 * size, 12 * size);
                    cube(root, "head", 32, 0, 0, y - size, -6 * size, -3 * size, -3 * size, -4 * size, 6 * size, 6 * size, 6 * size);
                    for (int i = 0; i < 4; i++) cube(root, "leg" + i, 0, 24, (i < 2 ? -4 : 4) * size, y + 2 * size,
                        (i % 2 == 0 ? -4 : 4) * size, -1.5f * size, 0, -1.5f * size, 3 * size, 5 * size, 3 * size);
                    cube(root, "fin0", 34, 22, 0, y, 6 * size, -size, -3 * size, 0, 2 * size, 3 * size, 6 * size);
                    cube(root, "fin1", 34, 22, -2.5f * size, y - 3 * size, -8 * size, -size, -3 * size, -size, 2 * size, 4 * size, 2 * size);
                    cube(root, "fin2", 34, 22, 2.5f * size, y - 3 * size, -8 * size, -size, -3 * size, -size, 2 * size, 4 * size, 2 * size);
                }
                case FOOT -> {
                    cube(root, "body", 0, 0, 0, 24, 0, -8, -7, -12, 16, 7, 21);
                    cube(root, "head", 40, 32, 0, 17, 3, -6, -9, -5, 12, 9, 10);
                    for (int i = 0; i < 4; i++) cube(root, "fin" + i, 0, 35, i * 4 - 6, 22, -12, -1.9f, -3, -5 + i * .5f, 3.8f, 4, 5);
                }
                case LIMB, HEAL_TOWER, BLAST_BOT -> {
                    float height = role.height * 16;
                    cube(root, "body", 0, 0, 0, 24, 0, -4, -height * .7f, -4, 8, height * .7f, 8);
                    if (role != RuneMob.Role.LIMB) cube(root, "head", 32, 0, 0, 24 - height * .75f, 0, -3, -3, -3, 6, 6, 6);
                    if (role == RuneMob.Role.HEAL_TOWER) cube(root, "fin0", 0, 36, 0, 24 - height * .62f, 0, -7, -1, -2, 14, 2, 4);
                }
                default -> {
                    float factor = role.height / 1.88f;
                    float waist = 24 - 11 * factor, shoulder = waist - 10 * factor;
                    cube(root, "body", 0, 0, 0, waist, 0, -5 * factor, -10 * factor, -3 * factor, 10 * factor, 11 * factor, 6 * factor);
                    cube(root, "head", 32, 0, 0, shoulder, 0, -4 * factor, -8 * factor, -4 * factor, 8 * factor, 8 * factor, 8 * factor);
                    for (int side = 0; side < 2; side++) {
                        float sign = side == 0 ? -1 : 1;
                        cube(root, "arm" + side, 0, 24, sign * 6 * factor, shoulder + 1, 0, -2 * factor, -factor, -2 * factor, 4 * factor, 12 * factor, 4 * factor);
                        cube(root, "leg" + side, 22, 24, sign * 2.4f * factor, waist, 0, -2 * factor, 0, -2.5f * factor, 4 * factor, 11 * factor, 5 * factor);
                    }
                    if (role == RuneMob.Role.PIRATE || role == RuneMob.Role.GOLD_MERCHANT || role == RuneMob.Role.JAX || role == RuneMob.Role.DARKIN_HUNTER)
                        cube(root, "fin0", 0, 45, 0, shoulder - 6 * factor, 0, -6 * factor, -1, -5 * factor, 12 * factor, 2, 10 * factor);
                }
            }
            this.root = LayerDefinition.create(mesh, 96, 80).bakeRoot();
        }

        private static void cube(PartDefinition root, String key, int u, int v, float x, float y, float z,
                                 float minX, float minY, float minZ, float width, float height, float depth) {
            root.addOrReplaceChild(key, CubeListBuilder.create().texOffs(u, v).addBox(minX, minY, minZ, width, height, depth), PartPose.offset(x, y, z));
        }

        @Override public void setupAnim(RuneMob mob, float step, float amount, float age, float yaw, float pitch) {
            if (root.hasChild("head")) {
                root.getChild("head").yRot = yaw * Mth.DEG_TO_RAD;
                root.getChild("head").xRot = pitch * Mth.DEG_TO_RAD;
            }
            for (int i = 0; i < 4; i++) {
                if (root.hasChild("leg" + i)) root.getChild("leg" + i).xRot = Mth.cos(step * .68f + i * Mth.PI) * 1.25f * amount;
                if (root.hasChild("arm" + i)) root.getChild("arm" + i).xRot = Mth.cos(step * .68f + (i + 1) * Mth.PI) * amount;
            }
            if (role == RuneMob.Role.DRONE) for (int i = 0; i < 2; i++) root.getChild("fin" + i).yRot = age * .84f;
            if (role == RuneMob.Role.ENDERFISH) for (int i = 0; i < 3; i++) root.getChild("fin" + i).zRot = Mth.cos(age * .45f + i) * .32f;
        }

        @Override public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay, int color) {
            root.render(pose, vertices, light, overlay, color);
        }
    }
}
