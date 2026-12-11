package me.supcheg.advancedgui.resourcepack;

public interface ResourcePackProvider {
    GeneratedResourcePack resourcePack();

    GeneratedResourcePack resourcePackBySha1(String sha1Hex);
}
