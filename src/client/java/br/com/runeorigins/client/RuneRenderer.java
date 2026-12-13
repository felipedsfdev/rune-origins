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

import java.util.List;

final class RuneRenderer extends MobRenderer<RuneMob, RuneRenderer.RuneModel> {
    private final ResourceLocation texture;

    RuneRenderer(EntityRendererProvider.Context context, RuneMob.Role role) {
        super(context, new RuneModel(role), role.width * .43f);
        texture = RuneOrigins.id("textures/entity/" + role.id() + ".png");
    }

    @Override public ResourceLocation getTextureLocation(RuneMob entity) { return texture; }

    @Override protected void scale(RuneMob mob, PoseStack pose, float partialTick) {
        RuneMob.Role role = mob.role();
        float height = switch (role) {
            case ENDERFISH, DRONE, LIMB -> .60f;
            case PORO, SQUIRREL, ITEM_SPIDER, HEX_HOUND, FROST_BEAST -> .95f;
            case FOOT, BLAST_BOT, HEAL_TOWER -> 1.15f;
            default -> 1.82f;
        };
        float breadth = Mth.clamp(Mth.sqrt(role.width / .72f), .66f, 1.45f);
        pose.scale(breadth, role.height / height, breadth);
    }

    static final class RuneModel extends EntityModel<RuneMob> {
        private final RuneMob.Role role;
        private final ModelPart root;
        private final List<ModelPart> parts;

        RuneModel(RuneMob.Role role) {
            this.role = role;
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition body = mesh.getRoot().addOrReplaceChild("silhouette", CubeListBuilder.create(), PartPose.ZERO);
            switch (role) {
                case ENDERFISH -> fish(body);
                case ITEM_SPIDER, PORO, SQUIRREL, HEX_HOUND, FROST_BEAST -> beast(body, role);
                case DRONE, BLAST_BOT, HEAL_TOWER, LIMB -> machine(body, role);
                case FOOT -> foot(body);
                default -> figure(body, role);
            }
            root = LayerDefinition.create(mesh, 128, 112).bakeRoot().getChild("silhouette");
            parts = root.getAllParts().toList();
        }

        private static void fish(PartDefinition root) {
            cube(root, "body", 0, 0, 0, 19, 0, -4, -3, -5, 8, 6, 12);
            var head = cube(root, "head", 50, 0, 0, 18, -4, -3.5f, -2, -5, 7, 5, 5);
            cube(head, "jaw", 32, 56, 0, 2, -2, -3, 0, -3, 6, 2, 4);
            var tail = cube(root, "tail", 48, 56, 0, 18, 6, -2, -2, 0, 4, 4, 5);
            cube(tail, "fin", 64, 56, 0, 0, 4, -.5f, -4, 0, 1, 8, 4);
            for (int side : new int[]{-1, 1}) {
                cube(root, side < 0 ? "leftFin" : "rightFin", 80, 56, side * 4, 19, 1,
                    side < 0 ? -4 : 0, -1, -2, 4, 1, 5);
            }
            cube(root, "crest", 96, 76, 0, 16, 2, -.5f, -4, -4, 1, 4, 8);
        }

        private static void beast(PartDefinition root, RuneMob.Role role) {
            cube(root, "body", 0, 0, 0, 17, 1, -5, -5, -6, 10, 8, 12);
            var head = cube(root, "head", 50, 0, 0, 15, -5, -4, -4, -6, 8, 7, 8);
            int legs = role == RuneMob.Role.ITEM_SPIDER ? 8 : 4;
            for (int index = 0; index < legs; index++) {
                int side = index % 2 == 0 ? -1 : 1;
                int row = index / 2;
                int z = role == RuneMob.Role.ITEM_SPIDER ? row * 3 - 4 : row * 8 - 4;
                var leg = cube(root, "leg" + index, index % 4 * 16, 30, side * 4, 18, z, -1.5f, 0, -2, 3, 6, 4);
                if (role == RuneMob.Role.ITEM_SPIDER) {
                    cube(leg, "tip", 16, 76, 0, 5, 0, -1, 0, -1, 2, 4, 2);
                }
            }
            switch (role) {
                case ITEM_SPIDER -> {
                    cube(root, "cargo", 0, 56, 0, 13, 3, -4, -3, -3, 8, 4, 7);
                    cube(head, "leftClaw", 16, 56, -3, 1, -6, -2, -1, -3, 2, 2, 4);
                    cube(head, "rightClaw", 16, 56, 3, 1, -6, 0, -1, -3, 2, 2, 4);
                }
                case PORO -> {
                    cube(head, "tongue", 48, 76, 0, 2, -6, -1.5f, 0, -1, 3, 3, 2);
                    horns(head, 2.7f, -4, -2, 3);
                    cube(root, "tail", 64, 56, 0, 16, 7, -2, -2, 0, 4, 5, 4);
                }
                case SQUIRREL -> {
                    ears(head, 2.5f, -4, -1, 4);
                    var tail = cube(root, "tail", 64, 56, 0, 18, 6, -2, -5, 0, 4, 7, 5);
                    cube(tail, "brush", 64, 76, 0, -4, 3, -3, -7, -1, 6, 9, 7);
                }
                case HEX_HOUND -> {
                    ears(head, 3, -4, -1, 4);
                    cube(head, "muzzle", 32, 56, 0, 1, -5, -3, -1, -4, 6, 4, 4);
                    cube(root, "armour", 0, 56, 0, 13, 0, -5.5f, -3, -5, 11, 4, 10);
                    cube(root, "tail", 64, 56, 0, 15, 7, -1, -1, 0, 2, 2, 6);
                }
                case FROST_BEAST -> {
                    horns(head, 3, -4, -2, 5);
                    cube(head, "muzzle", 32, 56, 0, 2, -5, -3.5f, -1, -4, 7, 5, 4);
                    for (int index = 0; index < 3; index++) {
                        cube(root, "ice" + index, 80, 56, 0, 12, index * 4 - 4, -2, -5 + index, -1, 4, 6, 3);
                    }
                }
                default -> { }
            }
        }

