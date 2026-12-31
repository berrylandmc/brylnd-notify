package dev.sono.brylndnotify.background;

public record BackgroundImpl(
        String id,
        ConfiguredCharacter left,
        ConfiguredCharacter width_1,
        ConfiguredCharacter width_2,
        ConfiguredCharacter width_4,
        ConfiguredCharacter width_8,
        ConfiguredCharacter width_16,
        ConfiguredCharacter width_32,
        ConfiguredCharacter width_64,
        ConfiguredCharacter width_128,
        ConfiguredCharacter right
) implements Background {

    @Override
    public String createImagePrefix(float advance, float leftMargin, float rightMargin) {
        if (advance <= 0) return "";
        String offset1 = OffsetFont.shortestNegChars(advance + rightMargin + right.advance());
        advance = leftMargin + advance + rightMargin;
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(left.character());
        while (advance >= 128) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_128.character());
            advance -= 128;
        }
        if (advance - 64 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_64.character());
            advance -= 64;
        }
        if (advance - 32 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_32.character());
            advance -= 32;
        }
        if (advance - 16 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_16.character());
            advance -= 16;
        }
        if (advance - 8 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_8.character());
            advance -= 8;
        }
        if (advance - 4 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_4.character());
            advance -= 4;
        }
        if (advance - 2 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_2.character());
            advance -= 2;
        }
        if (advance - 1 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_1.character());
        }
        stringBuilder.append(OffsetFont.NEG_1.character());
        stringBuilder.append(right.character());
        stringBuilder.append(offset1);
        return stringBuilder.toString();
    }

    @Override
    public String createImageSuffix(float advance, float leftMargin, float rightMargin) {
        if (advance <= 0) return "";
        return OffsetFont.shortestPosChars(rightMargin + right.advance());
    }

    @Override
    public String createImage(float advance, float leftMargin, float rightMargin) {
        if (advance <= 0) return "";
        advance = advance + leftMargin + rightMargin + 2;
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(left.character());
        while (advance >= 128) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_128.character());
            advance -= 128;
        }
        if (advance - 64 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_64.character());
            advance -= 64;
        }
        if (advance - 32 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_32.character());
            advance -= 32;
        }
        if (advance - 16 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_16.character());
            advance -= 16;
        }
        if (advance - 8 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_8.character());
            advance -= 8;
        }
        if (advance - 4 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_4.character());
            advance -= 4;
        }
        if (advance - 2 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_2.character());
            advance -= 2;
        }
        if (advance - 1 >= 0) {
            stringBuilder.append(OffsetFont.NEG_1.character());
            stringBuilder.append(width_1.character());
        }
        stringBuilder.append(OffsetFont.NEG_1.character());
        stringBuilder.append(right.character());
        return stringBuilder.toString();
    }
}