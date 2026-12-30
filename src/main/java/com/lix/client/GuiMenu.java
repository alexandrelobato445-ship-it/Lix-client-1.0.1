package com.lix.client;

import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

public class GuiHud extends GuiScreen {
    private static final String[] TEXT = {"FPS: 60", "CPS: 0 | 0", "Ping: 50 ms", "[Sprint ativado]"};
    private int drag = -1, dx, dy;

    @Override
    public void drawScreen(int mx, int my, float p) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "Arraste os textos. ESC para salvar.", width / 2, height / 2, 0xFFFF55);
        for (int i = 0; i < TEXT.length; i++) {
            int[] q = LixClient.POS[i];
            drawRect(q[0] - 2, q[1] - 2, q[0] + fontRendererObj.getStringWidth(TEXT[i]) + 2, q[1] + 10, 0x80000000);
            fontRendererObj.drawStringWithShadow(TEXT[i], q[0], q[1], 0xFFFFFF);
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (int i = 0; i < TEXT.length; i++) {
            int[] q = LixClient.POS[i];
            // margem extra para facilitar o toque
            if (mx >= q[0] - 4 && mx <= q[0] + fontRendererObj.getStringWidth(TEXT[i]) + 4
                    && my >= q[1] - 3 && my <= q[1] + 11) {
                drag = i;
                dx = mx - q[0];
                dy = my - q[1];
                return;
            }
        }
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (drag < 0) return;
        LixClient.POS[drag][0] = Math.max(0, Math.min(width - 20, mx - dx));
        LixClient.POS[drag][1] = Math.max(0, Math.min(height - 10, my - dy));
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        drag = -1;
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