        private static void machine(PartDefinition root, RuneMob.Role role) {
            float y = switch (role) {
                case DRONE -> 18;
                case LIMB -> 20;
                default -> 15;
            };
            cube(root, "body", 0, 0, 0, y, 0, -4, -4, -4, 8, 8, 8);
            cube(root, "head", 50, 0, 0, y - 4, -1, -3, -4, -3, 6, 6, 6);
            switch (role) {
                case DRONE -> {
                    for (int index = 0; index < 4; index++) {
                        int x = index % 2 == 0 ? -6 : 6;
                        int z = index < 2 ? -5 : 5;
                        cube(root, "strut" + index, 16, 56, x, y, z, x < 0 ? 0 : -6, -1, -1, 6, 2, 2);
                        var rotor = cube(root, "rotor" + index, 32, 56, x, y - 3, z, -3, 0, -.5f, 6, 1, 1);
                        cube(rotor, "blade", 40, 76, 0, 0, 0, -.5f, 0, -3, 1, 1, 6);
                    }
                }
                case BLAST_BOT -> {
                    cube(root, "leftTread", 0, 76, -5, 21, 0, -2, -2, -5, 4, 5, 10);
                    cube(root, "rightTread", 0, 76, 5, 21, 0, -2, -2, -5, 4, 5, 10);
                    cube(root, "rotor0", 48, 76, 0, 16, -4, -2, -2, -5, 4, 4, 6);
                    cube(root, "stack", 80, 76, 2, 10, 3, -1, -3, -1, 2, 6, 2);
                }
                case HEAL_TOWER -> {
                    cube(root, "plinth", 0, 76, 0, 22, 0, -5, -2, -5, 10, 4, 10);
                    var rotor = cube(root, "rotor0", 48, 56, 0, 12, 0, -8, -1, -1, 16, 2, 2);
                    cube(rotor, "crossarm", 64, 76, 0, 0, 0, -1, -1, -8, 2, 2, 16);
                    cube(root, "crest", 80, 56, 0, 9, 0, -2, -4, -2, 4, 7, 4);
                }
                case LIMB -> {
                    cube(root, "coil", 48, 76, 0, 19, 3, -2, -2, 0, 4, 4, 3);
                    cube(root, "contact", 80, 76, 0, 18, -4, -1, -1, -2, 2, 2, 3);
                }
                default -> { }
            }
        }

        private static void foot(PartDefinition root) {
            cube(root, "body", 0, 0, 0, 24, 0, -8, -6, -12, 16, 6, 21);
            var cuff = cube(root, "head", 74, 0, 0, 18, 3, -5, -10, -5, 10, 10, 10);
            cube(cuff, "band", 64, 76, 0, -8, 0, -5.5f, -2, -5.5f, 11, 2, 11);
            for (int index = 0; index < 4; index++) {
                cube(root, "toe" + index, 16 * index, 56, index * 4 - 6, 22, -11, -1.5f, -2, -4, 3, 4, 6);
            }
        }

