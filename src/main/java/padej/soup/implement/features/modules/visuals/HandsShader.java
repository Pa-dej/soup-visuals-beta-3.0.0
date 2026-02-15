package padej.soup.implement.features.modules.visuals;

import com.mojang.blaze3d.systems.RenderSystem;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.FieldDefaults;
import padej.soup.api.feature.module.Module;
import padej.soup.api.feature.module.ModuleCategory;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.api.feature.module.setting.implement.*;
import padej.soup.base.util.logger.LoggerUtil;
import padej.soup.base.util.other.Instance;
import padej.soup.base.util.render.shader.Shader;
import padej.soup.base.util.render.shader.ShaderHelper;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.SimpleFramebuffer;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.awt.*;

import static org.lwjgl.opengl.GL11C.*;
import static org.lwjgl.opengl.GL13C.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13C.GL_TEXTURE1;
import static org.lwjgl.opengl.GL13C.GL_TEXTURE2;

@Getter
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class HandsShader extends Module {

    public static HandsShader getInstance() {
        return Instance.get(HandsShader.class);
    }

    BooleanSetting dualShaderMode = new BooleanSetting("setting.handsshader.dualshadermode.name", "setting.handsshader.dualshadermode.desc")
            .setValue(true);

    SelectSetting mainShader = new SelectSetting("setting.handsshader.mainshader.name", "setting.handsshader.mainshader.desc")
            .value("None", "Solid", "Chroma", "Balatro", "Smoke", "Stripes", "Glow", "Glass", "Snow").selected("Glass");

    SelectSetting shader1 = new SelectSetting("setting.handsshader.shader1.name", "setting.handsshader.shader1.desc")
            .value("None", "Solid", "Chroma", "Balatro", "Smoke", "Stripes", "Glow", "Glass", "Snow").selected("Glow")
            .visible(dualShaderMode::isValue);

    SelectSetting shader2 = new SelectSetting("setting.handsshader.shader2.name", "setting.handsshader.shader2.desc")
            .value("None", "Solid", "Chroma", "Balatro", "Smoke", "Stripes", "Glow", "Glass", "Snow").selected("Smoke")
            .visible(dualShaderMode::isValue);

    SelectSetting blendMode = new SelectSetting("setting.handsshader.blendmode.name", "setting.handsshader.blendmode.desc")
            .value("Mix", "Add", "Multiply", "Screen", "Overlay", "Difference").selected("Add")
            .visible(dualShaderMode::isValue);

    ValueSetting blendIntensity = new ValueSetting("setting.handsshader.blendintensity.name", "setting.handsshader.blendintensity.desc")
            .setValue(1.0f).range(0.0f, 1.0f)
            .visible(dualShaderMode::isValue);

    ValueSetting shader1Strength = new ValueSetting("setting.handsshader.shader1strength.name", "setting.handsshader.shader1strength.desc")
            .setValue(1.0f).range(0.0f, 1.0f)
            .visible(dualShaderMode::isValue);

    ValueSetting shader2Strength = new ValueSetting("setting.handsshader.shader2strength.name", "setting.handsshader.shader2strength.desc")
            .setValue(1.0f).range(0.0f, 1.0f)
            .visible(dualShaderMode::isValue);

    ColorSetting solidColor1 = new ColorSetting("setting.handsshader.solidcolor1.name", "setting.handsshader.solidcolor1.desc")
            .value(0xFF_e91e63)
            .visible(() -> mainShader.isSelected("Solid") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Solid") || shader2.isSelected("Solid"))));

    ColorSetting solidColor2 = new ColorSetting("setting.handsshader.solidcolor2.name", "setting.handsshader.solidcolor2.desc")
            .value(0xFF_9b59b6)
            .visible(() -> mainShader.isSelected("Solid") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Solid") || shader2.isSelected("Solid"))));

    ValueSetting gradientSpeed = new ValueSetting("setting.handsshader.gradientspeed.name", "setting.handsshader.gradientspeed.desc")
            .setValue(0.5f).range(0.1f, 1.0f)
            .visible(() -> mainShader.isSelected("Solid") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Solid") || shader2.isSelected("Solid"))));

    ValueSetting chromaSpeed = new ValueSetting("setting.handsshader.chromaspeed.name", "setting.handsshader.chromaspeed.desc")
            .setValue(0.3f).range(0.05f, 1.0f)
            .visible(() -> mainShader.isSelected("Chroma") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Chroma") || shader2.isSelected("Chroma"))));

    ValueSetting chromaSaturation = new ValueSetting("setting.handsshader.chromasaturation.name", "setting.handsshader.chromasaturation.desc")
            .setValue(0.5f).range(0.1f, 1.0f)
            .visible(() -> mainShader.isSelected("Chroma") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Chroma") || shader2.isSelected("Chroma"))));

    ValueSetting chromaBrightness = new ValueSetting("setting.handsshader.chromabrightness.name", "setting.handsshader.chromabrightness.desc")
            .setValue(1.0f).range(0.5f, 1.5f)
            .visible(() -> mainShader.isSelected("Chroma") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Chroma") || shader2.isSelected("Chroma"))));

    ValueSetting balatrospeed = new ValueSetting("setting.handsshader.balatrospeed.name", "setting.handsshader.balatrospeed.desc")
            .setValue(0.5f).range(0.1f, 2.0f)
            .visible(() -> mainShader.isSelected("Balatro") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Balatro") || shader2.isSelected("Balatro"))));

    ColorSetting balatroMainColor = new ColorSetting("setting.handsshader.balatromaincolor.name", "setting.handsshader.balatromaincolor.desc")
            .value(0xFF_de443b)
            .visible(() -> mainShader.isSelected("Balatro") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Balatro") || shader2.isSelected("Balatro"))));

    ColorSetting balatroColor2 = new ColorSetting("setting.handsshader.balatrocolor2.name", "setting.handsshader.balatrocolor2.desc")
            .value(0xFF_006bb4)
            .visible(() -> mainShader.isSelected("Balatro") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Balatro") || shader2.isSelected("Balatro"))));

    ColorSetting balatroColor3 = new ColorSetting("setting.handsshader.balatrocolor3.name", "setting.handsshader.balatrocolor3.desc")
            .value(0xFF_162325)
            .visible(() -> mainShader.isSelected("Balatro") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Balatro") || shader2.isSelected("Balatro"))));

    ColorSetting balatroColor4 = new ColorSetting("setting.handsshader.balatrocolor4.name", "setting.handsshader.balatrocolor4.desc")
            .value(0xFF_596600)
            .visible(() -> mainShader.isSelected("Balatro") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Balatro") || shader2.isSelected("Balatro"))));

    ColorSetting smokeColor = new ColorSetting("setting.handsshader.smokecolor.name", "setting.handsshader.smokecolor.desc")
            .value(0xFF_95a5a6)
            .visible(() -> mainShader.isSelected("Smoke") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Smoke") || shader2.isSelected("Smoke"))));

    ValueSetting smokeIntensity = new ValueSetting("setting.handsshader.smokeintensity.name", "setting.handsshader.smokeintensity.desc")
            .setValue(1.0f).range(0.1f, 3.0f)
            .visible(() -> mainShader.isSelected("Smoke") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Smoke") || shader2.isSelected("Smoke"))));

    ValueSetting smokeSpeed = new ValueSetting("setting.handsshader.smokespeed.name", "setting.handsshader.smokespeed.desc")
            .setValue(0.5f).range(0.1f, 2.0f)
            .visible(() -> mainShader.isSelected("Smoke") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Smoke") || shader2.isSelected("Smoke"))));

    ColorSetting stripesColor1 = new ColorSetting("setting.handsshader.stripescolor1.name", "setting.handsshader.stripescolor1.desc")
            .value(0xFF_778889)
            .visible(() -> mainShader.isSelected("Stripes") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Stripes") || shader2.isSelected("Stripes"))));

    ColorSetting stripesColor2 = new ColorSetting("setting.handsshader.stripescolor2.name", "setting.handsshader.stripescolor2.desc")
            .value(0xFF_5a6566)
            .visible(() -> mainShader.isSelected("Stripes") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Stripes") || shader2.isSelected("Stripes"))));

    ValueSetting stripesWidth = new ValueSetting("setting.handsshader.stripeswidth.name", "setting.handsshader.stripeswidth.desc")
            .setValue(0.3f).range(0.05f, 0.5f)
            .visible(() -> mainShader.isSelected("Stripes") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Stripes") || shader2.isSelected("Stripes"))));

    ValueSetting stripesSpeed = new ValueSetting("setting.handsshader.stripesspeed.name", "setting.handsshader.stripesspeed.desc")
            .setValue(0.3f).range(0.1f, 2.0f)
            .visible(() -> mainShader.isSelected("Stripes") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Stripes") || shader2.isSelected("Stripes"))));

    ColorSetting snowColor = new ColorSetting("setting.handsshader.snowcolor.name", "setting.handsshader.snowcolor.desc")
            .value(-1)
            .visible(() -> mainShader.isSelected("Snow") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Snow") || shader2.isSelected("Snow"))));

    ValueSetting snowIntensity = new ValueSetting("setting.handsshader.snowintensity.name", "setting.handsshader.snowintensity.desc")
            .setValue(1.0f).range(0.1f, 3.0f)
            .visible(() -> mainShader.isSelected("Snow") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Snow") || shader2.isSelected("Snow"))));

    ValueSetting snowSpeed = new ValueSetting("setting.handsshader.snowspeed.name", "setting.handsshader.snowspeed.desc")
            .setValue(1.0f).range(0.1f, 2.0f)
            .visible(() -> mainShader.isSelected("Snow") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Snow") || shader2.isSelected("Snow"))));

    BooleanSetting fillGlow = new BooleanSetting("setting.handsshader.fillglow.name", "setting.handsshader.fillglow.desc")
            .setValue(true)
            .visible(() -> mainShader.isSelected("Glow") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glow") || shader2.isSelected("Glow"))));

    ValueSetting glowRadius = new ValueSetting("setting.handsshader.glowradius.name", "setting.handsshader.glowradius.desc")
            .setValue(0.04f).range(0.01f, 0.2f)
            .visible(() -> mainShader.isSelected("Glow") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glow") || shader2.isSelected("Glow"))));

    ValueSetting glowPower = new ValueSetting("setting.handsshader.glowpower.name", "setting.handsshader.glowpower.desc")
            .setValue(0.75f).range(0.1f, 2.0f)
            .visible(() -> mainShader.isSelected("Glow") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glow") || shader2.isSelected("Glow"))));

    ColorSetting glowColor = new ColorSetting("setting.handsshader.glowcolor.name", "setting.handsshader.glowcolor.desc")
            .value(0xFF_3498db)
            .visible(() -> mainShader.isSelected("Glow") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glow") || shader2.isSelected("Glow"))));

    ValueSetting glowDispersion = new ValueSetting("setting.handsshader.glowdispersion.name", "setting.handsshader.glowdispersion.desc")
            .setValue(5.0f).range(1.0f, 10.0f)
            .visible(() -> mainShader.isSelected("Glow") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glow") || shader2.isSelected("Glow"))));

    ValueSetting glassBlurSize = new ValueSetting("setting.handsshader.glassblursize.name", "setting.handsshader.glassblursize.desc")
            .setValue(50).range(5f, 200)
            .visible(() -> mainShader.isSelected("Glass") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));

    ValueSetting glassQuality = new ValueSetting("setting.handsshader.glassquality.name", "setting.handsshader.glassquality.desc")
            .setValue(10.0f).range(3.0f, 20.0f)
            .visible(() -> mainShader.isSelected("Glass") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));

    ValueSetting glassDirection = new ValueSetting("setting.handsshader.glassdirection.name", "setting.handsshader.glassdirection.desc")
            .setValue(10.0f).range(4.0f, 16.0f)
            .visible(() -> mainShader.isSelected("Glass") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));

    ValueSetting glassRefraction = new ValueSetting("setting.handsshader.glassrefraction.name", "setting.handsshader.glassrefraction.desc")
            .setValue(1.0f).range(0.0f, 3.0f)
            .visible(() -> mainShader.isSelected("Glass") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));

    ValueSetting glassBrightness = new ValueSetting("setting.handsshader.glassbrightness.name", "setting.handsshader.glassbrightness.desc")
            .setValue(1.1f).range(0.5f, 2.0f)
            .visible(() -> mainShader.isSelected("Glass") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));

    BooleanSetting glassChromatic = new BooleanSetting("setting.handsshader.glasschromatic.name", "setting.handsshader.glasschromatic.desc")
            .setValue(true)
            .visible(() -> mainShader.isSelected("Glass") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));

    BooleanSetting glassDistortion = new BooleanSetting("setting.handsshader.glassdistortion.name", "setting.handsshader.glassdistortion.desc")
            .setValue(false)
            .visible(() -> mainShader.isSelected("Glass") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));

    BooleanSetting glassHideHand = new BooleanSetting("setting.handsshader.glasshidehand.name", "setting.handsshader.glasshidehand.desc")
            .setValue(true)
            .visible(() -> mainShader.isSelected("Glass") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));

    ValueSetting glassBackgroundBlur = new ValueSetting("setting.handsshader.glassbackgroundblur.name", "setting.handsshader.glassbackgroundblur.desc")
            .setValue(70).range(10, 100)
            .visible(() -> (mainShader.isSelected("Glass") ||
                           (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))))
                           && glassHideHand.isValue());


    public HandsShader() {
        super("module.handsshader.name", ModuleCategory.VISUALS);
        GroupSetting modeGroup = new GroupSetting("group.handsshader.mode.name", "group.handsshader.mode.desc", false)
                .settings(mainShader, dualShaderMode);
        GroupSetting dualModeGroup = new GroupSetting("group.handsshader.dualmode.name", "group.handsshader.dualmode.desc", false)
                .settings(shader1, shader2, blendMode, blendIntensity, shader1Strength, shader2Strength)
                .visible(dualShaderMode::isValue);
        GroupSetting solidGroup = new GroupSetting("group.handsshader.solid.name", "group.handsshader.solid.desc", false)
                .settings(solidColor1, solidColor2, gradientSpeed)
                .visible(() -> mainShader.isSelected("Solid") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Solid") || shader2.isSelected("Solid"))));
        GroupSetting chromaGroup = new GroupSetting("group.handsshader.chroma.name", "group.handsshader.chroma.desc", false)
                .settings(chromaSpeed, chromaSaturation, chromaBrightness)
                .visible(() -> mainShader.isSelected("Chroma") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Chroma") || shader2.isSelected("Chroma"))));
        GroupSetting balatroGroup = new GroupSetting("group.handsshader.balatro.name", "group.handsshader.balatro.desc", false)
                .settings(balatrospeed, balatroMainColor, balatroColor2, balatroColor3, balatroColor4)
                .visible(() -> mainShader.isSelected("Balatro") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Balatro") || shader2.isSelected("Balatro"))));
        GroupSetting smokeGroup = new GroupSetting("group.handsshader.smoke.name", "group.handsshader.smoke.desc", false)
                .settings(smokeColor, smokeIntensity, smokeSpeed)
                .visible(() -> mainShader.isSelected("Smoke") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Smoke") || shader2.isSelected("Smoke"))));
        GroupSetting stripesGroup = new GroupSetting("group.handsshader.stripes.name", "group.handsshader.stripes.desc", false)
                .settings(stripesColor1, stripesColor2, stripesWidth, stripesSpeed)
                .visible(() -> mainShader.isSelected("Stripes") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Stripes") || shader2.isSelected("Stripes"))));
        GroupSetting snowGroup = new GroupSetting("group.handsshader.snow.name", "group.handsshader.snow.desc", false)
                .settings(snowColor, snowIntensity, snowSpeed)
                .visible(() -> mainShader.isSelected("Snow") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Snow") || shader2.isSelected("Snow"))));
        GroupSetting glowGroup = new GroupSetting("group.handsshader.glow.name", "group.handsshader.glow.desc", false)
                .settings(fillGlow, glowRadius, glowPower, glowColor, glowDispersion)
                .visible(() -> mainShader.isSelected("Glow") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Glow") || shader2.isSelected("Glow"))));
        GroupSetting glassHandEffectGroup = new GroupSetting("group.handsshader.glass.handeffect.name", "group.handsshader.glass.handeffect.desc", false)
                .settings(glassBlurSize, glassQuality, glassDirection, glassBrightness)
                .visible(() -> (mainShader.isSelected("Glass") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))))
                               && !glassHideHand.isValue());

        GroupSetting glassBackgroundEffectGroup = new GroupSetting("group.handsshader.glass.backgroundeffect.name", "group.handsshader.glass.backgroundeffect.desc", false)
                .settings(glassBackgroundBlur)
                .visible(() -> (mainShader.isSelected("Glass") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))))
                               && glassHideHand.isValue());

        GroupSetting glassAdvancedGroup = new GroupSetting("group.handsshader.glass.advanced.name", "group.handsshader.glass.advanced.desc", false)
                .settings(glassRefraction, glassChromatic, glassDistortion)
                .visible(() -> mainShader.isSelected("Glass") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));

        GroupSetting glassGroup = new GroupSetting("group.handsshader.glass.name", "group.handsshader.glass.desc", false)
                .settings(glassHideHand, glassHandEffectGroup, glassBackgroundEffectGroup, glassAdvancedGroup)
                .visible(() -> mainShader.isSelected("Glass") ||
                               (dualShaderMode.isValue() && (shader1.isSelected("Glass") || shader2.isSelected("Glass"))));
        setup(modeGroup, dualModeGroup, solidGroup, chromaGroup, balatroGroup, smokeGroup, stripesGroup, snowGroup, glowGroup, glassGroup);
    }

    public void render() {
        if (!ShaderHelper.isInitialized()) return;

        try {
            if (dualShaderMode.isValue()) {
                renderDualShader();
            } else if (!mainShader.isSelected("None")) {
                if (mainShader.isSelected("Solid")) {
                    renderSolid();
                } else if (mainShader.isSelected("Chroma")) {
                    renderChroma();
                } else if (mainShader.isSelected("Balatro")) {
                    renderBalatro();
                } else if (mainShader.isSelected("Smoke")) {
                    renderSmoke();
                } else if (mainShader.isSelected("Stripes")) {
                    renderStripes();
                } else if (mainShader.isSelected("Snow")) {
                    renderSnow();
                } else if (mainShader.isSelected("Glow")) {
                    renderGlow();
                } else if (mainShader.isSelected("Glass")) {
                    renderGlass();
                }
            }
        } catch (Exception e) {
            LoggerUtil.error("Error rendering hand shader: " + e.getMessage());
        }
    }

    private void renderChroma() {
        Framebuffer mainFbo = mc.getFramebuffer();
        Shader chromaShader = ShaderHelper.getChromaShader();
        SimpleFramebuffer copyFbo = ShaderHelper.getCopyFbo();

        if (mainFbo == null || chromaShader == null || copyFbo == null) {
            return;
        }

        copyFbo.clear();
        copyFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        mainFbo.draw(copyFbo.textureWidth, copyFbo.textureHeight);
        copyFbo.copyDepthFrom(mainFbo);

        mainFbo.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(copyFbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(copyFbo.getDepthAttachment());

        chromaShader.bind();
        chromaShader.setUniform1i("ColorTexture", 0);
        chromaShader.setUniform1i("DepthTexture", 1);
        float gameTime = (System.nanoTime() / 1_000_000_000.0f);
        chromaShader.setUniform1f("time", gameTime);
        chromaShader.setUniform1f("chromaSpeed", chromaSpeed.getValue());
        chromaShader.setUniform1f("chromaSaturation", chromaSaturation.getValue());
        chromaShader.setUniform1f("chromaBrightness", chromaBrightness.getValue());

        ShaderHelper.drawFullScreenQuad();
        chromaShader.unbind();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        if (mc.getFramebuffer() != null) {
            mc.getFramebuffer().beginWrite(true);
        }
    }

    private void renderSolid() {
        Framebuffer mainFbo = mc.getFramebuffer();
        Shader solidShader = ShaderHelper.getSolidShader();
        SimpleFramebuffer copyFbo = ShaderHelper.getCopyFbo();

        if (mainFbo == null || solidShader == null || copyFbo == null) {
            return;
        }

        copyFbo.clear();
        copyFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        mainFbo.draw(copyFbo.textureWidth, copyFbo.textureHeight);
        copyFbo.copyDepthFrom(mainFbo);

        mainFbo.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(copyFbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(copyFbo.getDepthAttachment());

        solidShader.bind();
        solidShader.setUniform1i("ColorTexture", 0);
        solidShader.setUniform1i("DepthTexture", 1);
        float gameTime = (System.nanoTime() / 1_000_000_000.0f) * gradientSpeed.getValue();
        solidShader.setUniform1f("time", gameTime);

        Color color1 = new Color(solidColor1.getColor());
        Vector3f customColor1 = new Vector3f(
                color1.getRed() / 255.0f,
                color1.getGreen() / 255.0f,
                color1.getBlue() / 255.0f
        );
        solidShader.setUniform3f("customColor1", customColor1);

        Color color2 = new Color(solidColor2.getColor());
        Vector3f customColor2 = new Vector3f(
                color2.getRed() / 255.0f,
                color2.getGreen() / 255.0f,
                color2.getBlue() / 255.0f
        );
        solidShader.setUniform3f("customColor2", customColor2);

        float maxAlpha = Math.max(solidColor1.getAlpha(), solidColor2.getAlpha());
        solidShader.setUniform1f("effectAlpha", maxAlpha);

        ShaderHelper.drawFullScreenQuad();
        solidShader.unbind();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        if (mc.getFramebuffer() != null) {
            mc.getFramebuffer().beginWrite(true);
        }
    }

    private void renderBalatro() {
        Framebuffer mainFbo = mc.getFramebuffer();
        Shader balatroShader = ShaderHelper.getBalatroShader();
        SimpleFramebuffer copyFbo = ShaderHelper.getCopyFbo();

        if (mainFbo == null || balatroShader == null || copyFbo == null) {
            return;
        }

        copyFbo.clear();
        copyFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        mainFbo.draw(copyFbo.textureWidth, copyFbo.textureHeight);
        copyFbo.copyDepthFrom(mainFbo);

        mainFbo.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(copyFbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(copyFbo.getDepthAttachment());

        balatroShader.bind();
        balatroShader.setUniform1i("ColorTexture", 0);
        balatroShader.setUniform1i("DepthTexture", 1);
        float gameTime = (System.nanoTime() / 1_000_000_000.0f) * balatrospeed.getValue();
        balatroShader.setUniform1f("time", gameTime);

        Vector2f resolution = new Vector2f(
                (float) mc.getWindow().getFramebufferWidth(),
                (float) mc.getWindow().getFramebufferHeight()
        );
        balatroShader.setUniform2f("resolution", resolution);

        Color color1 = new Color(balatroMainColor.getColor());
        balatroShader.setUniform3f("color1", new Vector3f(
                color1.getRed() / 255.0f,
                color1.getGreen() / 255.0f,
                color1.getBlue() / 255.0f
        ));

        Color color2 = new Color(balatroColor2.getColor());
        balatroShader.setUniform3f("color2", new Vector3f(
                color2.getRed() / 255.0f,
                color2.getGreen() / 255.0f,
                color2.getBlue() / 255.0f
        ));

        Color color3 = new Color(balatroColor3.getColor());
        balatroShader.setUniform3f("color3", new Vector3f(
                color3.getRed() / 255.0f,
                color3.getGreen() / 255.0f,
                color3.getBlue() / 255.0f
        ));

        Color color4 = new Color(balatroColor4.getColor());
        balatroShader.setUniform3f("color4", new Vector3f(
                color4.getRed() / 255.0f,
                color4.getGreen() / 255.0f,
                color4.getBlue() / 255.0f
        ));

        ShaderHelper.drawFullScreenQuad();
        balatroShader.unbind();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        if (mc.getFramebuffer() != null) {
            mc.getFramebuffer().beginWrite(true);
        }
    }

    private void renderSmoke() {
        Framebuffer mainFbo = mc.getFramebuffer();
        Shader smokeShader = ShaderHelper.getSmokeShader();
        SimpleFramebuffer copyFbo = ShaderHelper.getCopyFbo();

        if (mainFbo == null || smokeShader == null || copyFbo == null) {
            return;
        }

        copyFbo.clear();
        copyFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        mainFbo.draw(copyFbo.textureWidth, copyFbo.textureHeight);
        copyFbo.copyDepthFrom(mainFbo);

        mainFbo.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(copyFbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(copyFbo.getDepthAttachment());

        smokeShader.bind();
        smokeShader.setUniform1i("ColorTexture", 0);
        smokeShader.setUniform1i("DepthTexture", 1);
        float gameTime = (System.nanoTime() / 1_000_000_000.0f) * smokeSpeed.getValue();
        smokeShader.setUniform1f("time", gameTime);

        Vector2f resolution = new Vector2f(
                (float) mc.getWindow().getFramebufferWidth(),
                (float) mc.getWindow().getFramebufferHeight()
        );
        smokeShader.setUniform2f("resolution", resolution);

        Color color = new Color(smokeColor.getColor());
        smokeShader.setUniform3f("smokeColor", new Vector3f(
                color.getRed() / 255.0f,
                color.getGreen() / 255.0f,
                color.getBlue() / 255.0f
        ));

        smokeShader.setUniform1f("smokeIntensity", smokeIntensity.getValue());

        ShaderHelper.drawFullScreenQuad();
        smokeShader.unbind();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        if (mc.getFramebuffer() != null) {
            mc.getFramebuffer().beginWrite(true);
        }
    }

    private void renderStripes() {
        Framebuffer mainFbo = mc.getFramebuffer();
        Shader stripesShader = ShaderHelper.getStripesShader();
        SimpleFramebuffer copyFbo = ShaderHelper.getCopyFbo();

        if (mainFbo == null || stripesShader == null || copyFbo == null) {
            return;
        }

        copyFbo.clear();
        copyFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        mainFbo.draw(copyFbo.textureWidth, copyFbo.textureHeight);
        copyFbo.copyDepthFrom(mainFbo);

        mainFbo.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(copyFbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(copyFbo.getDepthAttachment());

        stripesShader.bind();
        stripesShader.setUniform1i("ColorTexture", 0);
        stripesShader.setUniform1i("DepthTexture", 1);
        float gameTime = (System.nanoTime() / 1_000_000_000.0f);
        stripesShader.setUniform1f("time", gameTime);

        Vector2f resolution = new Vector2f(
                (float) mc.getWindow().getFramebufferWidth(),
                (float) mc.getWindow().getFramebufferHeight()
        );
        stripesShader.setUniform2f("resolution", resolution);

        Color color1 = new Color(stripesColor1.getColor());
        stripesShader.setUniform3f("stripesColor1", new Vector3f(
                color1.getRed() / 255.0f,
                color1.getGreen() / 255.0f,
                color1.getBlue() / 255.0f
        ));

        Color color2 = new Color(stripesColor2.getColor());
        stripesShader.setUniform3f("stripesColor2", new Vector3f(
                color2.getRed() / 255.0f,
                color2.getGreen() / 255.0f,
                color2.getBlue() / 255.0f
        ));

        stripesShader.setUniform1f("stripesWidth", stripesWidth.getValue());
        stripesShader.setUniform1f("stripesSpeed", stripesSpeed.getValue());

        ShaderHelper.drawFullScreenQuad();
        stripesShader.unbind();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        if (mc.getFramebuffer() != null) {
            mc.getFramebuffer().beginWrite(true);
        }
    }

    private void renderSnow() {
        Framebuffer mainFbo = mc.getFramebuffer();
        Shader snowShader = ShaderHelper.getSnowShader();
        SimpleFramebuffer copyFbo = ShaderHelper.getCopyFbo();

        if (mainFbo == null || snowShader == null || copyFbo == null) {
            return;
        }

        copyFbo.clear();
        copyFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        mainFbo.draw(copyFbo.textureWidth, copyFbo.textureHeight);
        copyFbo.copyDepthFrom(mainFbo);

        mainFbo.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(copyFbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(copyFbo.getDepthAttachment());

        snowShader.bind();
        snowShader.setUniform1i("ColorTexture", 0);
        snowShader.setUniform1i("DepthTexture", 1);
        float gameTime = (System.nanoTime() / 1_000_000_000.0f);
        snowShader.setUniform1f("time", gameTime);

        Vector2f resolution = new Vector2f(
                (float) mc.getWindow().getFramebufferWidth(),
                (float) mc.getWindow().getFramebufferHeight()
        );
        snowShader.setUniform2f("resolution", resolution);

        Color color = new Color(snowColor.getColor());
        snowShader.setUniform3f("snowColor", new Vector3f(
                color.getRed() / 255.0f,
                color.getGreen() / 255.0f,
                color.getBlue() / 255.0f
        ));

        snowShader.setUniform1f("snowIntensity", snowIntensity.getValue());
        snowShader.setUniform1f("snowSpeed", snowSpeed.getValue());

        ShaderHelper.drawFullScreenQuad();
        snowShader.unbind();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        if (mc.getFramebuffer() != null) {
            mc.getFramebuffer().beginWrite(true);
        }
    }

    private void renderGlow() {
        Framebuffer mainFbo = mc.getFramebuffer();
        Shader glowShader = ShaderHelper.getGlowShader();
        SimpleFramebuffer copyFbo = ShaderHelper.getCopyFbo();

        if (mainFbo == null || glowShader == null || copyFbo == null) {
            return;
        }

        copyFbo.clear();
        copyFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        mainFbo.draw(copyFbo.textureWidth, copyFbo.textureHeight);
        copyFbo.copyDepthFrom(mainFbo);

        mainFbo.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(copyFbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(copyFbo.getDepthAttachment());

        glowShader.bind();
        glowShader.setUniform1i("ColorTexture", 0);
        glowShader.setUniform1i("DepthTexture", 1);
        float gameTime = (System.nanoTime() / 1_000_000_000.0f);
        glowShader.setUniform1f("time", gameTime);

        Vector2f resolution = new Vector2f(
                (float) mc.getWindow().getFramebufferWidth(),
                (float) mc.getWindow().getFramebufferHeight()
        );
        glowShader.setUniform2f("resolution", resolution);

        glowShader.setUniformBool("fillGlow", fillGlow.isValue());
        glowShader.setUniform1f("glowRadius", glowRadius.getValue());
        glowShader.setUniform1f("glowPower", glowPower.getValue());
        glowShader.setUniform1f("glowDispersion", glowDispersion.getValue());

        Color glowColorRGB = new Color(glowColor.getColor());
        glowShader.setUniform3f("glowColor", new Vector3f(
                glowColorRGB.getRed() / 255.0f,
                glowColorRGB.getGreen() / 255.0f,
                glowColorRGB.getBlue() / 255.0f
        ));

        ShaderHelper.drawFullScreenQuad();
        glowShader.unbind();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        if (mc.getFramebuffer() != null) {
            mc.getFramebuffer().beginWrite(true);
        }
    }

    private void renderGlass() {
        Framebuffer mainFbo = mc.getFramebuffer();
        Shader glassShader = ShaderHelper.getGlassShader();
        SimpleFramebuffer copyFbo = ShaderHelper.getCopyFbo();

        if (mainFbo == null || glassShader == null || copyFbo == null) {
            return;
        }

        copyFbo.clear();
        copyFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        mainFbo.draw(copyFbo.textureWidth, copyFbo.textureHeight);
        copyFbo.copyDepthFrom(mainFbo);

        mainFbo.beginWrite(true);

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
            GL_ONE, GL_ZERO,
                GL_ONE, GL_ZERO
        );
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(copyFbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(copyFbo.getDepthAttachment());

        glassShader.bind();
        glassShader.setUniform1i("ColorTexture", 0);
        glassShader.setUniform1i("DepthTexture", 1);
        float gameTime = (System.nanoTime() / 1_000_000_000.0f);
        glassShader.setUniform1f("time", gameTime);

        Vector2f resolution = new Vector2f(
                (float) mc.getWindow().getFramebufferWidth(),
                (float) mc.getWindow().getFramebufferHeight()
        );
        glassShader.setUniform2f("resolution", resolution);

        glassShader.setUniform1f("blurSize", glassBlurSize.getValue());
        glassShader.setUniform1f("quality", glassQuality.getValue());
        glassShader.setUniform1f("direction", glassDirection.getValue());
        glassShader.setUniform1f("refraction", glassRefraction.getValue());
        glassShader.setUniform1f("brightness", glassBrightness.getValue());
        glassShader.setUniformBool("enableChromatic", glassChromatic.isValue());
        glassShader.setUniformBool("enableDistortion", glassDistortion.isValue());
        glassShader.setUniformBool("hideHand", glassHideHand.isValue());

        glassShader.setUniform1f("backgroundBlur", glassBackgroundBlur.getValue());

        ShaderHelper.drawFullScreenQuad();
        glassShader.unbind();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        if (mc.getFramebuffer() != null) {
            mc.getFramebuffer().beginWrite(true);
        }
    }

    private void renderDualShader() {
        Framebuffer mainFbo = mc.getFramebuffer();
        SimpleFramebuffer copyFbo = ShaderHelper.getCopyFbo();
        SimpleFramebuffer shader1Fbo = ShaderHelper.getShader1Fbo();
        SimpleFramebuffer shader2Fbo = ShaderHelper.getShader2Fbo();
        Shader blendShader = ShaderHelper.getBlendShader();

        if (mainFbo == null || copyFbo == null || shader1Fbo == null || shader2Fbo == null || blendShader == null) {
            return;
        }

        copyFbo.clear();
        copyFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
        mainFbo.draw(copyFbo.textureWidth, copyFbo.textureHeight);
        copyFbo.copyDepthFrom(mainFbo);

        renderShaderToFramebuffer(shader1.getSelected(), shader1Fbo, copyFbo);

        renderShaderToFramebuffer(shader2.getSelected(), shader2Fbo, copyFbo);

        mainFbo.beginWrite(true);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(shader1Fbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(shader2Fbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE2);
        RenderSystem.bindTexture(copyFbo.getDepthAttachment());

        blendShader.bind();
        blendShader.setUniform1i("Shader1Texture", 0);
        blendShader.setUniform1i("Shader2Texture", 1);
        blendShader.setUniform1i("DepthTexture", 2);

        int blendModeInt = 0;
        if (blendMode.isSelected("Add")) blendModeInt = 1;
        else if (blendMode.isSelected("Multiply")) blendModeInt = 2;
        else if (blendMode.isSelected("Screen")) blendModeInt = 3;
        else if (blendMode.isSelected("Overlay")) blendModeInt = 4;
        else if (blendMode.isSelected("Difference")) blendModeInt = 5;

        blendShader.setUniform1i("blendMode", blendModeInt);
        blendShader.setUniform1f("blendIntensity", blendIntensity.getValue());
        blendShader.setUniform1f("shader1Strength", shader1Strength.getValue());
        blendShader.setUniform1f("shader2Strength", shader2Strength.getValue());

        ShaderHelper.drawFullScreenQuad();
        blendShader.unbind();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();

        if (mc.getFramebuffer() != null) {
            mc.getFramebuffer().beginWrite(true);
        }
    }

    private void renderShaderToFramebuffer(String shaderName, SimpleFramebuffer targetFbo, SimpleFramebuffer sourceFbo) {
        if (shaderName.equals("None")) {
            targetFbo.clear();
            targetFbo.beginWrite(true);
            RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
            RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
            sourceFbo.draw(targetFbo.textureWidth, targetFbo.textureHeight);
            targetFbo.copyDepthFrom(sourceFbo);
            return;
        }

        Shader shader = getShaderByName(shaderName);
        if (shader == null) return;

        targetFbo.clear();
        targetFbo.beginWrite(true);
        RenderSystem.clearColor(0.0f, 0.0f, 0.0f, 0.0f);
        RenderSystem.clear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();

        RenderSystem.activeTexture(GL_TEXTURE0);
        RenderSystem.bindTexture(sourceFbo.getColorAttachment());
        RenderSystem.activeTexture(GL_TEXTURE1);
        RenderSystem.bindTexture(sourceFbo.getDepthAttachment());

        shader.bind();
        shader.setUniform1i("ColorTexture", 0);
        shader.setUniform1i("DepthTexture", 1);

        float gameTime = (System.nanoTime() / 1_000_000_000.0f);
        shader.setUniform1f("time", gameTime);

        setShaderUniforms(shader, shaderName, gameTime);

        ShaderHelper.drawFullScreenQuad();
        shader.unbind();

        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    private Shader getShaderByName(String name) {
        return switch (name) {
            case "Chroma" -> ShaderHelper.getChromaShader();
            case "Solid" -> ShaderHelper.getSolidShader();
            case "Balatro" -> ShaderHelper.getBalatroShader();
            case "Smoke" -> ShaderHelper.getSmokeShader();
            case "Stripes" -> ShaderHelper.getStripesShader();
            case "Snow" -> ShaderHelper.getSnowShader();
            case "Glow" -> ShaderHelper.getGlowShader();
            case "Glass" -> ShaderHelper.getGlassShader();
            default -> null;
        };
    }

    private void setShaderUniforms(Shader shader, String shaderName, float gameTime) {
        Vector2f resolution = new Vector2f(
                (float) mc.getWindow().getFramebufferWidth(),
                (float) mc.getWindow().getFramebufferHeight()
        );

        switch (shaderName) {
            case "Chroma":
                shader.setUniform1f("chromaSpeed", chromaSpeed.getValue());
                shader.setUniform1f("chromaSaturation", chromaSaturation.getValue());
                shader.setUniform1f("chromaBrightness", chromaBrightness.getValue());
                break;

            case "Solid":
                shader.setUniform1f("time", gameTime * gradientSpeed.getValue());
                Color color1 = new Color(solidColor1.getColor());
                shader.setUniform3f("customColor1", new Vector3f(
                        color1.getRed() / 255.0f,
                        color1.getGreen() / 255.0f,
                        color1.getBlue() / 255.0f
                ));
                Color color2 = new Color(solidColor2.getColor());
                shader.setUniform3f("customColor2", new Vector3f(
                        color2.getRed() / 255.0f,
                        color2.getGreen() / 255.0f,
                        color2.getBlue() / 255.0f
                ));
                float maxAlpha = Math.max(solidColor1.getAlpha(), solidColor2.getAlpha());
                shader.setUniform1f("effectAlpha", maxAlpha);
                break;

            case "Balatro":
                shader.setUniform1f("time", gameTime * balatrospeed.getValue());
                shader.setUniform2f("resolution", resolution);
                Color bColor1 = new Color(balatroMainColor.getColor());
                shader.setUniform3f("color1", new Vector3f(
                        bColor1.getRed() / 255.0f,
                        bColor1.getGreen() / 255.0f,
                        bColor1.getBlue() / 255.0f
                ));
                Color bColor2 = new Color(balatroColor2.getColor());
                shader.setUniform3f("color2", new Vector3f(
                        bColor2.getRed() / 255.0f,
                        bColor2.getGreen() / 255.0f,
                        bColor2.getBlue() / 255.0f
                ));
                Color bColor3 = new Color(balatroColor3.getColor());
                shader.setUniform3f("color3", new Vector3f(
                        bColor3.getRed() / 255.0f,
                        bColor3.getGreen() / 255.0f,
                        bColor3.getBlue() / 255.0f
                ));
                Color bColor4 = new Color(balatroColor4.getColor());
                shader.setUniform3f("color4", new Vector3f(
                        bColor4.getRed() / 255.0f,
                        bColor4.getGreen() / 255.0f,
                        bColor4.getBlue() / 255.0f
                ));
                break;

            case "Smoke":
                shader.setUniform1f("time", gameTime * smokeSpeed.getValue());
                shader.setUniform2f("resolution", resolution);
                Color smokeCol = new Color(smokeColor.getColor());
                shader.setUniform3f("smokeColor", new Vector3f(
                        smokeCol.getRed() / 255.0f,
                        smokeCol.getGreen() / 255.0f,
                        smokeCol.getBlue() / 255.0f
                ));
                shader.setUniform1f("smokeIntensity", smokeIntensity.getValue());
                break;

            case "Stripes":
                shader.setUniform2f("resolution", resolution);
                Color stripesCol1 = new Color(stripesColor1.getColor());
                shader.setUniform3f("stripesColor1", new Vector3f(
                        stripesCol1.getRed() / 255.0f,
                        stripesCol1.getGreen() / 255.0f,
                        stripesCol1.getBlue() / 255.0f
                ));
                Color stripesCol2 = new Color(stripesColor2.getColor());
                shader.setUniform3f("stripesColor2", new Vector3f(
                        stripesCol2.getRed() / 255.0f,
                        stripesCol2.getGreen() / 255.0f,
                        stripesCol2.getBlue() / 255.0f
                ));
                shader.setUniform1f("stripesWidth", stripesWidth.getValue());
                shader.setUniform1f("stripesSpeed", stripesSpeed.getValue());
                break;

            case "Snow":
                shader.setUniform2f("resolution", resolution);
                Color snowCol = new Color(snowColor.getColor());
                shader.setUniform3f("snowColor", new Vector3f(
                        snowCol.getRed() / 255.0f,
                        snowCol.getGreen() / 255.0f,
                        snowCol.getBlue() / 255.0f
                ));
                shader.setUniform1f("snowIntensity", snowIntensity.getValue());
                shader.setUniform1f("snowSpeed", snowSpeed.getValue());
                break;

            case "Glow":
                shader.setUniform2f("resolution", resolution);
                shader.setUniformBool("fillGlow", fillGlow.isValue());
                shader.setUniform1f("glowRadius", glowRadius.getValue());
                shader.setUniform1f("glowPower", glowPower.getValue());
                shader.setUniform1f("glowDispersion", glowDispersion.getValue());
                Color glowCol = new Color(glowColor.getColor());
                shader.setUniform3f("glowColor", new Vector3f(
                        glowCol.getRed() / 255.0f,
                        glowCol.getGreen() / 255.0f,
                        glowCol.getBlue() / 255.0f
                ));
                break;

            case "Glass":
                shader.setUniform2f("resolution", resolution);
                shader.setUniform1f("blurSize", glassBlurSize.getValue());
                shader.setUniform1f("quality", glassQuality.getValue());
                shader.setUniform1f("direction", glassDirection.getValue());
                shader.setUniform1f("refraction", glassRefraction.getValue());
                shader.setUniform1f("brightness", glassBrightness.getValue());
                shader.setUniformBool("enableChromatic", glassChromatic.isValue());
                shader.setUniformBool("enableDistortion", glassDistortion.isValue());
                break;
        }
    }

}
