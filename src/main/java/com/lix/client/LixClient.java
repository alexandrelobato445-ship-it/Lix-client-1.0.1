package com.lix.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderGlobal;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MouseHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

@Mod(modid = "lixclient", name = "Lix Client", version = "1.0.1",
     clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class LixClient {
    public static final String[] NAMES = {"FPS", "CPS", "Ping", "Toggle Sprint", "No Hurt Cam",
            "Full Bright", "TNT Timer", "Block Overlay", "Time Changer"};
    public static final boolean[] ON = {true, true, true, true, true, false, true, false, false};
    public static final int FPS = 0, CPS = 1, PING = 2, SPRINT = 3, HURT = 4, BRIGHT = 5, TNT = 6, BLOCK = 7, TIME = 8;
    // HUD: FPS, CPS, Ping, Sprint
    public static final int[][] POS = {{4, 4}, {4, 18}, {4, 32}, {4, 46}};
    public static int time = 6000;
    public static boolean freelook = false;

    private static final Minecraft mc = Minecraft.getMinecraft();
    private static Configuration config;

    private final KeyBinding menuKey = new KeyBinding("Menu Lix", Keyboard.KEY_RSHIFT, "Lix Client");
    private final KeyBinding lookKey = new KeyBinding("Free Look", Keyboard.KEY_R, "Lix Client");

    private final List<Long> left = new ArrayList<Long>();
    private final List<Long> right = new ArrayList<Long>();

    private float camYaw, camPitch;
    private float yaw, pitch, prevYaw, prevPitch;
    private int oldView, hurtTime;
    private boolean swapped, hurtSaved, wasSprint, wasBright;
    private float oldGamma = 1F;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        config = new Configuration(e.getSuggestedConfigurationFile());
        for (int i = 0; i < ON.length; i++) ON[i] = config.get("mods", NAMES[i], ON[i]).getBoolean();
        for (int i = 0; i < POS.length; i++) {
            POS[i][0] = config.get("hud", "x" + i, POS[i][0]).getInt();
            POS[i][1] = config.get("hud", "y" + i, POS[i][1]).getInt();
        }
        time = config.get("mods", "hora", time).getInt();
    }

    public static void save() {
        for (int i = 0; i < ON.length; i++) config.get("mods", NAMES[i], true).set(ON[i]);
        for (int i = 0; i < POS.length; i++) {
            config.get("hud", "x" + i, 0).set(POS[i][0]);
            config.get("hud", "y" + i, 0).set(POS[i][1]);
        }
        config.get("mods", "hora", 6000).set(time);
        config.save();
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        ClientRegistry.registerKeyBinding(menuKey);
        ClientRegistry.registerKeyBinding(lookKey);
        MinecraftForge.EVENT_BUS.register(this);
        net.minecraftforge.fml.common.FMLCommonHandler.instance().bus().register(this);

        // Free look: o mouse gira só a câmera, sem mudar a mira
        mc.mouseHelper = new MouseHelper() {
            @Override
            public void mouseXYChange() {
                super.mouseXYChange();
                if (!freelook) return;
                float s = mc.gameSettings.mouseSensitivity * 0.6F + 0.2F;
                float m = s * s * s * 8F * 0.15F;
                camYaw += deltaX * m;
                camPitch -= deltaY * m * (mc.gameSettings.invertMouse ? -1 : 1);
                camPitch = Math.max(-90F, Math.min(90F, camPitch));
                deltaX = 0;
                deltaY = 0;
            }
        };
    }

    private void setFreelook(boolean value) {
        if (value == freelook) return;
        freelook = value;
        if (value) {
            camYaw = mc.thePlayer.rotationYaw;
            camPitch = mc.thePlayer.rotationPitch;
            oldView = mc.gameSettings.thirdPersonView;
            mc.gameSettings.thirdPersonView = 1;
        } else {
            mc.gameSettings.thirdPersonView = oldView;
        }
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (mc.thePlayer == null) return;
        if (menuKey.isPressed()) mc.displayGuiScreen(new GuiMenu());
        if (lookKey.isPressed()) setFreelook(!freelook);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;

        if (ON[BRIGHT]) {
            if (!wasBright) oldGamma = Math.min(mc.gameSettings.gammaSetting, 1F);
            mc.gameSettings.gammaSetting = 100F;
        } else if (wasBright || mc.gameSettings.gammaSetting > 1F) {
            mc.gameSettings.gammaSetting = oldGamma;
        }
        wasBright = ON[BRIGHT];

        if (mc.thePlayer == null) {
            setFreelook(false);
            return;
        }
        int key = mc.gameSettings.keyBindSprint.getKeyCode();
        if (ON[SPRINT]) KeyBinding.setKeyBindState(key, true);
        else if (wasSprint) KeyBinding.setKeyBindState(key, false);
        wasSprint = ON[SPRINT];
    }

    @SubscribeEvent
    public void onRender(TickEvent.RenderTickEvent e) {
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (e.phase == TickEvent.Phase.START) {
            if (ON[TIME]) mc.theWorld.setWorldTime(time);
            if (ON[HURT]) {
                hurtTime = mc.thePlayer.hurtTime;
                mc.thePlayer.hurtTime = 0;
                hurtSaved = true;
            }
            if (freelook) {
                yaw = mc.thePlayer.rotationYaw;
                pitch = mc.thePlayer.rotationPitch;
                prevYaw = mc.thePlayer.prevRotationYaw;
                prevPitch = mc.thePlayer.prevRotationPitch;
                applyCamera();
                swapped = true;
            }
        } else {
            if (hurtSaved) {
                mc.thePlayer.hurtTime = hurtTime;
                hurtSaved = false;
            }
            if (swapped) {
                mc.thePlayer.rotationYaw = yaw;
                mc.thePlayer.rotationPitch = pitch;
                mc.thePlayer.prevRotationYaw = prevYaw;
                mc.thePlayer.prevRotationPitch = prevPitch;
                swapped = false;
            }
        }
    }

    private void applyCamera() {
        mc.thePlayer.rotationYaw = mc.thePlayer.prevRotationYaw = camYaw;
        mc.thePlayer.rotationPitch = mc.thePlayer.prevRotationPitch = camPitch;
    }

    // Atualiza a câmera depois que o mouse foi lido, no mesmo quadro
    @SubscribeEvent
    public void onCamera(net.minecraftforge.client.event.EntityViewRenderEvent.CameraSetup e) {
        if (swapped) {
            applyCamera();
            e.yaw = camYaw + 180F;
            e.pitch = camPitch;
        }
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!e.buttonstate) return;
        if (e.button == 0) left.add(System.currentTimeMillis());
        if (e.button == 1) right.add(System.currentTimeMillis());
    }

    private static int cps(List<Long> clicks) {
        long limit = System.currentTimeMillis() - 1000;
        while (!clicks.isEmpty() && clicks.get(0) < limit) clicks.remove(0);
        return clicks.size();
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (mc.gameSettings.showDebugInfo || mc.currentScreen instanceof GuiHud) return;
        NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
        String[] text = {
                "FPS: " + Minecraft.getDebugFPS(),
                "CPS: " + cps(left) + " | " + cps(right),
                "Ping: " + (info == null ? 0 : info.getResponseTime()) + " ms",
                "[Sprint ativado]"
        };
        for (int i = 0; i < POS.length; i++)
            if (ON[i]) mc.fontRendererObj.drawStringWithShadow(text[i], POS[i][0], POS[i][1], 0xFFFFFF);
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (!ON[TNT]) return;
        RenderManager rm = mc.getRenderManager();
        float p = e.partialTicks;
        for (Entity en : mc.theWorld.loadedEntityList) {
            if (!(en instanceof EntityTNTPrimed)) continue;
            String s = String.format("%.1fs", Math.max(0, ((EntityTNTPrimed) en).fuse - p) / 20F);
            GlStateManager.pushMatrix();
            GlStateManager.translate(
                    en.lastTickPosX + (en.posX - en.lastTickPosX) * p - rm.viewerPosX,
                    en.lastTickPosY + (en.posY - en.lastTickPosY) * p - rm.viewerPosY + 1.5,
                    en.lastTickPosZ + (en.posZ - en.lastTickPosZ) * p - rm.viewerPosZ);
            GlStateManager.rotate(-rm.playerViewY, 0, 1, 0);
            GlStateManager.rotate(rm.playerViewX * (mc.gameSettings.thirdPersonView == 2 ? -1 : 1), 1, 0, 0);
            GlStateManager.scale(-0.03F, -0.03F, 0.03F);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            mc.fontRendererObj.drawStringWithShadow(s, -mc.fontRendererObj.getStringWidth(s) / 2F, 0, 0xFF5555);
            GlStateManager.enableDepth();
            GlStateManager.enableLighting();
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.popMatrix();
        }
    }

    @SubscribeEvent
    public void onBlock(DrawBlockHighlightEvent e) {
        if (!ON[BLOCK] || e.target == null || e.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        BlockPos pos = e.target.getBlockPos();
        net.minecraft.block.Block block = mc.theWorld.getBlockState(pos).getBlock();
        block.setBlockBoundsBasedOnState(mc.theWorld, pos);
        Entity v = e.player;
        float p = e.partialTicks;
        double x = v.lastTickPosX + (v.posX - v.lastTickPosX) * p;
        double y = v.lastTickPosY + (v.posY - v.lastTickPosY) * p;
        double z = v.lastTickPosZ + (v.posZ - v.lastTickPosZ) * p;
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GL11.glLineWidth(2F);
        RenderGlobal.drawOutlinedBoundingBox(
                block.getSelectedBoundingBox(mc.theWorld, pos).expand(0.002, 0.002, 0.002).offset(-x, -y, -z),
                255, 60, 60, 255);
        GlStateManager.enableTexture2D();
        GlStateManager.disableBlend();
        e.setCanceled(true);
    }
}