        private static void figure(PartDefinition root, RuneMob.Role role) {
            var body = cube(root, "body", 32, 0, 0, 14, 0, -5, -11, -3, 10, 11, 6);
            var head = cube(root, "head", 0, 0, 0, 4, 0, -4, -8, -4, 8, 8, 8);
            for (int side = 0; side < 2; side++) {
                int sign = side == 0 ? -1 : 1;
                var arm = cube(root, "arm" + side, side * 17, 24, sign * 6, 5, 0, -2, -1, -2, 4, 11, 4);
                cube(root, "leg" + side, 34 + side * 20, 24, sign * 2.5f, 14, 0, -2, 0, -2.5f, 4, 10, 5);
                if (role == RuneMob.Role.HEX_GOLEM || role == RuneMob.Role.SENTINEL || role == RuneMob.Role.DARKIN_HUNTER) {
                    cube(arm, "pauldron", 0, 56, 0, 0, 0, -3, -2, -3, 6, 4, 6);
                    cube(arm, "brace", 32, 56, 0, 7, 0, -2.5f, -1, -2.5f, 5, 4, 5);
                }
            }
            switch (role) {
                case PIRATE -> {
                    cube(head, "brim", 0, 76, 0, -6, 0, -6, -1, -5, 12, 2, 10);
                    cube(head, "crown", 64, 56, 0, -8, 0, -4, -3, -3, 8, 4, 6);
                    cube(head, "feather", 96, 76, 4, -8, 1, 0, -4, 0, 1, 5, 3);
                    cube(body, "sash", 48, 76, 0, -3, 0, -5.5f, -1, -3.5f, 11, 2, 7);
                }
                case GOLD_MERCHANT -> {
                    cube(head, "band", 32, 56, 0, -7, 0, -5, -2, -4.5f, 10, 4, 9);
                    cube(head, "crown", 64, 56, 0, -9, 0, -4, -3, -4, 8, 4, 8);
                    cube(head, "brooch", 96, 76, 0, -7, -4, -1.5f, -1, -1, 3, 3, 1);
                    cube(body, "sash", 48, 76, 0, -3, 0, -5.5f, -1, -3.5f, 11, 2, 7);
                    cape(root, 10, 13);
                }
                case RAIDER -> {
                    cube(head, "bandana", 64, 56, 0, -5, 0, -4.5f, -2, -4.5f, 9, 3, 9);
                    cube(head, "knot", 96, 76, -4, -4, 3, -2, 0, 0, 3, 4, 2);
                    cube(body, "pouch", 48, 76, 4, -4, 2, -1, -1, -1, 4, 5, 3);
                }
                case JAX -> {
                    cube(head, "visor", 32, 56, 0, -4, -4, -4, -2, -1, 8, 3, 2);
                    horns(head, 3, -7, -1, 4);
                    cape(root, 10, 12);
                    cube(root.getChild("arm1"), "relic", 80, 76, 0, 10, -1, -1, -4, -1, 2, 14, 2);
                }
                case DARKIN_HUNTER, CULTIST, SOUL_EATER, INFECTED, SPIRIT_GUARDIAN -> {
                    if (role != RuneMob.Role.INFECTED) cape(root, 9, role == RuneMob.Role.SOUL_EATER ? 16 : 12);
                    if (role == RuneMob.Role.CULTIST || role == RuneMob.Role.SOUL_EATER || role == RuneMob.Role.SPIRIT_GUARDIAN) {
                        horns(head, 3, -7, -1, role == RuneMob.Role.SPIRIT_GUARDIAN ? 6 : 4);
                    } else cube(head, "hood", 32, 56, 0, -7, 0, -4.5f, -2, -4.5f, 9, 3, 9);
                }
                case HEX_GOLEM, SENTINEL -> {
                    cube(body, "core", 32, 56, 0, -6, -3, -2, -2, -1, 4, 4, 2);
                    cube(head, "crest", 64, 56, 0, -8, 0, -1, -5, -2, 2, 6, 4);
                    if (role == RuneMob.Role.SENTINEL) cape(root, 11, 14);
                }
                case MECHANIC, TRANSPORTER, HACKER -> {
                    cube(body, "pack", 32, 56, 0, -6, 4, -3, -4, -1, 6, 8, 3);
                    cube(head, "goggles", 64, 56, 0, -4, -4, -4, -1, -1, 8, 2, 2);
                    if (role == RuneMob.Role.HACKER) cube(head, "antenna", 96, 76, -3, -7, 1, 0, -4, 0, 1, 5, 1);
                }
                case DUMMY -> {
                    cube(body, "target", 32, 56, 0, -6, -4, -4, -4, -1, 8, 8, 2);
                    cube(head, "peg", 64, 56, 0, -8, 0, -1, -2, -1, 2, 3, 2);
                }
                default -> { }
            }
        }

