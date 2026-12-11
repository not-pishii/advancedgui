package me.supcheg.advancedgui.platform.paper.view;

import me.supcheg.advancedgui.api.audience.GuiAudience;
import me.supcheg.advancedgui.api.gui.Gui;
import me.supcheg.advancedgui.api.layout.template.anvil.InputUpdateContext;
import me.supcheg.advancedgui.platform.paper.audience.PaperPlatformAudience;

record AnvilInputUpdateContext(
        GuiView view,
        String text
) implements InputUpdateContext {

    @Override
    public GuiAudience audience() {
        return new PaperPlatformAudience(view);
    }

    @Override
    public Gui gui() {
        return view.gui();
    }
}
