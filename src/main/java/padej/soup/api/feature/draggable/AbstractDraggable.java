package padej.soup.api.feature.draggable;

import lombok.Getter;
import lombok.Setter;
import padej.soup.api.system.animation.Animation;
import padej.soup.api.system.animation.Direction;
import padej.soup.api.system.animation.implement.DecelerateAnimation;
import padej.soup.base.QuickImports;
import padej.soup.base.QuickLogger;
import padej.soup.base.util.color.ColorUtil;
import padej.soup.base.util.entity.PlayerIntersectionUtil;
import padej.soup.base.util.math.MathUtil;
import padej.soup.base.util.render.Render2DUtil;
import padej.soup.core.Main;
import padej.soup.api.feature.module.Module;
import padej.soup.implement.events.container.SetScreenEvent;
import padej.soup.implement.events.packet.PacketEvent;
import net.minecraft.client.gui.DrawContext;

@Setter
@Getter
public abstract class AbstractDraggable implements Draggable, QuickImports, QuickLogger {
    private String name;
    private int x, y, width, height;
    private boolean dragging, canDrag;
    private int dragX, dragY;

    public AbstractDraggable(String name, int x, int y, int width, int height, boolean canDrag) {
        this.name = name;
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.canDrag = canDrag;
    }

    public final Animation scaleAnimation = new DecelerateAnimation().setValue(1).setMs(200);

    @Override
    public boolean visible() {
        return true;
    }

    @Override
    public void tick() {
    }

    @Override
    public void packet(PacketEvent e) {
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        int windowWidth = window.getScaledWidth();
        int windowHeight = window.getScaledHeight();
        int radius = 3;

        if (dragging) {
            float mouseDragX = mouseX + dragX;
            float mouseDragY = mouseY + dragY;

            this.x = (int) Math.max(0, Math.min(mouseDragX, windowWidth - width));
            this.y = (int) Math.max(0, Math.min(mouseDragY, windowHeight - height));

            for (AbstractDraggable drag : Main.getInstance().getDraggableRepository().draggable()) {
                if (!canDraw(drag)) continue;
                if (!drag.canDrag) continue;
                if (drag == this) continue;

                int x1 = drag.x + drag.width + radius;
                int x2 = drag.x - width - radius;

                int y1 = drag.y + drag.height + radius;
                int y2 = drag.y - height - radius;
                int y3 = drag.y;

                if (Math.abs(x1 - mouseDragX) <= radius) {
                    drawRect(x1 - 1.5F, 0, 1, windowHeight);
                    this.x = x1;
                }

                if (Math.abs(x2 - mouseDragX) <= radius) {
                    drawRect(x2 + width + 1, 0, 1, windowHeight);
                    this.x = x2;
                }

                if (Math.abs(y1 - mouseDragY) <= radius) {
                    drawRect(0, y1 - 1.5F, windowWidth, 1);
                    this.y = y1;
                }

                if (Math.abs(y2 - mouseDragY) <= radius) {
                    drawRect(0, y2 + height + 1, windowWidth, 1);
                    this.y = y2;
                }

                if (Math.abs(y3 - mouseDragY) <= radius) {
                    drawRect(0, y3 - 1.5F, windowWidth, 1);
                    this.y = y3;
                }
            }

            if (Math.abs(mouseDragX - (windowWidth - width) / 2.0f) <= radius) {
                drawRect((float) windowWidth / 2 - 0.5F, 0, 1, windowHeight);
                this.x = (windowWidth - width) / 2;
            }

            if (Math.abs(mouseDragY - (windowHeight - height) / 2.0f) <= radius) {
                drawRect(0, (float) windowHeight / 2 - 0.5F, windowWidth, 1);
                this.y = (windowHeight - height) / 2;
            }
        }
    }

    @Override
    public void setScreen(SetScreenEvent e) {
        if (PlayerIntersectionUtil.isChat(e.getScreen())) {
            dragging = false;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (MathUtil.isHovered(mouseX, mouseY, x, y, width, height) && button == 0 && canDrag) {
            dragging = true;
            dragX = x - (int) mouseX;
            dragY = y - (int) mouseY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (dragging) {
            dragging = false;
            saveDraggablePositions();
            return true;
        }
        return false;
    }

    private void saveDraggablePositions() {
        try {
            Main.getInstance().getConfigManager().scheduleSave();
        } catch (Exception ignored) {
        }
    }

    public abstract void drawDraggable(DrawContext context);

    public void drawRect(float x, float y, float width, float height) {
        Render2DUtil.drawQuad(x, y, width, height, ColorUtil.getText(0.5F));
    }

    public void stopAnimation() {
        scaleAnimation.setDirection(Direction.BACKWARDS);
    }

    public void startAnimation() {
        scaleAnimation.setDirection(Direction.FORWARDS);
    }

    public void validPosition() {
    }

    public boolean canDraw(AbstractDraggable draggable) {
        Module module = Main.getInstance().getModuleProvider().get(draggable.getName());
        return module != null && module.isEnabled() && visible();
    }
}
