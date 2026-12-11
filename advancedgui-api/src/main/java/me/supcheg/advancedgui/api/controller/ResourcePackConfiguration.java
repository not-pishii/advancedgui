package me.supcheg.advancedgui.api.controller;

import me.supcheg.advancedgui.api.builder.Buildable;
import me.supcheg.advancedgui.code.RecordInterface;

import java.util.function.Consumer;

@RecordInterface
public interface ResourcePackConfiguration extends Buildable<ResourcePackConfiguration, ResourcePackConfigurationBuilder> {

    static ResourcePackConfigurationBuilder resourcePackConfiguration() {
        return new ResourcePackConfigurationBuilderImpl();
    }

    static ResourcePackConfiguration resourcePackConfiguration(Consumer<ResourcePackConfigurationBuilder> consumer) {
        return Buildable.configureAndBuild(resourcePackConfiguration(), consumer);
    }

    boolean required();

    String serverAddress();

    int serverPort();
}
