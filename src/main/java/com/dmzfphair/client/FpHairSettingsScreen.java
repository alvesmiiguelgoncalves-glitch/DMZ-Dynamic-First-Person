package com.dmzfphair.client;

import com.dmzfphair.FpHairConfig;
import com.dragonminez.client.gui.buttons.AxisSlider;
import com.dragonminez.client.gui.buttons.TexturedTextButton;
import com.dragonminez.client.gui.character.util.ScaledScreen;
import com.dragonminez.client.util.TextUtil;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.function.Consumer;

/**
 * Abinha de ajustes, no mesmo estilo da "Camera sobre o ombro" do DMZ.
 * Enquanto aberta, a camera fica em 1a pessoa para ver a franja ao vivo.
 */
@OnlyIn(Dist.CLIENT)
public class FpHairSettingsScreen extends ScaledScreen {

	private static final ResourceLocation MENU_BIG = new ResourceLocation("dragonminez", "textures/gui/menu/menubig.png");
	private static final ResourceLocation BUTTONS_TEXTURE = new ResourceLocation("dragonminez", "textures/gui/buttons/characterbuttons.png");

	private static final int PANEL_W = 141;
	private static final int PANEL_H = 213;
	private static final int MARGIN = 16;
	private static final int BUTTON_W = 74;
	private static final int SLIDER_W = 111;

	/** Lembra a mecha escolhida enquanto o jogo estiver aberto. */
	private static int selectedStrand = 0;

	private final Screen parent;
	private CameraType previousCameraType;
	private int panelX;
	private int panelY;

	private AxisSlider bobSlider;
	private TexturedTextButton strandButton;
	private AxisSlider sizeSlider;
	private AxisSlider xSlider;
	private AxisSlider ySlider;
	private AxisSlider zSlider;
	private TexturedTextButton resetButton;

