package org.jenroth.engine.graphics;

import static org.jenroth.library.serialization.CaseSensitivity.CASE_SENSITIVE;

import org.jenroth.library.serialization.EnumSerializer;
import org.jenroth.utility.Flags;
import org.jenroth.utility.IntEnum;

public enum FaceAttribute implements IntEnum {
    FACE_IsPortal(1),
    FACE_IsSecret(2),
    FACE_FlowDown(4),
    FACE_TexAlignDown(8),
    FACE_IsFluid(16),
    FACE_FlowUp(32),
    FACE_FlowLeft(64),
    FACE_SeenByParty(128),
    FACE_XY_PLANE(256),
    FACE_XZ_PLANE(512),
    FACE_YZ_PLANE(1024),
    FACE_FlowRight(2048),
    FACE_TexAlignLeft(4096),
    FACE_IsInvisible(8192),
    FACE_ANIMATED(16384),
    FACE_TexAlignRight(32768),
    FACE_OUTLINED(0x10000), // outline face debug
    FACE_TexAlignBottom(0x20000),
    FACE_TexMoveByDoor(0x40000),
    FACE_UNKOWN_10(0x80000), // MMExt: TriggerByTouch, doesn't work anymore
    FACE_EVENT_IS_HINT(0x100000), // The event shows a hint and does nothing else, set on load.
    // MMExt: IsEventJustHint, [MM7+]
    FACE_INDOOR_CARPET(0x200000), // MMExt: AlternativeSound
    FACE_INDOOR_SKY(0x400000), // MMExt: outdoor in software mode: horizontal flow
    FACE_FlipNormalU(0x800000),
    FACE_FlipNormalV(0x1000000),
    FACE_CLICKABLE(0x2000000), // Event can be triggered by clicking on the facet.
    FACE_PRESSURE_PLATE(0x4000000), // Event can be triggered by stepping on the facet.
    FACE_TriggerByMonster(0x8000000),
    FACE_TriggerByObject(0x10000000),
    FACE_ETHEREAL(0x20000000), // Untouchable. You can pass through it.
    // MMExt: great for vertical facets of stairs.
    // [MM7+] Shouldn't be used for sloped floor, like it's used in MM6.
    FACE_IsLava(0x40000000),
    FACE_IsPicked(0x80000000); // Was used internally in MM7 to mark faces for setting FACE_OUTLINED on them,

    public static final Flags<FaceAttribute> FACE_INDICATE = Flags.fromValue(0x6000000); // face has status bar string on hover
    // we just set FACE_OUTLINED directly.
    // TODO: MMExt: HasData, are we talking about BLVFaceExtra?

    public static final EnumSerializer<FaceAttribute> SERIALIZER =
            EnumSerializer.builder(FaceAttribute.class, CASE_SENSITIVE)
                .add(FACE_IsPortal, "IsPortal")
                .add(FACE_IsSecret, "IsSecret")
                .add(FACE_FlowDown, "ScrollDown")
                .add(FACE_TexAlignDown, "AlignTop") // TODO(captainurist): the two names disagree, find out which one is right.
                .add(FACE_IsFluid, "IsWater")
                .add(FACE_FlowUp, "ScrollUp")
                .add(FACE_FlowLeft, "ScrollLeft")
                .add(FACE_XY_PLANE, "ProjectToXY")
                .add(FACE_XZ_PLANE, "ProjectToXZ")
                .add(FACE_YZ_PLANE, "ProjectToYZ")
                .add(FACE_FlowRight, "ScrollRight")
                .add(FACE_TexAlignLeft, "AlignLeft")
                .add(FACE_IsInvisible, "Invisible")
                .add(FACE_ANIMATED, "AnimatedTFT")
                .add(FACE_TexAlignRight, "AlignRight")
                .add(FACE_TexAlignBottom, "AlignBottom")
                .add(FACE_TexMoveByDoor, "MoveByDoor")
                .add(FACE_EVENT_IS_HINT, "IsEventJustHint")
                .add(FACE_INDOOR_CARPET, "AlternativeSound")
                .add(FACE_INDOOR_SKY, "IsSky")
                .add(FACE_FlipNormalU, "FlipU")
                .add(FACE_FlipNormalV, "FlipV")
                .add(FACE_CLICKABLE, "TriggerByClick")
                .add(FACE_PRESSURE_PLATE, "TriggerByStep")
                .add(FACE_TriggerByMonster, "TriggerByMonster")
                .add(FACE_TriggerByObject, "TriggerByObject")
                .add(FACE_ETHEREAL, "Untouchable")
                .add(FACE_IsLava, "IsLava")
                .add(FACE_IsPicked, "HasData") // TODO(captainurist): the two names disagree, find out which one is right.
                .register();

    private final int value;

    FaceAttribute(int value) {
        this.value = value;
    }

    @Override
    public int value() {
        return value;
    }

    public static FaceAttribute of(int value) {
        return IntEnum.of(FaceAttribute.class, value);
    }
}
