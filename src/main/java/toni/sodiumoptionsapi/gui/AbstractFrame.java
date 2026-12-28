package toni.sodiumoptionsapi.gui;

//? fabric {
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import me.jellysquid.mods.sodium.client.gui.options.control.ControlElement;
import me.jellysquid.mods.sodium.client.gui.widgets.AbstractWidget;
import me.jellysquid.mods.sodium.client.util.Dim2i;
import net.minecraft.client.gui.components.Widget;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import org.jetbrains.annotations.Nullable;
import toni.sodiumoptionsapi.legacy.GuiGraphics;

public abstract class AbstractFrame extends AbstractWidget implements ContainerEventHandler {
    protected Dim2i dim;
    protected final List<AbstractWidget> children = new ArrayList<>();
    protected final List<Widget> drawable = new ArrayList<>();
    protected final List<ControlElement<?>> controlElements = new ArrayList<>();
    protected boolean renderOutline;
    private GuiEventListener focused;
    private boolean dragging;
    private Consumer<GuiEventListener> focusListener;

    public AbstractFrame(Dim2i dim, boolean renderOutline) {
        this.dim = dim;
        this.renderOutline = renderOutline;
    }

    public void buildFrame() {
        for (AbstractWidget element : this.children) {
            if (element instanceof AbstractFrame frame) this.controlElements.addAll(frame.controlElements);
            if (element instanceof ControlElement<?> control) this.controlElements.add(control);
            this.drawable.add(element);
        }
    }

    protected void drawOutline(PoseStack pose) {
        if (this.renderOutline) new GuiGraphics(pose).renderOutline(this.dim.x(), this.dim.y(), this.dim.width(), this.dim.height(), 0xFFAAAAAA);
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float delta) {
        this.drawOutline(pose);
        for (Widget widget : this.drawable) widget.render(pose, mouseX, mouseY, delta);
    }

    public void registerFocusListener(Consumer<GuiEventListener> focusListener) {
        this.focusListener = focusListener;
    }

    @Override
    public boolean isDragging() {
        return this.dragging;
    }

    @Override
    public void setDragging(boolean dragging) {
        this.dragging = dragging;
    }

    @Nullable
    @Override
    public GuiEventListener getFocused() {
        return this.focused;
    }

    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        this.focused = focused;
        if (this.focusListener != null) this.focusListener.accept(focused);
    }

    @Override
    public List<? extends GuiEventListener> children() {
        return this.children;
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.dim.containsCursor(mouseX, mouseY);
    }

    public Dim2i getDimensions() {
        return this.dim;
    }
}
//?}