	public FpHairSettingsScreen(Screen parent) {
		super(Component.translatable("gui.dmzfphair.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		super.init();

		if (this.minecraft != null && this.previousCameraType == null) {
			this.previousCameraType = this.minecraft.options.getCameraType();
			this.minecraft.options.setCameraType(CameraType.FIRST_PERSON);
		}

		this.panelX = getUiWidth() - PANEL_W - MARGIN;
		this.panelY = (getUiHeight() - PANEL_H) / 2;
		int visibleSlots = FpHairConfig.showTopStrands() ? FpHairConfig.SLOTS : FpHairConfig.FRONT_SLOTS;
		if (selectedStrand >= visibleSlots) selectedStrand = 0;
		int strand = selectedStrand;

		this.bobSlider = slider(0.0f, 100.0f, FpHairConfig.getBobbingPercent(), 1.0f, AxisSlider.Axis.Y,
				v -> FpHairConfig.setBobbingPercent(Math.round(v)));

		this.strandButton = button(strandLabel(), b -> {
			selectedStrand = (selectedStrand + 1) % visibleSlots;
			this.rebuildWidgets();
		});

		this.sizeSlider = slider(FpHairConfig.MIN_SCALE, FpHairConfig.MAX_SCALE, FpHairConfig.getStrandScale(strand), 0.05f,
				AxisSlider.Axis.Y, v -> FpHairConfig.setStrandScale(strand, v));
		this.xSlider = slider(-FpHairConfig.MAX_OFFSET, FpHairConfig.MAX_OFFSET, FpHairConfig.getStrandOffset(strand, 0), 0.1f,
				AxisSlider.Axis.X, v -> FpHairConfig.setStrandOffset(strand, 0, v));
		this.ySlider = slider(-FpHairConfig.MAX_OFFSET, FpHairConfig.MAX_OFFSET, FpHairConfig.getStrandOffset(strand, 1), 0.1f,
				AxisSlider.Axis.Y, v -> FpHairConfig.setStrandOffset(strand, 1, v));
		this.zSlider = slider(-FpHairConfig.MAX_OFFSET, FpHairConfig.MAX_OFFSET, FpHairConfig.getStrandOffset(strand, 2), 0.1f,
				AxisSlider.Axis.Z, v -> FpHairConfig.setStrandOffset(strand, 2, v));

		this.resetButton = button(tr("gui.dmzfphair.reset"), b -> {
			FpHairConfig.resetStrand(selectedStrand);
			this.rebuildWidgets();
		});

		int buttonX = this.panelX + (PANEL_W - BUTTON_W) / 2;
		int sliderX = this.panelX + (PANEL_W - SLIDER_W) / 2;
		place(this.bobSlider, sliderX, this.panelY + 46);
		place(this.strandButton, buttonX, this.panelY + 60);
		place(this.sizeSlider, sliderX, this.panelY + 100);
		place(this.xSlider, sliderX, this.panelY + 126);
		place(this.ySlider, sliderX, this.panelY + 152);
		place(this.zSlider, sliderX, this.panelY + 178);
		place(this.resetButton, buttonX, this.panelY + 191);

		this.addRenderableWidget(this.bobSlider);
		this.addRenderableWidget(this.strandButton);
		this.addRenderableWidget(this.sizeSlider);
		this.addRenderableWidget(this.xSlider);
		this.addRenderableWidget(this.ySlider);
		this.addRenderableWidget(this.zSlider);
		this.addRenderableWidget(this.resetButton);
	}

	private static void place(net.minecraft.client.gui.components.AbstractWidget widget, int x, int y) {
		widget.setX(x);
		widget.setY(y);
	}

	private TexturedTextButton button(Component message, TexturedTextButton.OnPress onPress) {
		return new TexturedTextButton.Builder()
				.position(0, 0)
				.size(BUTTON_W, 20)
				.texture(BUTTONS_TEXTURE)
				.textureCoords(0, 28, 0, 48)
				.textureSize(BUTTON_W, 20)
				.message(message)
				.onPress(onPress)
				.build();
	}

	private AxisSlider slider(float min, float max, float current, float step, AxisSlider.Axis axis, Consumer<Float> onChange) {
		return new AxisSlider(0, 0, SLIDER_W, 10, min, max, current, step, axis, onChange);
	}

	private MutableComponent strandLabel() {
		String suffix = FpHairConfig.isStrandDefault(selectedStrand) ? "" : " *";
		MutableComponent name = selectedStrand < FpHairConfig.FRONT_SLOTS
				? tr("gui.dmzfphair.strand", selectedStrand + 1)
				: tr("gui.dmzfphair.strand_top", selectedStrand - FpHairConfig.FRONT_SLOTS + 1);
		return name.append(suffix);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		beginUiScale(graphics);

		blit(graphics, MENU_BIG, this.panelX, this.panelY, 0, 0, PANEL_W, PANEL_H);
		blit(graphics, MENU_BIG, this.panelX + 17, this.panelY + 10, 142, 22, 107, 21);
		TextUtil.drawCenteredStringWithBorder(graphics, this.font, tr("gui.dmzfphair.title"),
				this.panelX + PANEL_W / 2, this.panelY + 15, 0xFFFFD700);

		label(graphics, "gui.dmzfphair.bobbing_hair", Math.round(this.bobSlider.getValue()) + "%", this.bobSlider.getY());
		label(graphics, "gui.dmzfphair.size", String.format("x%.2f", this.sizeSlider.getValue()), this.sizeSlider.getY());
		label(graphics, "gui.dmzfphair.x", String.format("%.1f px", this.xSlider.getValue()), this.xSlider.getY());
		label(graphics, "gui.dmzfphair.y", String.format("%.1f px", this.ySlider.getValue()), this.ySlider.getY());
		label(graphics, "gui.dmzfphair.z", String.format("%.1f px", this.zSlider.getValue()), this.zSlider.getY());

		super.render(graphics, (int) Math.round(toUiX(mouseX)), (int) Math.round(toUiY(mouseY)), partialTick);
		endUiScale(graphics);
	}

	private void label(GuiGraphics graphics, String key, String value, int sliderY) {
		int sliderX = this.panelX + (PANEL_W - SLIDER_W) / 2;
		TextUtil.drawStringWithBorder(graphics, this.font, tr(key), sliderX, sliderY - 11, 0xFFFFFFFF);
		MutableComponent valueText = txt(value);
		int textW = this.font.width(valueText);
		TextUtil.drawStringWithBorder(graphics, this.font, valueText, sliderX + SLIDER_W - textW, sliderY - 11, 0xFF7CFDD6);
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) this.minecraft.setScreen(this.parent);
	}

	@Override
	public void removed() {
		if (this.minecraft != null && this.previousCameraType != null) {
			this.minecraft.options.setCameraType(this.previousCameraType);
		}
		FpHairConfig.save();
		super.removed();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
