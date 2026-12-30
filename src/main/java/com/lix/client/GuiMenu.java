package com.lix.client;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

public class GuiMenu extends GuiScreen {
    @Override
    public void initGui() {
        buttonList.clear();
        int x = width / 2 - 155, y = height / 2 - 75;
        for (int i = 0; i < LixClient.NAMES.length; i++)
            buttonList.add(new GuiButton(i, x + (i % 2) * 160, y + (i / 2) * 22, 150, 20, label(i)));
        buttonList.add(new GuiButton(100, x + 160, y + 88, 150, 20, "Hora: " + LixClient.time));
        buttonList.add(new GuiButton(101, x, y + 110, 150, 20, "Escala da GUI: " + mc.gameSettings.guiScale));
        buttonList.add(new GuiButton(102, x + 160, y + 110, 150, 20, "Editar HUD"));
    }

    private String label(int i) {
        return LixClient.NAMES[i] + (LixClient.ON[i] ? ": §aON" : ": §cOFF");
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        if (b.id < 100) {
            LixClient.ON[b.id] = !LixClient.ON[b.id];
            b.displayString = label(b.id);
        } else if (b.id == 100) {
            LixClient.time = (LixClient.time + 6000) % 24000;
            b.displayString = "Hora: " + LixClient.time;
        } else if (b.id == 101) {
            mc.gameSettings.guiScale = (mc.gameSettings.guiScale + 1) % 4;
            mc.gameSettings.saveOptions();
            mc.displayGuiScreen(new GuiMenu());
        } else {
            mc.displayGuiScreen(new GuiHud());
        }
    }

    @Override
    public void drawScreen(int mx, int my, float p) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "Lix Client 1.0.1", width / 2, height / 2 - 92, 0x55FFFF);
        super.drawScreen(mx, my, p);
    }

    @Override
    public void onGuiClosed() {
        LixClient.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