        private static void ears(PartDefinition head, float x, float y, float z, float height) {
            cube(head, "leftEar", 16, 56, -x, y, z, -1, -height, -1, 2, height + 1, 2);
            cube(head, "rightEar", 16, 56, x, y, z, -1, -height, -1, 2, height + 1, 2);
        }

        private static void horns(PartDefinition head, float x, float y, float z, float height) {
            ears(head, x, y, z, height);
            cube(head.getChild("leftEar"), "point", 32, 56, 0, -height, 0, -2, -2, -.5f, 2, 3, 1);
            cube(head.getChild("rightEar"), "point", 32, 56, 0, -height, 0, 0, -2, -.5f, 2, 3, 1);
        }

        private static void cape(PartDefinition root, float width, float height) {
            cube(root, "cape", 0, 76, 0, 5, 3.5f, -width / 2, 0, 0, width, height, 1);
        }

        private static PartDefinition cube(PartDefinition root, String key, int u, int v, float x, float y, float z,
                                           float minX, float minY, float minZ, float width, float height, float depth) {
            return root.addOrReplaceChild(key, CubeListBuilder.create().texOffs(u, v).addBox(minX, minY, minZ, width, height, depth),
                PartPose.offset(x, y, z));
        }

        @Override public void setupAnim(RuneMob mob, float step, float amount, float age, float yaw, float pitch) {
            animate(mob.getId(), step, amount, age, yaw, pitch);
        }

        void animate(int entityId, float step, float amount, float age, float yaw, float pitch) {
            for (ModelPart part : parts) part.resetPose();
            ModelPart head = root.getChild("head");
            head.yRot = Mth.clamp(yaw, -65, 65) * Mth.DEG_TO_RAD;
            head.xRot = Mth.clamp(pitch, -35, 35) * Mth.DEG_TO_RAD;
            float look = Mth.sin(age * .12f + entityId);
            float stride = Mth.cos(step * .68f);
            if (root.hasChild("arm0")) {
                root.getChild("arm0").xRot = -stride * amount + look * .035f;
                root.getChild("arm1").xRot = stride * amount - Mth.sin(attackTime * Mth.PI) * 1.35f;
            }
            for (int index = 0; index < 8; index++) {
                if (!root.hasChild("leg" + index)) break;
                var leg = root.getChild("leg" + index);
                boolean offset = (index / 2 + index % 2) % 2 != 0;
                leg.xRot = (offset ? -stride : stride) * 1.18f * amount;
                if (role == RuneMob.Role.ITEM_SPIDER) {
                    leg.zRot = (index % 2 == 0 ? 1 : -1) * (1.02f + leg.xRot * .3f);
                    leg.yRot = (index % 2 == 0 ? -1 : 1) * ((index / 2 - 1.5f) * .24f);
                    leg.getChild("tip").zRot = -leg.zRot * .74f;
                }
            }
            if (root.hasChild("cape")) {
                root.getChild("cape").xRot = .12f + amount * .32f;
                root.getChild("cape").zRot = look * .07f;
            }
            if (root.hasChild("tail")) {
                root.getChild("tail").yRot = Mth.sin(age * (role == RuneMob.Role.ENDERFISH ? .52f : .29f)) * (.25f + amount * .34f);
                if (role == RuneMob.Role.SQUIRREL) root.getChild("tail").xRot = -.52f + look * .14f;
            }
            if (head.hasChild("leftEar")) {
                head.getChild("leftEar").zRot = -.28f + look * .08f;
                head.getChild("rightEar").zRot = .28f + look * .08f;
            }
            for (int index = 0; index < 4; index++) {
                if (!root.hasChild("rotor" + index)) break;
                var rotor = root.getChild("rotor" + index);
                if (role == RuneMob.Role.BLAST_BOT) rotor.zRot = age * (.23f + amount * .6f);
                else rotor.yRot = (index % 2 == 0 ? 1 : -1) * age * (role == RuneMob.Role.DRONE ? .96f : .11f);
            }
            if (role == RuneMob.Role.DRONE || role == RuneMob.Role.HEAL_TOWER || role == RuneMob.Role.ENDERFISH) {
                root.y += look * .65f;
            }
            if (role == RuneMob.Role.ENDERFISH) {
                root.getChild("leftFin").zRot = look * .4f;
                root.getChild("rightFin").zRot = -look * .4f;
                head.getChild("jaw").xRot = Mth.sin(attackTime * Mth.PI) * .55f;
            }
            if (role == RuneMob.Role.FOOT) {
                for (int index = 0; index < 4; index++) root.getChild("toe" + index).xRot = Mth.sin(age * .18f - index * .5f) * .22f;
            }
        }

        @Override public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay, int color) {
            root.render(pose, vertices, light, overlay, color);
        }
    }
}
