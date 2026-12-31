package dev.sono.brylndnotify.background;

public interface Background {
    String id();
    ConfiguredCharacter left();
    ConfiguredCharacter width_1();
    ConfiguredCharacter width_2();
    ConfiguredCharacter width_4();
    ConfiguredCharacter width_8();
    ConfiguredCharacter width_16();
    ConfiguredCharacter width_32();
    ConfiguredCharacter width_64();
    ConfiguredCharacter width_128();
    ConfiguredCharacter right();

    String createImagePrefix(float advance, float leftMargin, float rightMargin);
    String createImageSuffix(float advance, float leftMargin, float rightMargin);
    String createImage(float advance, float leftMargin, float rightMargin);
}