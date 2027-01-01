package com.ghostclient.gui;

import com.ghostclient.GhostClient;
import com.ghostclient.compat.AcProfile;
import com.ghostclient.compat.CompatMonitor;
import com.ghostclient.compat.CompatState;
import com.ghostclient.compat.ModuleDiagnostics;
import com.ghostclient.config.ClientSettings;
import com.ghostclient.config.ConfigManager;
import com.ghostclient.config.ProfileManager;
import com.ghostclient.friends.FriendManager;
import com.ghostclient.hud.HudManager;
import com.ghostclient.hud.HudWidget;
import com.ghostclient.keybind.Keybind;
import com.ghostclient.keybind.KeybindManager;
import com.ghostclient.module.Category;
import com.ghostclient.module.Module;
import com.ghostclient.module.ModuleManager;
import com.ghostclient.notify.Notifier;
import com.ghostclient.setting.BoolSetting;
import com.ghostclient.setting.ModeSetting;
import com.ghostclient.setting.NumberSetting;
import com.ghostclient.setting.Setting;
import com.ghostclient.setting.StringSetting;
import com.ghostclient.sound.SoundManager;
import com.ghostclient.widgets.Widget;
import com.ghostclient.widgets.WidgetCanvas;
import com.ghostclient.widgets.WidgetConfig;
import com.ghostclient.widgets.WidgetContext;
import com.ghostclient.widgets.WidgetManager;
import com.ghostclient.widgets.WidgetRenderer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * WR4ITH menu: sidebar navigation, a searchable two-column module list and a detail
 * panel for the selected module, similar to the reference layout.
 */
public final class ClickGui extends Screen {
	private enum Page { CATEGORY, WIDGETS, EDITOR, CONFIGS, FRIENDS, SETTINGS }

	private enum ToggleKey { ANIMATIONS, SOUNDS, NOTIFICATIONS, HUD }

	private enum Action {
		NAV_CATEGORY, NAV_PAGE, SEARCH_FOCUS, SEARCH_CLEAR, SELECT_MODULE, TOGGLE_MODULE, CLOSE_DETAIL,
		KEYBIND, GUI_KEYBIND, RESET_MODULE, SETTING_BOOL, MODE_PREV, MODE_NEXT, SETTING_STRING, SLIDER_START,
		HUD_MOVE, HUD_TOGGLE, HUD_RESET, THEME_SELECT, TOGGLE_QUICK, CLIENT_TOGGLE,
		SOUND_PRESET_PREV, SOUND_PRESET_NEXT, PROFILE_FOCUS, PROFILE_SAVE, PROFILE_LOAD,
		PROFILE_DELETE, FRIEND_FOCUS, FRIEND_ADD, FRIEND_REMOVE,
		W_SELECT, W_TOGGLE, W_DRAG, W_RESIZE, W_SLIDER, W_RESET_ONE, W_RESET_ALL, W_STYLE_PREV, W_STYLE_NEXT,
		W_ACCENT, W_SNAP, W_ANIM, W_PRESET_PREV, W_PRESET_NEXT, W_PRESET_APPLY, W_PRESET_SAVE, W_PRESET_DELETE,
		W_PRESET_FOCUS, COMPAT_PROFILE_PREV, COMPAT_PROFILE_NEXT
	}

	private record WSliderRef(Widget widget, int kind) {
	}

	private record Hit(int x, int y, int w, int h, Action action, Object data) {
		boolean contains(double mouseX, double mouseY) {
			return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
		}
	}

	private static final Object VOLUME_SLIDER = new Object();
	// Virtual preview size and grid of the widget layout, shared with the widget editor logic.
	private static final int VW = 480;
	private static final int VH = 270;
	private static final int W_GRID = 8;
	private static final int W_SCALE = 0;
	private static final int W_OPACITY = 1;
	private static final int W_BACKGROUND = 2;
	private static final int W_POS_X = 3;
	private static final int W_POS_Y = 4;
	private static final int MAX_W = 920;
	private static final int MAX_H = 520;
	private static final int OUTER_PAD = 8;
	private static final int GAP = 8;
	private static final int RADIUS = 10;
	private static final int SEARCH_H = 28;

	private final ModuleManager moduleManager;
	private final KeybindManager keybindManager;
	private final ConfigManager configManager;
	private final ClientSettings clientSettings;
	private final HudManager hudManager;
	private final FriendManager friendManager;
	private final ProfileManager profileManager;
	private final WidgetManager widgetManager;
	private final List<Hit> hits = new ArrayList<>();
	private final Map<Module, Float> toggleAnims = new HashMap<>();

	private Page page = Page.CATEGORY;
	private Category selectedCategory = Category.COMBAT;
	private Module selectedModule;
	private String searchQuery = "";
	private boolean searchFocused;
	private String profileName = "";
	private boolean profileFocused;
	private String profileStatus = "";
	private boolean profileStatusError;
	private long profileStatusUntil;
	private String friendName = "";
	private boolean friendFocused;
	private String friendStatus = "";
	private boolean friendStatusError;
	private long friendStatusUntil;

	private Module captureModule;
	private boolean captureGuiKey;
	private StringSetting editSetting;
	private int dragSliderKind;
	private NumberSetting dragNumberSetting;
	private double dragSliderX1;
	private double dragSliderW;
	private HudWidget dragWidget;
	private double dragOffsetX;
	private double dragOffsetY;

	// Widgets category state.
	private Widget selectedWidget;
	private Widget dragWidgetNew;
	private Widget resizeWidgetNew;
	private WSliderRef widgetSliderDrag;
	private double widgetDragOffsetX;
	private double widgetDragOffsetY;
	private double widgetSliderX1;
	private double widgetSliderW;
	private int wPrevX;
	private int wPrevY;
	private int wPrevW;
	private int wPrevH;
	private float wPrevScale = 1.0F;
	private String widgetPresetInput = "";
	private boolean widgetPresetFocused;
	private int widgetPresetIndex;
	private String widgetStatus = "";
	private boolean widgetStatusError;
	private long widgetStatusUntil;

	private float openAnim;
	private boolean closing;
	private long lastFrameNanos;
	private boolean hitsEnabled;
	private double scroll;
	private double targetScroll;
	private double scrollMax;
	private double detailScroll;
	private double detailTargetScroll;
	private double detailMaxScroll;

	private int winX;
	private int winY;
	private int winW;
	private int winH;
	private int panelY;
	private int panelH;
	private int sideX;
	private int sideW;
	private int centerX;
	private int centerW;
	private int detailX;
	private int detailW;
	private int searchX;
	private int searchY;
	private int searchW;
	private int listX;
	private int listY;
	private int listW;
	private int listH;
	private int previewX;
	private int previewY;
	private int previewW;
	private int previewH;
	private int navFirstY;
	private int navRowH;
	private int navGap;
	private int othersLabelY;
	private int othersFirstY;
	private int quickY;
	private int profileY;
	private boolean showQuick;
	private boolean showProfile;
	private int detailViewY;
	private int detailViewH;

	public ClickGui(Category initialCategory) {
		this();
		if (initialCategory != null) {
			page = Page.CATEGORY;
			selectedCategory = initialCategory;
		}
	}

	public ClickGui() {
		super(Text.literal(GhostClient.MOD_NAME + " " + GhostClient.MOD_VERSION));
		GhostClient ghost = GhostClient.get();
		this.moduleManager = ghost.getModuleManager();
		this.keybindManager = ghost.getKeybindManager();
		this.configManager = ghost.getConfigManager();
		this.clientSettings = ghost.getClientSettings();
		this.hudManager = ghost.getHudManager();
		this.friendManager = ghost.getFriendManager();
		this.profileManager = ghost.getProfileManager();
		this.widgetManager = ghost.getWidgetManager();
		if (widgetManager != null && !widgetManager.getWidgets().isEmpty()) {
			selectedWidget = widgetManager.getWidgets().get(0);
		}
	}

	@Override
	protected void init() {
		winW = Math.min(MAX_W, Math.max(260, this.width - 16));
		winH = Math.min(MAX_H, Math.max(210, this.height - 16));
		winX = (this.width - winW) / 2;
		winY = (this.height - winH) / 2;
		layoutGeometry();
		openAnim = 0.0F;
		closing = false;
		lastFrameNanos = 0L;
		hits.clear();
		hitsEnabled = false;
	}

	private void layoutGeometry() {
		panelY = winY + OUTER_PAD;
		panelH = winH - OUTER_PAD * 2;
		int contentX = winX + OUTER_PAD;
		int contentW = winW - OUTER_PAD * 2;
		int gap = contentW < 520 ? 6 : GAP;
		sideW = contentW < 520 ? 96 : 140;
		int desiredDetail = contentW < 520 ? Math.max(128, contentW / 4) : Math.min(216, Math.max(188, contentW / 4));
		int maxDetail = Math.max(104, contentW - sideW - gap * 2 - 90);
		detailW = Math.min(desiredDetail, maxDetail);
		centerW = contentW - sideW - detailW - gap * 2;
		sideX = contentX;
		centerX = sideX + sideW + gap;
		detailX = centerX + centerW + gap;

		searchX = centerX + 14;
		searchY = panelY + 12;
		searchW = centerW - 28;
		listX = centerX + 14;
		listW = centerW - 28;
		listY = page == Page.CATEGORY ? panelY + 68 : panelY + 56;
		listH = Math.max(20, panelY + panelH - 14 - listY);
		detailViewY = panelY + 44;
		detailViewH = Math.max(20, panelH - 44 - 10);

		boolean compact = panelH < 380;
		navFirstY = panelY + (compact ? 50 : 66);
		navRowH = compact ? 21 : 27;
		navGap = compact ? 2 : 3;
		othersLabelY = navFirstY + (Category.values().length + 1) * (navRowH + navGap) + 8;
		othersFirstY = othersLabelY + 10;
		int navEnd = othersFirstY + 4 * (navRowH + navGap) - navGap;
		profileY = panelY + panelH - 38;
		showProfile = profileY > navEnd + 6;
		quickY = profileY - 64;
		showQuick = showProfile && quickY > navEnd + 6;
	}

	@Override
	public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		context.fill(0, 0, this.width, this.height, GuiTheme.alpha(0xFF04060A, 0.62F * openAnim));
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
		long now = System.nanoTime();
		float dt = lastFrameNanos == 0L ? 0.016F : Math.min(0.05F, (now - lastFrameNanos) / 1_000_000_000.0F);
		lastFrameNanos = now;

		float target = closing ? 0.0F : 1.0F;
		if (clientSettings.isGuiAnimations()) {
			openAnim = GuiTheme.approach(openAnim, target, dt, 14.0F);
			if (Math.abs(openAnim - target) < 0.002F) {
				openAnim = target;
			}
		} else {
			openAnim = target;
		}
		if (closing && openAnim <= 0.002F) {
			closing = false;
			super.close();
			return;
		}
		renderBackground(context, mouseX, mouseY, deltaTicks);
		hits.clear();
		hitsEnabled = !closing && openAnim >= 0.995F;
		float alpha = Math.max(0.0F, Math.min(1.0F, openAnim));
		if (alpha <= 0.001F) {
			return;
		}

		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		float scale = 1.0F - 0.045F * (1.0F - openAnim);
		float offsetY = 10.0F * (1.0F - openAnim);
		float cx = this.width / 2.0F;
		float cy = this.height / 2.0F;
		context.getMatrices().pushMatrix();
		context.getMatrices().translate(cx, cy + offsetY);
		context.getMatrices().scale(scale, scale);
		context.getMatrices().translate(-cx, -cy);

		renderSidebar(context, tr, mouseX, mouseY, alpha);
		renderCenter(context, tr, mouseX, mouseY, dt, alpha);
		renderDetail(context, tr, mouseX, mouseY, dt, alpha);

		context.getMatrices().popMatrix();
	}

	// ------------------------------------------------------------------ sidebar

	private static UiIcons.Icon categoryIcon(Category category) {
		return switch (category) {
			case COMBAT -> UiIcons.Icon.COMBAT;
			case PLAYER -> UiIcons.Icon.PLAYER;
			case RENDER -> UiIcons.Icon.RENDER;
			case MISC -> UiIcons.Icon.MISC;
			case ANARCHY -> UiIcons.Icon.ANARCHY;
			case FUN -> UiIcons.Icon.FUN;
			case MOVEMENT -> UiIcons.Icon.MOVEMENT;
			case BASE_FINDING -> UiIcons.Icon.BASE_FINDING;
		};
	}

	private static UiIcons.Icon pageIcon(Page page) {
		return switch (page) {
			case WIDGETS -> UiIcons.Icon.WIDGETS;
			case EDITOR -> UiIcons.Icon.EDITOR;
			case CONFIGS -> UiIcons.Icon.CONFIGS;
			case FRIENDS -> UiIcons.Icon.FRIENDS;
			case SETTINGS -> UiIcons.Icon.SETTINGS;
			default -> UiIcons.Icon.MISC;
		};
	}

	private static String pageTitle(Page page) {
		return switch (page) {
			case WIDGETS -> "Widgets";
			case EDITOR -> "Editor";
			case CONFIGS -> "Configs";
			case FRIENDS -> "Friends";
			case SETTINGS -> "Settings";
			default -> "Modules";
		};
	}

	private void renderSidebar(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float alpha) {
		GuiTheme.roundedBox(context, sideX, panelY, sideW, panelH, RADIUS,
				GuiTheme.alpha(GuiTheme.SIDEBAR_BG, alpha * 0.96F), GuiTheme.alpha(GuiTheme.PANEL_BORDER, alpha));
		int ix = sideX + 12;
		int top = panelY + 13;
		UiIcons.draw(context, UiIcons.Icon.LOGO, ix, top, GuiTheme.alpha(GuiTheme.ACCENT, alpha));
		if (sideW >= 118) {
			context.drawText(tr, GhostClient.MOD_NAME, ix + 17, top - 1, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
			context.drawText(tr, "version " + GhostClient.MOD_VERSION, ix + 17, top + 9,
					GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
		} else {
			context.drawText(tr, GhostClient.MOD_NAME, ix + 17, top, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		}

		context.drawText(tr, "FEATURES", ix + 2, navFirstY - 11, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha * 0.85F), false);
		Category[] categories = Category.values();
		for (int i = 0; i < categories.length; i++) {
			Category category = categories[i];
			int rowY = navFirstY + i * (navRowH + navGap);
			boolean active = page == Page.CATEGORY && selectedCategory == category;
			boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, sideX + 6, rowY, sideW - 12, navRowH);
			drawNavRow(context, tr, sideX + 6, rowY, sideW - 12, navRowH, category.getDisplayName(),
					String.valueOf(moduleManager.getByCategory(category).size()), categoryIcon(category), active, hovered,
					alpha, mouseX, mouseY, Action.NAV_CATEGORY, category);
		}

		int widgetsY = navFirstY + categories.length * (navRowH + navGap);
		boolean widgetsActive = page == Page.WIDGETS;
		boolean widgetsHovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, sideX + 6, widgetsY, sideW - 12, navRowH);
		drawNavRow(context, tr, sideX + 6, widgetsY, sideW - 12, navRowH, "Widgets",
				String.valueOf(widgetManager.getWidgets().size()), UiIcons.Icon.WIDGETS, widgetsActive, widgetsHovered,
				alpha, mouseX, mouseY, Action.NAV_PAGE, Page.WIDGETS);

		context.drawText(tr, "OTHERS", ix + 2, othersLabelY, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha * 0.85F), false);
		Page[] pages = {Page.EDITOR, Page.CONFIGS, Page.FRIENDS, Page.SETTINGS};
		for (int i = 0; i < pages.length; i++) {
			Page target = pages[i];
			int rowY = othersFirstY + i * (navRowH + navGap);
			boolean active = page == target;
			boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, sideX + 6, rowY, sideW - 12, navRowH);
			drawNavRow(context, tr, sideX + 6, rowY, sideW - 12, navRowH, pageTitle(target), null,
					pageIcon(target), active, hovered, alpha, mouseX, mouseY, Action.NAV_PAGE, target);
		}

		if (showQuick) {
			drawQuickToggle(context, tr, "Animations", clientSettings.isGuiAnimations(), ToggleKey.ANIMATIONS,
					quickY, mouseX, mouseY, alpha);
			drawQuickToggle(context, tr, "Sounds", clientSettings.isSoundsEnabled(), ToggleKey.SOUNDS,
					quickY + 20, mouseX, mouseY, alpha);
			drawQuickToggle(context, tr, "HUD", clientSettings.isHudEnabled(), ToggleKey.HUD,
					quickY + 40, mouseX, mouseY, alpha);
		}

		if (showProfile) {
			String username = MinecraftClient.getInstance().getSession().getUsername();
			if (username == null || username.isEmpty()) {
				username = "Player";
			}
			int avatar = 22;
			int ax = sideX + 12;
			int ay = profileY + 8;
			GuiTheme.roundedBox(context, ax, ay, avatar, avatar, avatar / 2,
					GuiTheme.alpha(GuiTheme.NAV_ACTIVE_BG, alpha * 0.96F), GuiTheme.alpha(GuiTheme.NAV_ACTIVE_BORDER, alpha));
			String initial = username.substring(0, 1).toUpperCase(Locale.ROOT);
			context.drawText(tr, initial, ax + (avatar - tr.getWidth(initial)) / 2, ay + (avatar - tr.fontHeight) / 2,
					GuiTheme.alpha(GuiTheme.ACCENT, alpha), false);
			int tx = ax + avatar + 7;
			int nameMax = Math.max(8, sideX + sideW - 8 - tx);
			context.drawText(tr, trim(tr, username, nameMax), tx, ay - 1, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
			GuiTheme.roundedFill(context, tx, ay + 13, 4, 4, 2, GuiTheme.alpha(GuiTheme.ONLINE, alpha));
			context.drawText(tr, "Online", tx + 7, ay + 11, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
		}
	}

	private void drawNavRow(DrawContext context, TextRenderer tr, int x, int y, int w, int h, String label, String count,
			UiIcons.Icon icon, boolean active, boolean hovered, float alpha, double mouseX, double mouseY,
			Action action, Object data) {
		if (active) {
			GuiTheme.roundedBox(context, x, y, w, h, 7, GuiTheme.alpha(GuiTheme.NAV_ACTIVE_BG, alpha * 0.96F),
					GuiTheme.alpha(GuiTheme.NAV_ACTIVE_BORDER, alpha));
		} else if (hovered) {
			GuiTheme.roundedFill(context, x, y, w, h, 7, GuiTheme.alpha(GuiTheme.CARD_HOVER, alpha * 0.75F));
		}
		int color = active ? GuiTheme.TEXT : GuiTheme.TEXT_DIM;
		UiIcons.draw(context, icon, x + 9, y + (h - 8) / 2, GuiTheme.alpha(active ? GuiTheme.ACCENT : color, alpha));
		int textX = x + 23;
		int countW = count == null ? 0 : tr.getWidth(count) + 4;
		context.drawText(tr, trim(tr, label, Math.max(8, w - 32 - countW)), textX, y + (h - tr.fontHeight) / 2,
				GuiTheme.alpha(color, alpha), false);
		if (count != null) {
			context.drawText(tr, count, x + w - 9 - tr.getWidth(count), y + (h - tr.fontHeight) / 2,
					GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
		}
		if (hitsEnabled) {
			record(x, y, w, h, action, data);
		}
	}

	private void drawQuickToggle(DrawContext context, TextRenderer tr, String label, boolean on, ToggleKey key,
			int y, int mouseX, int mouseY, float alpha) {
		boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, sideX + 6, y - 2, sideW - 12, 19);
		context.drawText(tr, label, sideX + 14, y + 1, GuiTheme.alpha(hovered ? GuiTheme.TEXT : GuiTheme.TEXT_DIM, alpha), false);
		GuiTheme.drawSwitch(context, sideX + sideW - 14 - 24, y + 1, 24, 12, on ? 1.0F : 0.0F, alpha);
		if (hitsEnabled) {
			record(sideX + 6, y - 2, sideW - 12, 19, Action.TOGGLE_QUICK, key);
		}
	}

	// ------------------------------------------------------------------ center panel

	private void renderCenter(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
		GuiTheme.roundedBox(context, centerX, panelY, centerW, panelH, RADIUS,
				GuiTheme.alpha(GuiTheme.PANEL_BG, alpha * 0.96F), GuiTheme.alpha(GuiTheme.PANEL_BORDER, alpha));
		switch (page) {
			case CATEGORY -> renderCategoryCenter(context, tr, mouseX, mouseY, dt, alpha);
			case WIDGETS -> renderWidgetsCenter(context, tr, mouseX, mouseY, dt, alpha);
			case EDITOR -> renderEditorCenter(context, tr, mouseX, mouseY, alpha);
			case CONFIGS -> renderConfigsCenter(context, tr, mouseX, mouseY, dt, alpha);
			case FRIENDS -> renderFriendsCenter(context, tr, mouseX, mouseY, dt, alpha);
			case SETTINGS -> renderSettingsCenter(context, tr, mouseX, mouseY, dt, alpha);
		}
	}

	private List<Module> visibleModules() {
		String query = searchQuery.trim();
		if (!query.isEmpty()) {
			return moduleManager.search(query);
		}
		return moduleManager.getByCategory(selectedCategory);
	}

	private void ensureSelection(List<Module> visible) {
		if (visible.isEmpty()) {
			if (!searchQuery.trim().isEmpty()) {
				selectedModule = null;
			}
			return;
		}
		if (selectedModule == null || !visible.contains(selectedModule)) {
			selectedModule = visible.get(0);
		}
	}

	private void updateCenterScroll(double contentHeight, double viewportHeight, float dt) {
		scrollMax = Math.max(0.0, contentHeight - viewportHeight);
		targetScroll = Math.max(0.0, Math.min(scrollMax, targetScroll));
		scroll += (targetScroll - scroll) * (1.0 - Math.exp(-16.0 * dt));
		if (Math.abs(targetScroll - scroll) < 0.05) {
			scroll = targetScroll;
		}
		scroll = Math.max(0.0, Math.min(scrollMax, scroll));
	}

	private void drawScrollbar(DrawContext context, float alpha) {
		if (scrollMax <= 0.5) {
			return;
		}
		int trackX = centerX + centerW - 8;
		GuiTheme.fill(context, trackX, listY, 2, listH, GuiTheme.alpha(GuiTheme.DIVIDER, alpha));
		double contentHeight = scrollMax + listH;
		float visibleFraction = (float) Math.min(1.0, listH / contentHeight);
		int thumbHeight = Math.max(20, Math.round(listH * visibleFraction));
		int thumbY = listY + (int) Math.round((listH - thumbHeight) * (scroll / scrollMax));
		GuiTheme.fill(context, trackX, thumbY, 2, thumbHeight, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha));
	}

	private void drawPageHeader(DrawContext context, TextRenderer tr, String title, String subtitle, float alpha) {
		context.drawText(tr, title, centerX + 14, panelY + 17, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		if (subtitle != null) {
			context.drawText(tr, trim(tr, subtitle, centerW - 28), centerX + 14, panelY + 32,
					GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
		}
	}

	private void renderCategoryCenter(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
		renderSearchBar(context, tr, mouseX, mouseY, alpha);
		List<Module> visible = visibleModules();
		ensureSelection(visible);

		String heading = searchQuery.trim().isEmpty() ? selectedCategory.getDisplayName() : "Search results";
		String summary = visible.size() + (visible.size() == 1 ? " module" : " modules");
		int headY = listY - 19;
		context.drawText(tr, heading, listX, headY, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		context.drawText(tr, summary, listX + listW - tr.getWidth(summary), headY, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);

		if (visible.isEmpty()) {
			scrollMax = 0;
			targetScroll = 0;
			scroll = 0;
			drawEmptyState(context, tr, "No modules found", "Try a different search.", listY, alpha);
			return;
		}

		int cols = listW >= 330 ? 2 : 1;
		int colGap = 8;
		int cardH = 46;
		int colW = (listW - colGap * (cols - 1)) / cols;
		int rows = (visible.size() + cols - 1) / cols;
		double contentHeight = rows * (cardH + colGap) - colGap;
		updateCenterScroll(contentHeight, listH, dt);

		context.enableScissor(listX, listY, listX + listW, listY + listH);
		for (int i = 0; i < visible.size(); i++) {
			int col = i % cols;
			int row = i / cols;
			int x = listX + col * (colW + colGap);
			int y = listY + row * (cardH + colGap) - (int) Math.round(scroll);
			if (y + cardH < listY || y > listY + listH) {
				continue;
			}
			renderModuleCard(context, tr, visible.get(i), x, y, colW, cardH, mouseX, mouseY, dt, alpha);
		}
		context.disableScissor();
		drawScrollbar(context, alpha);
	}

	private void renderSearchBar(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float alpha) {
		boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, searchX, searchY, searchW, SEARCH_H);
		int bg = GuiTheme.lerp(GuiTheme.SEARCH_BG, GuiTheme.CARD_BG, searchFocused ? 0.6F : (hovered ? 0.25F : 0.0F));
		int border = GuiTheme.lerp(GuiTheme.BORDER, GuiTheme.ACCENT, searchFocused ? 0.8F : (hovered ? 0.3F : 0.0F));
		GuiTheme.roundedBox(context, searchX, searchY, searchW, SEARCH_H, 8,
				GuiTheme.alpha(bg, alpha * 0.96F), GuiTheme.alpha(border, alpha));
		int iconColor = searchFocused ? GuiTheme.ACCENT : GuiTheme.TEXT_MUTED;
		UiIcons.draw(context, UiIcons.Icon.SEARCH, searchX + 10, searchY + (SEARCH_H - 8) / 2, GuiTheme.alpha(iconColor, alpha));

		int textX = searchX + 24;
		int maxTextW = Math.max(10, searchW - 24 - (searchQuery.isEmpty() ? 8 : 26));
		String shown;
		int textColor;
		if (searchQuery.isEmpty()) {
			shown = searchFocused ? "" : "Search modules...";
			textColor = GuiTheme.TEXT_MUTED;
		} else {
			shown = tail(tr, searchQuery, maxTextW);
			textColor = GuiTheme.TEXT;
		}
		context.drawText(tr, shown, textX, searchY + (SEARCH_H - tr.fontHeight) / 2, GuiTheme.alpha(textColor, alpha), false);
		if (searchFocused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
			int caretX = textX + (shown.isEmpty() ? 0 : tr.getWidth(shown)) + 1;
			GuiTheme.fill(context, caretX, searchY + 8, 1, SEARCH_H - 16, GuiTheme.alpha(GuiTheme.ACCENT, alpha));
		}
		if (hitsEnabled) {
			record(searchX, searchY, searchW, SEARCH_H, Action.SEARCH_FOCUS, null);
		}
		if (!searchQuery.isEmpty()) {
			int bx = searchX + searchW - 22;
			int by = searchY + 5;
			boolean clearHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, bx, by, 18, 18);
			UiIcons.draw(context, UiIcons.Icon.CLOSE, bx + 5, by + 5,
					GuiTheme.alpha(clearHover ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha));
			if (hitsEnabled) {
				record(bx, by, 18, 18, Action.SEARCH_CLEAR, null);
			}
		}
	}

	private void renderModuleCard(DrawContext context, TextRenderer tr, Module module, int x, int y, int width, int height,
			int mouseX, int mouseY, float dt, float alpha) {
		boolean selected = module == selectedModule;
		boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, x, y, width, height);
		int bg = selected ? GuiTheme.CARD_HOVER : GuiTheme.lerp(GuiTheme.CARD_BG, GuiTheme.CARD_HOVER, hovered ? 0.5F : 0.0F);
		int border = selected ? GuiTheme.lerp(GuiTheme.BORDER, GuiTheme.ACCENT, 0.7F) : GuiTheme.BORDER;
		GuiTheme.roundedBox(context, x, y, width, height, 8, GuiTheme.alpha(bg, alpha * 0.96F), GuiTheme.alpha(border, alpha));

		int toggleW = width >= 150 ? 28 : 24;
		int toggleH = 14;
		int tx = x + width - 10 - toggleW;
		int ty = y + (height - toggleH) / 2;
		boolean showStar = width >= 150;
		int starX = tx - 6 - 8;
		int rightEdge = showStar ? starX - 6 : tx - 6;
		int textMax = rightEdge - (x + 12);
		if (textMax > 8) {
			context.drawText(tr, trim(tr, module.getName(), textMax), x + 12, y + 9, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
			context.drawText(tr, trim(tr, module.getDescription(), textMax), x + 12, y + 25,
					GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
		}
		if (showStar) {
			UiIcons.draw(context, UiIcons.Icon.STAR, starX, y + (height - 8) / 2,
					GuiTheme.alpha(selected ? GuiTheme.ACCENT : GuiTheme.TEXT_MUTED, alpha));
		}
		float anim = toggleAnims.getOrDefault(module, module.isEnabled() ? 1.0F : 0.0F);
		anim = GuiTheme.approach(anim, module.isEnabled() ? 1.0F : 0.0F, dt, 14.0F);
		if (Math.abs(anim - (module.isEnabled() ? 1.0F : 0.0F)) < 0.004F) {
			anim = module.isEnabled() ? 1.0F : 0.0F;
		}
		toggleAnims.put(module, anim);
		GuiTheme.drawSwitch(context, tx, ty, toggleW, toggleH, anim, alpha);

		recordClipped(x, y, width, height, listX, listY, listX + listW, listY + listH, Action.SELECT_MODULE, module);
		recordClipped(tx - 3, ty - 4, toggleW + 6, toggleH + 8, listX, listY, listX + listW, listY + listH,
				Action.TOGGLE_MODULE, module);
	}

	private void drawEmptyState(DrawContext context, TextRenderer tr, String title, String hint, int top, float alpha) {
		int cx = centerX + centerW / 2;
		context.drawText(tr, title, cx - tr.getWidth(title) / 2, top + 10, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		String shownHint = trim(tr, hint, Math.max(20, listW - 12));
		context.drawText(tr, shownHint, cx - tr.getWidth(shownHint) / 2, top + 24, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
	}

	// ------------------------------------------------------------------ HUD editor page

	private void renderEditorCenter(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float alpha) {
		drawPageHeader(context, tr, "HUD Editor", "Drag widgets in the preview. Positions save automatically.", alpha);
		previewX = listX;
		previewY = listY;
		previewW = listW;
		previewH = listH;
		scrollMax = 0;
		targetScroll = 0;
		scroll = 0;
		GuiTheme.roundedBox(context, previewX, previewY, previewW, previewH, 8,
				GuiTheme.alpha(GuiTheme.PREVIEW_BG, alpha * 0.95F), GuiTheme.alpha(GuiTheme.BORDER, alpha));

		context.enableScissor(previewX + 1, previewY + 1, previewX + previewW - 1, previewY + previewH - 1);
		for (int gx = previewX + 24; gx < previewX + previewW; gx += 24) {
			GuiTheme.fill(context, gx, previewY + 2, 1, previewH - 4, GuiTheme.alpha(GuiTheme.DIVIDER, alpha * 0.35F));
		}
		for (int gy = previewY + 24; gy < previewY + previewH; gy += 24) {
			GuiTheme.fill(context, previewX + 2, gy, previewW - 4, 1, GuiTheme.alpha(GuiTheme.DIVIDER, alpha * 0.35F));
		}
		for (HudWidget widget : hudManager.getWidgets()) {
			String label = HudManager.labelFor(widget.getKind(), MinecraftClient.getInstance());
			int ww = HudManager.widgetWidth(tr, label);
			int wh = HudManager.widgetHeight(tr);
			int px = previewX + HudManager.xFor(widget, ww, previewW);
			int py = previewY + HudManager.yFor(widget, wh, previewH);
			float wa = widget.isEnabled() ? alpha : alpha * 0.4F;
			HudManager.drawWidget(context, tr, widget, label, px, py, wa);
			boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, px, py, ww, wh);
			if (hovered) {
				GuiTheme.outline(context, px - 1, py - 1, ww + 2, wh + 2, GuiTheme.alpha(GuiTheme.ACCENT, alpha * 0.8F));
			}
			recordClipped(px, py, ww, wh, previewX, previewY, previewX + previewW, previewY + previewH,
					Action.HUD_MOVE, widget);
		}
		context.disableScissor();
	}

	// ------------------------------------------------------------------ widgets category

	private void ensureSelectedWidget() {
		List<Widget> widgets = widgetManager.getWidgets();
		if (widgets.isEmpty()) {
			selectedWidget = null;
			return;
		}
		if (selectedWidget == null || !widgets.contains(selectedWidget)) {
			selectedWidget = widgets.get(0);
		}
	}

	private void recordClippedIn(int x, int y, int w, int h, int clipX1, int clipY1, int clipX2, int clipY2,
			Action action, Object data) {
		if (!hitsEnabled || w <= 0 || h <= 0) {
			return;
		}
		int x1 = Math.max(x, clipX1);
		int y1 = Math.max(y, clipY1);
		int x2 = Math.min(x + w, clipX2);
		int y2 = Math.min(y + h, clipY2);
		if (x2 > x1 && y2 > y1) {
			hits.add(new Hit(x1, y1, x2 - x1, y2 - y1, action, data));
		}
	}

	private void renderWidgetsCenter(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
		ensureSelectedWidget();
		WidgetConfig config = widgetManager.getConfig();
		int accent = WidgetRenderer.accent(config.getAccentIndex());
		List<Widget> widgets = widgetManager.getWidgets();

		/** Live HUD preview. Positions use the same normalized layout as the real HUD. */
		previewX = listX;
		previewY = listY;
		previewW = listW;
		previewH = Math.max(64, Math.round(listH * 0.40F));
		GuiTheme.roundedBox(context, previewX, previewY, previewW, previewH, 8,
				GuiTheme.alpha(GuiTheme.PREVIEW_BG, alpha * 0.95F), GuiTheme.alpha(GuiTheme.BORDER, alpha));
		float scale = Math.min((previewW - 8) / (float) VW, (previewH - 8) / (float) VH);
		if (scale > 0.0F) {
			wPrevScale = scale;
			wPrevW = Math.max(1, Math.round(VW * scale));
			wPrevH = Math.max(1, Math.round(VH * scale));
			wPrevX = previewX + (previewW - wPrevW) / 2;
			wPrevY = previewY + (previewH - wPrevH) / 2;
			context.enableScissor(wPrevX, wPrevY, wPrevX + wPrevW, wPrevY + wPrevH);
			GuiTheme.fill(context, wPrevX, wPrevY, wPrevW, wPrevH, GuiTheme.alpha(0xFF0C0E13, alpha));
			int bands = 6;
			int bandH = Math.max(1, Math.round(wPrevH * 0.42F / bands));
			for (int i = 0; i < bands; i++) {
				int color = GuiTheme.lerp(0xFF172030, 0xFF0C0E13, (i + 1) / (float) bands);
				GuiTheme.fill(context, wPrevX, wPrevY + i * bandH, wPrevW, Math.min(wPrevH, (i + 1) * bandH),
						GuiTheme.alpha(color, alpha));
			}
			if (config.isSnapToGrid()) {
				int gridVirtual = W_GRID;
				while (gridVirtual * scale < 5.0F) {
					gridVirtual *= 2;
				}
				int gridColor = GuiTheme.alpha(0xFFFFFFFF, 0.045F * alpha);
				for (int gx = gridVirtual; gx < VW; gx += gridVirtual) {
					int px = wPrevX + Math.round(gx * scale);
					GuiTheme.fill(context, px, wPrevY, 1, wPrevH, gridColor);
				}
				for (int gy = gridVirtual; gy < VH; gy += gridVirtual) {
					int py = wPrevY + Math.round(gy * scale);
					GuiTheme.fill(context, wPrevX, py, wPrevW, 1, gridColor);
				}
			}

			WidgetContext widgetContext = new WidgetContext(MinecraftClient.getInstance(), tr, true, dt,
					config.isAnimations(), accent);
			int selX = 0;
			int selY = 0;
			int selW = 0;
			int selH = 0;
			boolean selectedVisible = false;
			for (Widget widget : widgets) {
				widget.updateAppear(dt, config.isAnimations());
				widget.update(widgetContext);
				if (widget.getWidth() <= 0 || widget.getHeight() <= 0) {
					continue;
				}
				float wScale = widget.getScale();
				double scaledW = widget.getWidth() * wScale;
				double scaledH = widget.getHeight() * wScale;
				double virtualX = Math.round(widget.getX() * Math.max(0.0, VW - scaledW));
				double virtualY = Math.round(widget.getY() * Math.max(0.0, VH - scaledH));
				float fx = wPrevX + (float) (virtualX * scale);
				float fy = wPrevY + (float) (virtualY * scale);
				int bx = Math.round(fx);
				int by = Math.round(fy);
				int bw = Math.max(1, Math.round((float) (scaledW * scale)));
				int bh = Math.max(1, Math.round((float) (scaledH * scale)));
				float wAlpha = widget.isEnabled() ? widget.getOpacity() * widget.getAppear()
						: Math.min(0.34F, widget.getOpacity() * 0.4F);
				context.getMatrices().pushMatrix();
				context.getMatrices().translate(fx, fy);
				context.getMatrices().scale(scale * wScale, scale * wScale);
				widget.draw(new WidgetCanvas(context, tr, config.getStyle(), accent, wAlpha, widget.getBackground()));
				context.getMatrices().popMatrix();
				recordClippedIn(bx, by, bw, bh, wPrevX, wPrevY, wPrevX + wPrevW, wPrevY + wPrevH, Action.W_DRAG, widget);
				if (widget == selectedWidget) {
					selectedVisible = true;
					selX = bx;
					selY = by;
					selW = bw;
					selH = bh;
				}
			}
			if (selectedWidget != null && selectedVisible) {
				int outline = GuiTheme.alpha(accent, 0.9F * alpha);
				GuiTheme.outline(context, selX - 1, selY - 1, selW + 2, selH + 2, outline);
				int hs = 6;
				int hx = selX + selW - hs;
				int hy = selY + selH - hs;
				GuiTheme.roundedFill(context, hx, hy, hs, hs, 1, GuiTheme.alpha(0xFF0C0E12, 0.9F * alpha));
				GuiTheme.roundedFill(context, hx + 1, hy + 1, hs - 2, hs - 2, 1, GuiTheme.alpha(accent, alpha));
				recordClippedIn(selX, selY, selW, selH, wPrevX, wPrevY, wPrevX + wPrevW, wPrevY + wPrevH,
						Action.W_DRAG, selectedWidget);
				recordClippedIn(hx - 3, hy - 3, hs + 6, hs + 6, wPrevX, wPrevY, wPrevX + wPrevW, wPrevY + wPrevH,
						Action.W_RESIZE, selectedWidget);
			}
			context.disableScissor();
		}

		/** Scrollable widget list under the preview: toggle and select. */
		int wlY = previewY + previewH + 6;
		int wlH = Math.max(16, listY + listH - wlY);
		int rowH = 22;
		int rowGap = 3;
		double contentHeight = widgets.isEmpty() ? 0 : widgets.size() * (rowH + rowGap) - rowGap;
		updateCenterScroll(contentHeight, wlH, dt);
		context.enableScissor(listX, wlY, listX + listW, wlY + wlH);
		for (int i = 0; i < widgets.size(); i++) {
			Widget widget = widgets.get(i);
			int y = wlY + i * (rowH + rowGap) - (int) Math.round(scroll);
			if (y + rowH < wlY || y > wlY + wlH) {
				continue;
			}
			boolean selected = widget == selectedWidget;
			boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, listX, y, listW, rowH);
			int bg = selected ? GuiTheme.CARD_HOVER : GuiTheme.lerp(GuiTheme.CARD_BG, GuiTheme.CARD_HOVER, hovered ? 0.4F : 0.0F);
			int border = selected ? GuiTheme.lerp(GuiTheme.BORDER, accent, 0.65F) : GuiTheme.BORDER;
			GuiTheme.roundedBox(context, listX, y, listW, rowH, 6,
					GuiTheme.alpha(bg, alpha * 0.97F), GuiTheme.alpha(border, alpha));
			GuiTheme.drawSwitch(context, listX + 8, y + (rowH - 12) / 2, 24, 12, widget.isEnabled() ? 1.0F : 0.0F, alpha);
			int textMax = listW - 40 - (listW >= 210 ? 56 : 6);
			String name = trim(tr, widget.getName(), textMax);
			context.drawText(tr, name, listX + 38, y + (rowH - tr.fontHeight) / 2,
					GuiTheme.alpha(widget.isEnabled() ? GuiTheme.TEXT : GuiTheme.TEXT_DIM, alpha), false);
			if (listW >= 210) {
				String category = widget.getCategory().getDisplayName();
				context.drawText(tr, category, listX + listW - 8 - tr.getWidth(category), y + (rowH - tr.fontHeight) / 2,
						GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
			}
			recordClippedIn(listX, y, listW, rowH, listX, wlY, listX + listW, wlY + wlH, Action.W_SELECT, widget);
			recordClippedIn(listX + 3, y, 36, rowH, listX, wlY, listX + listW, wlY + wlH, Action.W_TOGGLE, widget);
		}
		context.disableScissor();
		if (scrollMax > 0.5) {
			int trackX = listX + listW + 3;
			GuiTheme.fill(context, trackX, wlY, 2, wlH, GuiTheme.alpha(GuiTheme.DIVIDER, alpha));
			double contentH = scrollMax + wlH;
			float visibleFraction = (float) Math.min(1.0, wlH / contentH);
			int thumbH = Math.max(16, Math.round(wlH * visibleFraction));
			int thumbY = wlY + (int) Math.round((wlH - thumbH) * (scroll / scrollMax));
			GuiTheme.fill(context, trackX, thumbY, 2, thumbH, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha));
		}
	}

	private int drawWidgetSlider(DrawContext context, TextRenderer tr, int ix, int iw, int cy, int offset, String label,
			String valueText, float fraction, int kind, int mouseX, int mouseY, float alpha) {
		int yy = dy(cy, offset);
		context.drawText(tr, label, ix, yy + 4, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		context.drawText(tr, valueText, ix + iw - tr.getWidth(valueText), yy + 4, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		int trackY = yy + 19;
		GuiTheme.roundedFill(context, ix, trackY, iw, 4, 2, GuiTheme.alpha(GuiTheme.SLIDER_BG, alpha));
		float f = Math.max(0.0F, Math.min(1.0F, fraction));
		int fillW = Math.max(0, Math.min(iw, Math.round(iw * f)));
		GuiTheme.roundedFill(context, ix, trackY, fillW, 4, 2, GuiTheme.alpha(GuiTheme.SLIDER_FILL, alpha));
		GuiTheme.roundedFill(context, ix + Math.max(0, Math.min(iw - 6, fillW - 3)), trackY - 3, 6, 10, 3,
				GuiTheme.alpha(GuiTheme.ACCENT, alpha));
		recordDetailHit(ix, trackY - 5, iw, 16, Action.W_SLIDER, new WSliderRef(selectedWidget, kind));
		return cy + 36;
	}

	// ------------------------------------------------------------------ config profiles page

	private void renderConfigsCenter(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
		drawPageHeader(context, tr, "Saved Profiles", "Load or delete a profile. Create one on the right.", alpha);
		List<String> profiles = profileManager.list();
		int rowH = 34;
		int rowGap = 6;
		double contentHeight = profiles.isEmpty() ? 0 : profiles.size() * (rowH + rowGap) - rowGap;
		updateCenterScroll(contentHeight, listH, dt);
		if (profiles.isEmpty()) {
			drawEmptyState(context, tr, "No profiles yet", "Type a name on the right and save your first profile.", listY, alpha);
			return;
		}
		context.enableScissor(listX, listY, listX + listW, listY + listH);
		for (int i = 0; i < profiles.size(); i++) {
			String name = profiles.get(i);
			int y = listY + i * (rowH + rowGap) - (int) Math.round(scroll);
			if (y + rowH < listY || y > listY + listH) {
				continue;
			}
			boolean active = name.equals(profileManager.getActiveProfile());
			boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, listX, y, listW, rowH);
			int bg = active ? GuiTheme.CARD_HOVER : GuiTheme.lerp(GuiTheme.CARD_BG, GuiTheme.CARD_HOVER, hovered ? 0.35F : 0.0F);
			GuiTheme.roundedBox(context, listX, y, listW, rowH, 8, GuiTheme.alpha(bg, alpha * 0.96F),
					GuiTheme.alpha(active ? GuiTheme.lerp(GuiTheme.BORDER, GuiTheme.ACCENT, 0.7F) : GuiTheme.BORDER, alpha));
			int btnH = 20;
			int btnY = y + (rowH - btnH) / 2;
			int deleteW = listW < 240 ? 44 : 50;
			int loadW = 40;
			int deleteX = listX + listW - 10 - deleteW;
			int loadX = deleteX - 6 - loadW;
			int nameMax = loadX - 8 - (listX + 12);
			context.drawText(tr, trim(tr, name, nameMax), listX + 12, y + (rowH - tr.fontHeight) / 2,
					GuiTheme.alpha(active ? GuiTheme.ACCENT : GuiTheme.TEXT, alpha), false);
			boolean loadHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, loadX, btnY, loadW, btnH);
			boolean deleteHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, deleteX, btnY, deleteW, btnH);
			drawSmallButton(context, tr, "Load", loadX, btnY, loadW, btnH, loadHover, false, alpha);
			drawSmallButton(context, tr, "Delete", deleteX, btnY, deleteW, btnH, deleteHover, true, alpha);
			recordClipped(loadX, btnY, loadW, btnH, listX, listY, listX + listW, listY + listH, Action.PROFILE_LOAD, name);
			recordClipped(deleteX, btnY, deleteW, btnH, listX, listY, listX + listW, listY + listH, Action.PROFILE_DELETE, name);
		}
		context.disableScissor();
		drawScrollbar(context, alpha);
	}

	private double renderWidgetsDetail(DrawContext context, TextRenderer tr, int ix, int iw, int offset,
			int mouseX, int mouseY, float alpha) {
		WidgetConfig config = widgetManager.getConfig();
		int accent = WidgetRenderer.accent(config.getAccentIndex());
		Widget widget = selectedWidget;
		int cy = 0;
		if (widget != null) {
			int yy = dy(cy, offset);
			context.drawText(tr, trim(tr, widget.getName(), iw), ix, yy, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
			cy += 13;
			yy = dy(cy, offset);
			String sub = widget.getCategory().getDisplayName() + "  |  " + (widget.isEnabled() ? "Visible" : "Hidden");
			context.drawText(tr, trim(tr, sub, iw), ix, yy, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
			cy += 12;
			cy = drawWrapped(context, tr, widget.getDescription(), ix, cy, iw, GuiTheme.TEXT_MUTED, alpha, offset) + 6;

			yy = dy(cy, offset);
			context.drawText(tr, "Visible", ix, yy + 7, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
			GuiTheme.drawSwitch(context, ix + iw - 28, yy + 6, 28, 14, widget.isEnabled() ? 1.0F : 0.0F, alpha);
			recordDetailHit(ix, yy, iw, 26, Action.W_TOGGLE, widget);
			cy += 28;

			cy = drawWidgetSlider(context, tr, ix, iw, cy, offset, "Scale", formatWidgetScale(widget.getScale()),
					(widget.getScale() - 0.5F) / 2.0F, W_SCALE, mouseX, mouseY, alpha);
			cy = drawWidgetSlider(context, tr, ix, iw, cy, offset, "Opacity", Math.round(widget.getOpacity() * 100.0) + "%",
					(widget.getOpacity() - 0.10F) / 0.90F, W_OPACITY, mouseX, mouseY, alpha);
			cy = drawWidgetSlider(context, tr, ix, iw, cy, offset, "Background", Math.round(widget.getBackground() * 100.0) + "%",
					widget.getBackground(), W_BACKGROUND, mouseX, mouseY, alpha);
			cy = drawWidgetSlider(context, tr, ix, iw, cy, offset, "Position X", Math.round(widget.getX() * 100.0) + "%",
					(float) widget.getX(), W_POS_X, mouseX, mouseY, alpha);
			cy = drawWidgetSlider(context, tr, ix, iw, cy, offset, "Position Y", Math.round(widget.getY() * 100.0) + "%",
					(float) widget.getY(), W_POS_Y, mouseX, mouseY, alpha);

			int gap = 5;
			int bw = (iw - gap) / 2;
			int bh = 20;
			yy = dy(cy, offset);
			boolean hoverOne = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix, yy, bw, bh);
			boolean hoverAll = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix + bw + gap, yy, iw - bw - gap, bh);
			drawSmallButton(context, tr, "Reset", ix, yy, bw, bh, hoverOne, false, alpha);
			drawSmallButton(context, tr, "Reset All", ix + bw + gap, yy, iw - bw - gap, bh, hoverAll, false, alpha);
			recordDetailHit(ix, yy, bw, bh, Action.W_RESET_ONE, null);
			recordDetailHit(ix + bw + gap, yy, iw - bw - gap, bh, Action.W_RESET_ALL, null);
			cy += 26;
		}

		int yy = dy(cy, offset);
		GuiTheme.fill(context, ix, yy, iw, 1, GuiTheme.alpha(GuiTheme.DIVIDER, alpha));
		cy += 9;
		yy = dy(cy, offset);
		context.drawText(tr, "APPEARANCE", ix, yy, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha * 0.85F), false);
		cy += 13;

		// Style cycler.
		yy = dy(cy, offset);
		int boxH = 20;
		int boxW = Math.min(104, Math.max(66, iw / 2 + 8));
		int boxX = ix + iw - boxW;
		context.drawText(tr, "Style", ix, yy + 6, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		GuiTheme.roundedBox(context, boxX, yy, boxW, boxH, 6, GuiTheme.alpha(GuiTheme.KEYBIND_BG, alpha * 0.96F),
				GuiTheme.alpha(GuiTheme.BORDER, alpha));
		boolean prevHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, boxX, yy, 14, boxH);
		boolean nextHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, boxX + boxW - 14, yy, 14, boxH);
		context.drawText(tr, "<", boxX + 4, yy + 6, GuiTheme.alpha(prevHover ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
		context.drawText(tr, ">", boxX + boxW - 9, yy + 6, GuiTheme.alpha(nextHover ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
		String styleName = trim(tr, config.getStyle().getDisplayName(), boxW - 26);
		context.drawText(tr, styleName, boxX + (boxW - tr.getWidth(styleName)) / 2, yy + 6,
				GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		recordDetailHit(boxX, yy, 14, boxH, Action.W_STYLE_PREV, null);
		recordDetailHit(boxX + boxW - 14, yy, 14, boxH, Action.W_STYLE_NEXT, null);
		cy += 26;

		// Accent swatches.
		yy = dy(cy, offset);
		context.drawText(tr, "Accent", ix, yy + 1, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		int swatch = 9;
		int swGap = 4;
		int swatches = WidgetRenderer.ACCENT_NAMES.length;
		int totalSw = swatches * swatch + (swatches - 1) * swGap;
		int swStart = ix + iw - totalSw;
		for (int i = 0; i < swatches; i++) {
			int sx = swStart + i * (swatch + swGap);
			if (i == config.getAccentIndex()) {
				GuiTheme.roundedFill(context, sx - 2, yy - 2, swatch + 4, swatch + 4, 3,
						GuiTheme.alpha(GuiTheme.TEXT, 0.75F * alpha));
			}
			GuiTheme.roundedFill(context, sx, yy, swatch, swatch, 2, GuiTheme.alpha(WidgetRenderer.accent(i), alpha));
			recordDetailHit(sx - 2, yy - 3, swatch + 4, swatch + 6, Action.W_ACCENT, i);
		}
		cy += 19;

		// Snap and animation switches.
		yy = dy(cy, offset);
		context.drawText(tr, "Snap to Grid", ix, yy + 7, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		GuiTheme.drawSwitch(context, ix + iw - 28, yy + 6, 28, 14, config.isSnapToGrid() ? 1.0F : 0.0F, alpha);
		recordDetailHit(ix, yy, iw, 26, Action.W_SNAP, null);
		cy += 27;
		yy = dy(cy, offset);
		context.drawText(tr, "Animations", ix, yy + 7, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		GuiTheme.drawSwitch(context, ix + iw - 28, yy + 6, 28, 14, config.isAnimations() ? 1.0F : 0.0F, alpha);
		recordDetailHit(ix, yy, iw, 26, Action.W_ANIM, null);
		cy += 30;

		yy = dy(cy, offset);
		GuiTheme.fill(context, ix, yy, iw, 1, GuiTheme.alpha(GuiTheme.DIVIDER, alpha));
		cy += 8;
		yy = dy(cy, offset);
		context.drawText(tr, "LAYOUT PRESETS", ix, yy, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha * 0.85F), false);
		cy += 13;

		List<String> presetNames = widgetManager.getPresetNames();
		if (widgetPresetIndex >= presetNames.size()) {
			widgetPresetIndex = 0;
		}
		if (widgetPresetIndex < 0) {
			widgetPresetIndex = Math.max(0, presetNames.size() - 1);
		}
		String presetName = presetNames.isEmpty() ? "-" : presetNames.get(widgetPresetIndex);
		yy = dy(cy, offset);
		int pArrow = 16;
		GuiTheme.roundedBox(context, ix, yy, pArrow, boxH, 6, GuiTheme.alpha(GuiTheme.KEYBIND_BG, alpha * 0.96F),
				GuiTheme.alpha(GuiTheme.BORDER, alpha));
		GuiTheme.roundedBox(context, ix + iw - pArrow, yy, pArrow, boxH, 6, GuiTheme.alpha(GuiTheme.KEYBIND_BG, alpha * 0.96F),
				GuiTheme.alpha(GuiTheme.BORDER, alpha));
		GuiTheme.roundedBox(context, ix + pArrow + 4, yy, Math.max(8, iw - pArrow * 2 - 8), boxH, 6,
				GuiTheme.alpha(GuiTheme.SEARCH_BG, alpha * 0.96F), GuiTheme.alpha(GuiTheme.BORDER, alpha));
		boolean pPrev = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix, yy, pArrow, boxH);
		boolean pNext = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix + iw - pArrow, yy, pArrow, boxH);
		context.drawText(tr, "<", ix + 4, yy + 6, GuiTheme.alpha(pPrev ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
		context.drawText(tr, ">", ix + iw - 9, yy + 6, GuiTheme.alpha(pNext ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
		String presetShown = trim(tr, presetName + (widgetManager.isBuiltinPreset(presetName) ? " (built-in)" : ""),
				iw - pArrow * 2 - 16);
		context.drawText(tr, presetShown, ix + (iw - tr.getWidth(presetShown)) / 2, yy + 6,
				GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		recordDetailHit(ix, yy, pArrow, boxH, Action.W_PRESET_PREV, null);
		recordDetailHit(ix + iw - pArrow, yy, pArrow, boxH, Action.W_PRESET_NEXT, null);
		cy += 26;

		int btnGap = 4;
		int b1 = (iw - btnGap * 2) / 3;
		int b3 = iw - btnGap * 2 - b1 * 2;
		yy = dy(cy, offset);
		boolean applyHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix, yy, b1, boxH);
		boolean saveHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix + b1 + btnGap, yy, b1, boxH);
		boolean deleteHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix + (b1 + btnGap) * 2, yy, b3, boxH);
		drawSmallButton(context, tr, "Apply", ix, yy, b1, boxH, applyHover, false, alpha);
		drawSmallButton(context, tr, "Save", ix + b1 + btnGap, yy, b1, boxH, saveHover, false, alpha);
		drawSmallButton(context, tr, "Delete", ix + (b1 + btnGap) * 2, yy, b3, boxH, deleteHover, true, alpha);
		recordDetailHit(ix, yy, b1, boxH, Action.W_PRESET_APPLY, null);
		recordDetailHit(ix + b1 + btnGap, yy, b1, boxH, Action.W_PRESET_SAVE, null);
		recordDetailHit(ix + (b1 + btnGap) * 2, yy, b3, boxH, Action.W_PRESET_DELETE, null);
		cy += 26;

		yy = dy(cy, offset);
		int inputH = 20;
		GuiTheme.roundedBox(context, ix, yy, iw, inputH, 6,
				GuiTheme.alpha(widgetPresetFocused ? GuiTheme.KEYBIND_ACTIVE : GuiTheme.SEARCH_BG, alpha * 0.96F),
				GuiTheme.alpha(widgetPresetFocused ? GuiTheme.ACCENT : GuiTheme.BORDER, alpha));
		int inputTextY = yy + (inputH - tr.fontHeight) / 2;
		if (widgetPresetInput.isEmpty()) {
			context.drawText(tr, "Preset name", ix + 5, inputTextY, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
		} else {
			String shown = tail(tr, widgetPresetInput, iw - 10);
			context.drawText(tr, shown, ix + 5, inputTextY, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		}
		if (widgetPresetFocused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
			int caretX = ix + 5 + (widgetPresetInput.isEmpty() ? 0 : tr.getWidth(tail(tr, widgetPresetInput, iw - 10))) + 1;
			GuiTheme.fill(context, caretX, yy + 4, 1, inputH - 8, GuiTheme.alpha(GuiTheme.ACCENT, alpha));
		}
		recordDetailHit(ix, yy, iw, inputH, Action.W_PRESET_FOCUS, null);
		cy += 26;

		String live = liveWidgetStatus();
		if (!live.isEmpty()) {
			cy = drawWrapped(context, tr, live, ix, cy, iw, widgetStatusError ? GuiTheme.DANGER : GuiTheme.ONLINE, alpha, offset) + 4;
		}
		cy = drawWrapped(context, tr, "Widgets save to config/ghostclient/widgets.json. The old HUD widgets stay on the Editor page.",
				ix, cy, iw, GuiTheme.TEXT_MUTED, alpha, offset);
		return cy + 6;
	}

	private static String formatWidgetScale(float scale) {
		return String.format(Locale.ROOT, "%.2fx", scale);
	}

	private void setWidgetStatus(String message, boolean error) {
		widgetStatus = message;
		widgetStatusError = error;
		widgetStatusUntil = System.currentTimeMillis() + 4000L;
	}

	private String liveWidgetStatus() {
		if (widgetStatus == null || widgetStatus.isEmpty() || System.currentTimeMillis() >= widgetStatusUntil) {
			return "";
		}
		return widgetStatus;
	}

	private void applyWidgetSlider(WSliderRef ref, double rawFraction) {
		float fraction = (float) Math.max(0.0, Math.min(1.0, rawFraction));
		Widget widget = ref.widget();
		switch (ref.kind()) {
			case W_SCALE -> widget.setScale(0.5F + fraction * 2.0F);
			case W_OPACITY -> widget.setOpacity(0.10F + fraction * 0.90F);
			case W_BACKGROUND -> widget.setBackground(fraction);
			case W_POS_X -> widget.setX(fraction);
			case W_POS_Y -> widget.setY(fraction);
			default -> {
			}
		}
		widgetManager.markDirty();
	}

	private void cycleWidgetPreset(int direction) {
		List<String> names = widgetManager.getPresetNames();
		if (names.isEmpty()) {
			return;
		}
		widgetPresetIndex = Math.floorMod(widgetPresetIndex + direction, names.size());
	}

	private String currentWidgetPresetName() {
		List<String> names = widgetManager.getPresetNames();
		if (names.isEmpty()) {
			return null;
		}
		widgetPresetIndex = Math.max(0, Math.min(names.size() - 1, widgetPresetIndex));
		return names.get(widgetPresetIndex);
	}

	private void saveWidgetPresetFromInput() {
		String name = sanitizeWidgetPresetName(widgetPresetInput);
		if (name.isEmpty()) {
			setWidgetStatus("Enter a preset name first.", true);
			return;
		}
		if (widgetManager.isBuiltinPreset(name)) {
			setWidgetStatus("That name is reserved for a built-in preset.", true);
			return;
		}
		boolean existed = widgetManager.getPreset(name) != null;
		if (widgetManager.saveUserPreset(name)) {
			widgetPresetInput = name;
			widgetPresetFocused = false;
			List<String> names = widgetManager.getPresetNames();
			widgetPresetIndex = Math.max(0, names.indexOf(name));
			setWidgetStatus((existed ? "Updated" : "Saved") + " preset: " + name, false);
		} else {
			setWidgetStatus("Could not save the preset.", true);
		}
	}

	private static String sanitizeWidgetPresetName(String raw) {
		if (raw == null) {
			return "";
		}
		StringBuilder builder = new StringBuilder();
		for (int i = 0; i < raw.length() && builder.length() < 20; i++) {
			char c = raw.charAt(i);
			if (Character.isLetterOrDigit(c) || c == ' ' || c == '_' || c == '-') {
				builder.append(c);
			}
		}
		return builder.toString().trim();
	}

	// ------------------------------------------------------------------ friend manager page

	private void renderFriendsCenter(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
		drawPageHeader(context, tr, "Friends", "Use Player ESP Friend Filter to show, hide or isolate friends.", alpha);
		List<String> friends = friendManager.getFriends();
		int rowH = 32;
		int rowGap = 6;
		double contentHeight = friends.isEmpty() ? 0 : friends.size() * (rowH + rowGap) - rowGap;
		updateCenterScroll(contentHeight, listH, dt);
		if (friends.isEmpty()) {
			drawEmptyState(context, tr, "No friends yet", "Add a player name on the right.", listY, alpha);
			return;
		}
		context.enableScissor(listX, listY, listX + listW, listY + listH);
		for (int i = 0; i < friends.size(); i++) {
			String name = friends.get(i);
			int y = listY + i * (rowH + rowGap) - (int) Math.round(scroll);
			if (y + rowH < listY || y > listY + listH) {
				continue;
			}
			boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, listX, y, listW, rowH);
			int bg = GuiTheme.lerp(GuiTheme.CARD_BG, GuiTheme.CARD_HOVER, hovered ? 0.35F : 0.0F);
			GuiTheme.roundedBox(context, listX, y, listW, rowH, 8, GuiTheme.alpha(bg, alpha * 0.96F), GuiTheme.alpha(GuiTheme.BORDER, alpha));
			int btnH = 20;
			int btnY = y + (rowH - btnH) / 2;
			int removeW = 52;
			int removeX = listX + listW - 10 - removeW;
			int nameMax = removeX - 8 - (listX + 12);
			GuiTheme.roundedFill(context, listX + 12, y + (rowH - 4) / 2, 4, 4, 2, GuiTheme.alpha(GuiTheme.ONLINE, alpha));
			context.drawText(tr, trim(tr, name, nameMax - 9), listX + 21, y + (rowH - tr.fontHeight) / 2,
					GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
			boolean removeHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, removeX, btnY, removeW, btnH);
			drawSmallButton(context, tr, "Remove", removeX, btnY, removeW, btnH, removeHover, true, alpha);
			recordClipped(removeX, btnY, removeW, btnH, listX, listY, listX + listW, listY + listH, Action.FRIEND_REMOVE, name);
		}
		context.disableScissor();
		drawScrollbar(context, alpha);
	}

	// ------------------------------------------------------------------ theme selector page

	private void renderSettingsCenter(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
		drawPageHeader(context, tr, "Theme Selector", "Choose a palette. It applies at once.", alpha);
		GuiTheme.Theme[] themes = GuiTheme.Theme.values();
		int cols = listW >= 360 ? themes.length : 1;
		int gap = 8;
		int cardW = (listW - gap * (cols - 1)) / cols;
		int cardH = 96;
		int rows = (themes.length + cols - 1) / cols;
		int extra = 49;
		double contentHeight = rows * (cardH + gap) + extra;
		updateCenterScroll(contentHeight, listH, dt);

		context.enableScissor(listX, listY, listX + listW, listY + listH);
		for (int i = 0; i < themes.length; i++) {
			GuiTheme.Theme theme = themes[i];
			int col = i % cols;
			int row = i / cols;
			int x = listX + col * (cardW + gap);
			int y = listY + row * (cardH + gap) - (int) Math.round(scroll);
			boolean selected = GuiTheme.getTheme() == theme;
			boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, x, y, cardW, cardH);
			int bg = selected ? GuiTheme.CARD_HOVER : GuiTheme.lerp(GuiTheme.CARD_BG, GuiTheme.CARD_HOVER, hovered ? 0.4F : 0.0F);
			GuiTheme.roundedBox(context, x, y, cardW, cardH, 8, GuiTheme.alpha(bg, alpha * 0.96F),
					GuiTheme.alpha(selected ? GuiTheme.ACCENT : GuiTheme.BORDER, alpha));
			context.drawText(tr, theme.getDisplayName(), x + 10, y + 9, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
			if (selected) {
				String active = "Active";
				context.drawText(tr, active, x + cardW - 10 - tr.getWidth(active), y + 9, GuiTheme.alpha(GuiTheme.ACCENT, alpha), false);
			}
			GuiTheme.Palette p = theme.getPalette();
			int px = x + 10;
			int py = y + 26;
			int pw = cardW - 20;
			int ph = 42;
			if (pw > 8 && ph > 8) {
				GuiTheme.roundedBox(context, px, py, pw, ph, 6, GuiTheme.alpha(p.windowBg(), alpha),
						GuiTheme.alpha(p.border(), alpha));
				int stripW = Math.max(12, pw / 5);
				GuiTheme.fill(context, px + 3, py + 3, stripW, ph - 6, GuiTheme.alpha(p.sidebarBg(), alpha));
				int barX = px + stripW + 6;
				int barW = Math.max(8, pw - stripW - 14);
				GuiTheme.roundedFill(context, barX, py + 7, barW, 9, 2, GuiTheme.alpha(p.cardBg(), alpha));
				GuiTheme.roundedFill(context, barX, py + 20, Math.max(6, barW * 3 / 5), 9, 2, GuiTheme.alpha(p.cardHover(), alpha));
				GuiTheme.roundedFill(context, px + pw - 22, py + 9, 14, 7, 3, GuiTheme.alpha(p.trackOn(), alpha));
				GuiTheme.roundedFill(context, px + pw - 14, py + 10, 5, 5, 2, GuiTheme.alpha(p.knobOn(), alpha));
				GuiTheme.roundedFill(context, px + 5, py + ph - 9, 12, 3, 1, GuiTheme.alpha(p.accent(), alpha));
			}
			context.drawText(tr, trim(tr, theme.getDescription(), cardW - 20), x + 10, y + 76,
					GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
			recordClipped(x, y, cardW, cardH, listX, listY, listX + listW, listY + listH, Action.THEME_SELECT, theme);
		}

		int ny = listY + rows * (cardH + gap) - (int) Math.round(scroll) + 2;
		context.drawText(tr, "NOTIFICATION PREVIEW", listX, ny, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha * 0.85F), false);
		int cardTop = ny + 15;
		GuiTheme.roundedBox(context, listX, cardTop, listW, 32, 8, GuiTheme.alpha(GuiTheme.CARD_BG, alpha * 0.96F),
				GuiTheme.alpha(GuiTheme.BORDER, alpha));
		int textY = cardTop + (32 - tr.fontHeight) / 2;
		if (clientSettings.isNotificationsEnabled()) {
			context.enableScissor(listX + 1, cardTop, listX + listW - 1, cardTop + 32);
			int tx = listX + 12;
			String prefix = "[" + GhostClient.MOD_NAME + "]";
			String on = " Turned on ";
			String module = "Triggerbot";
			context.drawText(tr, prefix, tx, textY, GuiTheme.alpha(Notifier.PREFIX_COLOR, alpha), false);
			tx += tr.getWidth(prefix);
			context.drawText(tr, on, tx, textY, GuiTheme.alpha(Notifier.ON_COLOR, alpha), false);
			tx += tr.getWidth(on);
			context.drawText(tr, module, tx, textY, GuiTheme.alpha(Notifier.MODULE_NAME_COLOR, alpha), false);
			context.disableScissor();
		} else {
			context.drawText(tr, trim(tr, "Notifications are off. Turn them on in Settings.", listW - 24), listX + 12, textY,
					GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha), false);
		}
		context.disableScissor();
		drawScrollbar(context, alpha);
	}

	// ------------------------------------------------------------------ detail panel

	private String detailHeading() {
		if (page == Page.CATEGORY) {
			return selectedModule == null ? "Module Details" : selectedModule.getName();
		}
		return switch (page) {
			case WIDGETS -> "Widgets";
			case EDITOR -> "HUD Editor";
			case CONFIGS -> "Config Profiles";
			case FRIENDS -> "Friend Manager";
			case SETTINGS -> "Settings";
			default -> "Details";
		};
	}

	private void renderDetail(DrawContext context, TextRenderer tr, int mouseX, int mouseY, float dt, float alpha) {
		GuiTheme.roundedBox(context, detailX, panelY, detailW, panelH, RADIUS,
				GuiTheme.alpha(GuiTheme.PANEL_BG, alpha * 0.96F), GuiTheme.alpha(GuiTheme.PANEL_BORDER, alpha));
		int ix = detailX + 14;
		int iw = detailW - 28;
		boolean showClose = page == Page.CATEGORY && selectedModule != null;
		int titleY = panelY + 17;
		String title = trim(tr, detailHeading(), Math.max(10, iw - (showClose ? 16 : 0)));
		context.drawText(tr, title, ix, titleY, GuiTheme.alpha(GuiTheme.ACCENT, alpha), false);
		if (showClose) {
			int bx = detailX + detailW - 14 - 10;
			boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, bx - 2, titleY - 3, 14, 14);
			UiIcons.draw(context, UiIcons.Icon.CLOSE, bx, titleY, GuiTheme.alpha(hovered ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha));
			record(bx - 2, titleY - 3, 14, 14, Action.CLOSE_DETAIL, null);
		}

		int offset = (int) Math.round(detailScroll);
		context.enableScissor(detailX + 2, detailViewY, detailX + detailW - 2, detailViewY + detailViewH);
		double contentHeight = switch (page) {
			case CATEGORY -> renderModuleDetail(context, tr, ix, iw, offset, mouseX, mouseY, alpha);
			case WIDGETS -> renderWidgetsDetail(context, tr, ix, iw, offset, mouseX, mouseY, alpha);
			case EDITOR -> renderEditorDetail(context, tr, ix, iw, offset, mouseX, mouseY, alpha);
			case CONFIGS -> renderConfigsDetail(context, tr, ix, iw, offset, mouseX, mouseY, alpha);
			case FRIENDS -> renderFriendsDetail(context, tr, ix, iw, offset, mouseX, mouseY, alpha);
			case SETTINGS -> renderSettingsDetail(context, tr, ix, iw, offset, mouseX, mouseY, alpha);
		};
		context.disableScissor();

		detailMaxScroll = Math.max(0.0, contentHeight - detailViewH);
		detailTargetScroll = Math.max(0.0, Math.min(detailMaxScroll, detailTargetScroll));
		if (!closing) {
			detailScroll += (detailTargetScroll - detailScroll) * (1.0 - Math.exp(-16.0 * dt));
			if (Math.abs(detailTargetScroll - detailScroll) < 0.05) {
				detailScroll = detailTargetScroll;
			}
			detailScroll = Math.max(0.0, Math.min(detailMaxScroll, detailScroll));
		}
	}

	private int dy(int localY, int offset) {
		return detailViewY + localY - offset;
	}

	private int drawWrapped(DrawContext context, TextRenderer tr, String text, int x, int localY, int maxWidth,
			int color, float alpha, int offset) {
		int y = localY;
		for (String line : wrap(tr, text, maxWidth)) {
			context.drawText(tr, line, x, dy(y, offset), GuiTheme.alpha(color, alpha), false);
			y += 11;
		}
		return y;
	}

	private double renderModuleDetail(DrawContext context, TextRenderer tr, int ix, int iw, int offset,
			int mouseX, int mouseY, float alpha) {
		Module module = selectedModule;
		if (module == null) {
			return drawWrapped(context, tr, "Select a module to view its settings and keybind.", ix, 0, iw,
					GuiTheme.TEXT_MUTED, alpha, offset) + 6;
		}
		int cy = 0;
		int yy = dy(cy, offset);
		context.drawText(tr, "Enabled", ix, yy + 4, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		GuiTheme.drawSwitch(context, ix + iw - 28, yy + 2, 28, 14, module.isEnabled() ? 1.0F : 0.0F, alpha);
		recordDetailHit(ix, yy, iw, 20, Action.TOGGLE_MODULE, module);
		cy += 25;

		cy = drawWrapped(context, tr, module.getDescription(), ix, cy, iw, GuiTheme.TEXT_MUTED, alpha, offset);
		cy += 6;
		yy = dy(cy, offset);
		GuiTheme.fill(context, ix, yy, iw, 1, GuiTheme.alpha(GuiTheme.DIVIDER, alpha));
		cy += 10;

		for (Setting<?> setting : module.getSettings()) {
			if (setting instanceof BoolSetting bool) {
				yy = dy(cy, offset);
				context.drawText(tr, trim(tr, bool.getName(), iw - 36), ix, yy + 8, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
				GuiTheme.drawSwitch(context, ix + iw - 28, yy + 6, 28, 14, bool.getValue() ? 1.0F : 0.0F, alpha);
				recordDetailHit(ix, yy, iw, 26, Action.SETTING_BOOL, bool);
				cy += 26;
			} else if (setting instanceof NumberSetting number) {
				yy = dy(cy, offset);
				context.drawText(tr, trim(tr, number.getName(), iw - 38), ix, yy + 4, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
				String value = number.displayValue();
				context.drawText(tr, value, ix + iw - tr.getWidth(value), yy + 4, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
				int trackY = yy + 19;
				GuiTheme.roundedFill(context, ix, trackY, iw, 4, 2, GuiTheme.alpha(GuiTheme.SLIDER_BG, alpha));
				int fillWidth = Math.max(0, Math.min(iw, Math.round(iw * number.getFraction())));
				GuiTheme.roundedFill(context, ix, trackY, fillWidth, 4, 2, GuiTheme.alpha(GuiTheme.SLIDER_FILL, alpha));
				GuiTheme.roundedFill(context, ix + Math.max(0, Math.min(iw - 6, fillWidth - 3)), trackY - 3, 6, 10, 3,
						GuiTheme.alpha(GuiTheme.ACCENT, alpha));
				recordDetailHit(ix, trackY - 5, iw, 16, Action.SLIDER_START, number);
				cy += 36;
			} else if (setting instanceof ModeSetting mode) {
				yy = dy(cy, offset);
				String value = mode.getValue();
				boolean narrow = iw < 150;
				int valueY = narrow ? yy + 14 : yy + 8;
				int rightArrowX = ix + iw - 5;
				int valueX = rightArrowX - 7 - tr.getWidth(value);
				int leftArrowX = valueX - 11;
				context.drawText(tr, trim(tr, mode.getName(), narrow ? iw : Math.max(8, leftArrowX - 6 - ix)), ix,
						narrow ? yy : yy + 8, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
				boolean leftHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, leftArrowX - 4, valueY - 5, 14, 18);
				boolean rightHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, rightArrowX - 4, valueY - 5, 14, 18);
				context.drawText(tr, "<", leftArrowX, valueY, GuiTheme.alpha(leftHover ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
				context.drawText(tr, value, valueX, valueY, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
				context.drawText(tr, ">", rightArrowX, valueY, GuiTheme.alpha(rightHover ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
				recordDetailHit(leftArrowX - 4, valueY - 5, 14, 18, Action.MODE_PREV, mode);
				recordDetailHit(rightArrowX - 4, valueY - 5, 14, 18, Action.MODE_NEXT, mode);
				cy += narrow ? 29 : 26;
			} else if (setting instanceof StringSetting string) {
				yy = dy(cy, offset);
				boolean narrow = iw < 145;
				int boxW;
				int boxX;
				int boxY;
				if (narrow) {
					context.drawText(tr, trim(tr, string.getName(), iw), ix, yy + 2, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
					boxW = iw;
					boxX = ix;
					boxY = yy + 15;
					cy += 43;
				} else {
					boxW = Math.min(96, Math.max(56, iw / 2 + 6));
					boxX = ix + iw - boxW;
					boxY = yy + 2;
					context.drawText(tr, trim(tr, string.getName(), Math.max(8, boxX - 8 - ix)), ix, yy + 8,
							GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
					cy += 30;
				}
				boolean editing = editSetting == string;
				int boxH = 20;
				GuiTheme.roundedBox(context, boxX, boxY, boxW, boxH, 6,
						GuiTheme.alpha(editing ? GuiTheme.KEYBIND_ACTIVE : GuiTheme.KEYBIND_BG, alpha * 0.96F),
						GuiTheme.alpha(editing ? GuiTheme.ACCENT : GuiTheme.BORDER, alpha));
				String value = string.getValue();
				String shown = editing ? value + "_" : (value.isEmpty() ? "(empty)" : value);
				shown = tail(tr, shown, boxW - 10);
				int color = editing ? GuiTheme.TEXT : (value.isEmpty() ? GuiTheme.TEXT_MUTED : GuiTheme.TEXT_DIM);
				context.drawText(tr, shown, boxX + 5, boxY + (boxH - tr.fontHeight) / 2, GuiTheme.alpha(color, alpha), false);
				recordDetailHit(boxX, boxY, boxW, boxH, Action.SETTING_STRING, string);
			}
		}

		cy += 6;
		yy = dy(cy, offset);
		context.drawText(tr, "KEYBIND", ix, yy, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha * 0.85F), false);
		cy += 13;
		yy = dy(cy, offset);
		context.drawText(tr, "Keybind", ix, yy + 6, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		String keyLabel = captureModule == module ? "Press a key..." : module.getKeybind().getName();
		int pillW = Math.min(iw, Math.max(60, tr.getWidth(keyLabel) + 20));
		int pillX = ix + iw - pillW;
		int pillH = 20;
		boolean pillHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, pillX, yy, pillW, pillH);
		GuiTheme.roundedBox(context, pillX, yy, pillW, pillH, 6,
				GuiTheme.alpha(captureModule == module ? GuiTheme.KEYBIND_ACTIVE : (pillHover ? GuiTheme.KEYBIND_HOVER : GuiTheme.KEYBIND_BG), alpha * 0.96F),
				GuiTheme.alpha(captureModule == module ? GuiTheme.ACCENT : GuiTheme.BORDER, alpha));
		String shownKey = trim(tr, keyLabel, pillW - 10);
		context.drawText(tr, shownKey, pillX + (pillW - tr.getWidth(shownKey)) / 2, yy + (pillH - tr.fontHeight) / 2,
				GuiTheme.alpha(captureModule == module ? GuiTheme.ACCENT : GuiTheme.TEXT, alpha), false);
		recordDetailHit(pillX, yy, pillW, pillH, Action.KEYBIND, module);
		cy += 28;

		if (!module.getSettings().isEmpty()) {
			cy += 4;
			yy = dy(cy, offset);
			boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix, yy, iw, 24);
			GuiTheme.roundedBox(context, ix, yy, iw, 24, 7,
					GuiTheme.alpha(hovered ? GuiTheme.KEYBIND_HOVER : GuiTheme.KEYBIND_BG, alpha * 0.96F),
					GuiTheme.alpha(hovered ? GuiTheme.lerp(GuiTheme.BORDER, GuiTheme.ACCENT, 0.4F) : GuiTheme.BORDER, alpha));
			String label = "Reset module settings";
			context.drawText(tr, label, ix + (iw - tr.getWidth(label)) / 2, yy + (24 - tr.fontHeight) / 2,
					GuiTheme.alpha(hovered ? GuiTheme.TEXT : GuiTheme.TEXT_DIM, alpha), false);
			recordDetailHit(ix, yy, iw, 24, Action.RESET_MODULE, module);
			cy += 24;
		}
		return cy + 6;
	}

	private double renderEditorDetail(DrawContext context, TextRenderer tr, int ix, int iw, int offset,
			int mouseX, int mouseY, float alpha) {
		int cy = drawWrapped(context, tr, "Drag widgets in the preview. Turn them on or off here.", ix, 0, iw,
				GuiTheme.TEXT_MUTED, alpha, offset) + 8;
		for (HudWidget widget : hudManager.getWidgets()) {
			int yy = dy(cy, offset);
			context.drawText(tr, trim(tr, widget.getKind().getDisplayName(), iw - 36), ix, yy + 8,
					GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
			GuiTheme.drawSwitch(context, ix + iw - 28, yy + 6, 28, 14, widget.isEnabled() ? 1.0F : 0.0F, alpha);
			recordDetailHit(ix, yy, iw, 26, Action.HUD_TOGGLE, widget);
			cy += 26;
		}
		cy += 8;
		int yy = dy(cy, offset);
		boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix, yy, iw, 24);
		drawSecondaryButton(context, tr, "Reset HUD layout", ix, yy, iw, 24, hovered, alpha);
		recordDetailHit(ix, yy, iw, 24, Action.HUD_RESET, null);
		return cy + 24 + 6;
	}

	private double renderConfigsDetail(DrawContext context, TextRenderer tr, int ix, int iw, int offset,
			int mouseX, int mouseY, float alpha) {
		int cy = drawWrapped(context, tr, "Save modules, keybinds, theme, HUD and friends as a profile.", ix, 0, iw,
				GuiTheme.TEXT_MUTED, alpha, offset) + 8;
		int yy = dy(cy, offset);
		context.drawText(tr, "PROFILE NAME", ix, yy, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha * 0.85F), false);
		cy += 12;
		yy = dy(cy, offset);
		drawInput(context, tr, ix, yy, iw, 24, profileFocused, profileName, "e.g. PvP", mouseX, mouseY, alpha);
		recordDetailHit(ix, yy, iw, 24, Action.PROFILE_FOCUS, null);
		cy += 32;
		yy = dy(cy, offset);
		boolean saveHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix, yy, iw, 26);
		drawPrimaryButton(context, tr, "Save Profile", ix, yy, iw, 26, saveHover, alpha);
		recordDetailHit(ix, yy, iw, 26, Action.PROFILE_SAVE, null);
		cy += 36;

		String active = profileManager.getActiveProfile();
		yy = dy(cy, offset);
		context.drawText(tr, trim(tr, "Active profile: " + (active == null ? "none" : active), iw), ix, yy,
				GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		cy += 14;
		String status = liveStatus(profileStatus, profileStatusUntil);
		if (!status.isEmpty()) {
			cy = drawWrapped(context, tr, status, ix, cy, iw, profileStatusError ? GuiTheme.DANGER : GuiTheme.ONLINE, alpha, offset) + 4;
		}
		cy = drawWrapped(context, tr, "Stored in config/ghostclient/profiles.", ix, cy, iw,
				GuiTheme.TEXT_MUTED, alpha, offset);
		return cy + 6;
	}

	private double renderFriendsDetail(DrawContext context, TextRenderer tr, int ix, int iw, int offset,
			int mouseX, int mouseY, float alpha) {
		int cy = drawWrapped(context, tr, "Add player names to filter them in Player ESP.", ix, 0, iw,
				GuiTheme.TEXT_MUTED, alpha, offset) + 8;
		int yy = dy(cy, offset);
		context.drawText(tr, "PLAYER NAME", ix, yy, GuiTheme.alpha(GuiTheme.TEXT_MUTED, alpha * 0.85F), false);
		cy += 12;
		yy = dy(cy, offset);
		drawInput(context, tr, ix, yy, iw, 24, friendFocused, friendName, "Player name", mouseX, mouseY, alpha);
		recordDetailHit(ix, yy, iw, 24, Action.FRIEND_FOCUS, null);
		cy += 32;
		yy = dy(cy, offset);
		boolean addHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, ix, yy, iw, 26);
		drawPrimaryButton(context, tr, "Add Friend", ix, yy, iw, 26, addHover, alpha);
		recordDetailHit(ix, yy, iw, 26, Action.FRIEND_ADD, null);
		cy += 36;
		String status = liveStatus(friendStatus, friendStatusUntil);
		if (!status.isEmpty()) {
			cy = drawWrapped(context, tr, status, ix, cy, iw, friendStatusError ? GuiTheme.DANGER : GuiTheme.ONLINE, alpha, offset) + 4;
		}
		cy = drawWrapped(context, tr, "Player ESP > Friend Filter: All, Hide Friends or Only Friends.", ix, cy, iw,
				GuiTheme.TEXT_MUTED, alpha, offset);
		return cy + 6;
	}

	private double renderSettingsDetail(DrawContext context, TextRenderer tr, int ix, int iw, int offset,
			int mouseX, int mouseY, float alpha) {
		int cy = drawWrapped(context, tr, "Interface and feedback options.", ix, 0, iw, GuiTheme.TEXT_MUTED, alpha, offset) + 8;

		int yy = dy(cy, offset);
		context.drawText(tr, "GUI Animations", ix, yy + 7, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		GuiTheme.drawSwitch(context, ix + iw - 28, yy + 7, 28, 14, clientSettings.isGuiAnimations() ? 1.0F : 0.0F, alpha);
		recordDetailHit(ix, yy, iw, 28, Action.CLIENT_TOGGLE, ToggleKey.ANIMATIONS);
		cy += 29;

		yy = dy(cy, offset);
		context.drawText(tr, "HUD Overlay", ix, yy + 7, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		GuiTheme.drawSwitch(context, ix + iw - 28, yy + 7, 28, 14, clientSettings.isHudEnabled() ? 1.0F : 0.0F, alpha);
		recordDetailHit(ix, yy, iw, 28, Action.CLIENT_TOGGLE, ToggleKey.HUD);
		cy += 29;

		yy = dy(cy, offset);
		context.drawText(tr, "Toggle Sounds", ix, yy + 7, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		GuiTheme.drawSwitch(context, ix + iw - 28, yy + 7, 28, 14, clientSettings.isSoundsEnabled() ? 1.0F : 0.0F, alpha);
		recordDetailHit(ix, yy, iw, 28, Action.CLIENT_TOGGLE, ToggleKey.SOUNDS);
		cy += 31;

		boolean narrow = iw < 160;
		yy = dy(cy, offset);
		String preset = clientSettings.getSoundPreset();
		int valueY = narrow ? yy + 14 : yy + 8;
		int rightArrowX = ix + iw - 5;
		int valueX = rightArrowX - 7 - tr.getWidth(preset);
		int leftArrowX = valueX - 11;
		context.drawText(tr, "Sound Preset", ix, narrow ? yy : yy + 8, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		boolean leftHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, leftArrowX - 4, valueY - 5, 14, 18);
		boolean rightHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, rightArrowX - 4, valueY - 5, 14, 18);
		context.drawText(tr, "<", leftArrowX, valueY, GuiTheme.alpha(leftHover ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
		context.drawText(tr, preset, valueX, valueY, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		context.drawText(tr, ">", rightArrowX, valueY, GuiTheme.alpha(rightHover ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
		recordDetailHit(leftArrowX - 4, valueY - 5, 14, 18, Action.SOUND_PRESET_PREV, null);
		recordDetailHit(rightArrowX - 4, valueY - 5, 14, 18, Action.SOUND_PRESET_NEXT, null);
		cy += narrow ? 36 : 28;

		yy = dy(cy, offset);
		context.drawText(tr, "Volume", ix, yy + 4, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		String volText = Math.round(clientSettings.getSoundVolume()) + "%";
		context.drawText(tr, volText, ix + iw - tr.getWidth(volText), yy + 4, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		int trackY = yy + 19;
		GuiTheme.roundedFill(context, ix, trackY, iw, 4, 2, GuiTheme.alpha(GuiTheme.SLIDER_BG, alpha));
		int fillWidth = Math.max(0, Math.min(iw, (int) Math.round(iw * clientSettings.getSoundVolume() / 100.0)));
		GuiTheme.roundedFill(context, ix, trackY, fillWidth, 4, 2, GuiTheme.alpha(GuiTheme.SLIDER_FILL, alpha));
		GuiTheme.roundedFill(context, ix + Math.max(0, Math.min(iw - 6, fillWidth - 3)), trackY - 3, 6, 10, 3,
				GuiTheme.alpha(GuiTheme.ACCENT, alpha));
		recordDetailHit(ix, trackY - 5, iw, 16, Action.SLIDER_START, VOLUME_SLIDER);
		cy += 34;

		yy = dy(cy, offset);
		GuiTheme.fill(context, ix, yy, iw, 1, GuiTheme.alpha(GuiTheme.DIVIDER, alpha));
		cy += 10;

		yy = dy(cy, offset);
		context.drawText(tr, "Notifications", ix, yy + 7, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		GuiTheme.drawSwitch(context, ix + iw - 28, yy + 7, 28, 14, clientSettings.isNotificationsEnabled() ? 1.0F : 0.0F, alpha);
		recordDetailHit(ix, yy, iw, 28, Action.CLIENT_TOGGLE, ToggleKey.NOTIFICATIONS);
		cy += 30;

		cy = drawWrapped(context, tr, "Show navy blue [WR4ITH] chat messages when modules toggle.", ix, cy, iw,
				GuiTheme.TEXT_MUTED, alpha, offset) + 8;

		yy = dy(cy, offset);
		context.drawText(tr, "Menu Key", ix, yy + 6, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		String menuLabel = captureGuiKey ? "Press a key..." : keybindManager.getGuiKey().getName();
		int menuPillW = Math.min(iw, Math.max(58, tr.getWidth(menuLabel) + 20));
		int menuPillX = ix + iw - menuPillW;
		boolean menuHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, menuPillX, yy, menuPillW, 20);
		GuiTheme.roundedBox(context, menuPillX, yy, menuPillW, 20, 6,
				GuiTheme.alpha(captureGuiKey ? GuiTheme.KEYBIND_ACTIVE : (menuHover ? GuiTheme.KEYBIND_HOVER : GuiTheme.KEYBIND_BG), alpha * 0.96F),
				GuiTheme.alpha(captureGuiKey ? GuiTheme.ACCENT : GuiTheme.BORDER, alpha));
		String menuShown = trim(tr, menuLabel, menuPillW - 8);
		context.drawText(tr, menuShown, menuPillX + (menuPillW - tr.getWidth(menuShown)) / 2, yy + (20 - tr.fontHeight) / 2,
				GuiTheme.alpha(captureGuiKey ? GuiTheme.ACCENT : GuiTheme.TEXT, alpha), false);
		recordDetailHit(menuPillX, yy, menuPillW, 20, Action.GUI_KEYBIND, null);
		cy += 28;

		cy = drawWrapped(context, tr, "Theme: " + GuiTheme.getTheme().getDisplayName() + " (change it in the Theme Selector).",
				ix, cy, iw, GuiTheme.TEXT_MUTED, alpha, offset);
		cy = drawWrapped(context, tr, "Module diagnostics: " + ModuleDiagnostics.failureCount()
				+ " fault(s) this session. Compatibility diagnostics log server corrections and unconfirmed actions. No bypass logic is used and no server is assumed compatible.",
				ix, cy, iw, GuiTheme.TEXT_MUTED, alpha, offset);
		cy += 2;

		// Compatibility test controls and per-environment diagnostics, appended at the end
		// of the existing Settings page so no existing element moves.
		yy = dy(cy, offset);
		GuiTheme.fill(context, ix, yy, iw, 1, GuiTheme.alpha(GuiTheme.DIVIDER, alpha));
		cy += 10;
		AcProfile compatProfile = clientSettings.getCompatProfile();
		String compatLabel = compatProfile.getDisplayName();
		narrow = iw < 160;
		yy = dy(cy, offset);
		valueY = narrow ? yy + 14 : yy + 8;
		rightArrowX = ix + iw - 5;
		valueX = rightArrowX - 7 - tr.getWidth(compatLabel);
		leftArrowX = valueX - 11;
		context.drawText(tr, "Compat Profile", ix, narrow ? yy : yy + 8, GuiTheme.alpha(GuiTheme.TEXT_DIM, alpha), false);
		boolean compatLeftHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, leftArrowX - 4, valueY - 5, 14, 18);
		boolean compatRightHover = hitsEnabled && GuiTheme.inside(mouseX, mouseY, rightArrowX - 4, valueY - 5, 14, 18);
		context.drawText(tr, "<", leftArrowX, valueY, GuiTheme.alpha(compatLeftHover ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
		context.drawText(tr, compatLabel, valueX, valueY, GuiTheme.alpha(GuiTheme.TEXT, alpha), false);
		context.drawText(tr, ">", rightArrowX, valueY, GuiTheme.alpha(compatRightHover ? GuiTheme.TEXT : GuiTheme.TEXT_MUTED, alpha), false);
		recordDetailHit(leftArrowX - 4, valueY - 5, 14, 18, Action.COMPAT_PROFILE_PREV, null);
		recordDetailHit(rightArrowX - 4, valueY - 5, 14, 18, Action.COMPAT_PROFILE_NEXT, null);
		cy += narrow ? 34 : 26;
		cy = drawWrapped(context, tr, "Private-server test profiles. A profile slows or refuses automated actions and logs corrections; it does not hide or bypass anti-cheat checks.",
				ix, cy, iw, GuiTheme.TEXT_MUTED, alpha, offset);
		cy += 4;
		for (AcProfile testProfile : AcProfile.values()) {
			if (testProfile == AcProfile.OFF) {
				continue;
			}
			CompatState.Stats compatStats = CompatMonitor.stats(testProfile);
			cy = drawWrapped(context, tr, testProfile.getDisplayName() + ": " + compatStats.actions() + " actions, "
					+ compatStats.blocked() + " blocked, " + compatStats.unconfirmed() + " unconfirmed, "
					+ compatStats.corrections() + " corrections", ix, cy, iw, GuiTheme.TEXT_MUTED, alpha, offset);
		}
		return cy + 6;
	}

	private void drawInput(DrawContext context, TextRenderer tr, int x, int y, int w, int h, boolean focused,
			String value, String placeholder, int mouseX, int mouseY, float alpha) {
		boolean hovered = hitsEnabled && GuiTheme.inside(mouseX, mouseY, x, y, w, h);
		int bg = GuiTheme.lerp(GuiTheme.SEARCH_BG, GuiTheme.KEYBIND_ACTIVE, focused ? 1.0F : (hovered ? 0.35F : 0.0F));
		GuiTheme.roundedBox(context, x, y, w, h, 6, GuiTheme.alpha(bg, alpha * 0.96F),
				GuiTheme.alpha(GuiTheme.lerp(GuiTheme.BORDER, GuiTheme.ACCENT, focused ? 0.8F : (hovered ? 0.3F : 0.0F)), alpha));
		String shown;
		int color;
		if (value.isEmpty()) {
			shown = focused ? "" : placeholder;
			color = GuiTheme.TEXT_MUTED;
		} else {
			shown = tail(tr, value, w - 10);
			color = GuiTheme.TEXT;
		}
		int textY = y + (h - tr.fontHeight) / 2;
		context.drawText(tr, shown, x + 5, textY, GuiTheme.alpha(color, alpha), false);
		if (focused && (System.currentTimeMillis() / 500L) % 2L == 0L) {
			int caretX = x + 5 + (shown.isEmpty() ? 0 : tr.getWidth(shown)) + 1;
			GuiTheme.fill(context, caretX, y + 6, 1, h - 12, GuiTheme.alpha(GuiTheme.ACCENT, alpha));
		}
	}

	private void drawSmallButton(DrawContext context, TextRenderer tr, String label, int x, int y, int w, int h,
			boolean hovered, boolean danger, float alpha) {
		int bg = hovered ? (danger ? GuiTheme.lerp(GuiTheme.KEYBIND_BG, GuiTheme.DANGER, 0.18F) : GuiTheme.KEYBIND_HOVER) : GuiTheme.KEYBIND_BG;
		int border = hovered ? (danger ? GuiTheme.DANGER : GuiTheme.lerp(GuiTheme.BORDER, GuiTheme.ACCENT, 0.4F)) : GuiTheme.BORDER;
		GuiTheme.roundedBox(context, x, y, w, h, 6, GuiTheme.alpha(bg, alpha * 0.96F), GuiTheme.alpha(border, alpha));
		context.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - tr.fontHeight) / 2,
				GuiTheme.alpha(danger ? GuiTheme.DANGER : (hovered ? GuiTheme.TEXT : GuiTheme.TEXT_DIM), alpha), false);
	}

	private void drawSecondaryButton(DrawContext context, TextRenderer tr, String label, int x, int y, int w, int h,
			boolean hovered, float alpha) {
		GuiTheme.roundedBox(context, x, y, w, h, 7,
				GuiTheme.alpha(hovered ? GuiTheme.KEYBIND_HOVER : GuiTheme.KEYBIND_BG, alpha * 0.96F),
				GuiTheme.alpha(hovered ? GuiTheme.lerp(GuiTheme.BORDER, GuiTheme.ACCENT, 0.4F) : GuiTheme.BORDER, alpha));
		context.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - tr.fontHeight) / 2,
				GuiTheme.alpha(hovered ? GuiTheme.TEXT : GuiTheme.TEXT_DIM, alpha), false);
	}

	private void drawPrimaryButton(DrawContext context, TextRenderer tr, String label, int x, int y, int w, int h,
			boolean hovered, float alpha) {
		int bg = hovered ? GuiTheme.ACCENT : GuiTheme.lerp(GuiTheme.ACCENT, GuiTheme.TEXT_DIM, 0.15F);
		GuiTheme.roundedBox(context, x, y, w, h, 7, GuiTheme.alpha(bg, alpha * 0.96F), GuiTheme.alpha(GuiTheme.ACCENT, alpha));
		context.drawText(tr, label, x + (w - tr.getWidth(label)) / 2, y + (h - tr.fontHeight) / 2,
				GuiTheme.alpha(GuiTheme.KNOB_ON, alpha), false);
	}

	// ------------------------------------------------------------------ hit testing and actions

	private void record(int x, int y, int w, int h, Action action, Object data) {
		if (!hitsEnabled || w <= 0 || h <= 0) {
			return;
		}
		hits.add(new Hit(x, y, w, h, action, data));
	}

	private void recordClipped(int x, int y, int w, int h, int clipX1, int clipY1, int clipX2, int clipY2,
			Action action, Object data) {
		if (!hitsEnabled) {
			return;
		}
		int x1 = Math.max(x, clipX1);
		int y1 = Math.max(y, clipY1);
		int x2 = Math.min(x + w, clipX2);
		int y2 = Math.min(y + h, clipY2);
		if (x2 > x1 && y2 > y1) {
			hits.add(new Hit(x1, y1, x2 - x1, y2 - y1, action, data));
		}
	}

	private void recordDetailHit(int x, int y, int w, int h, Action action, Object data) {
		recordClipped(x, y, w, h, detailX + 2, detailViewY, detailX + detailW - 2, detailViewY + detailViewH, action, data);
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (closing || openAnim < 0.995F) {
			return true;
		}
		if (captureModule != null || captureGuiKey) {
			captureModule = null;
			captureGuiKey = false;
			return true;
		}
		if (click.button() != 0) {
			return true;
		}
		clearTextFocus();
		stopStringEdit();
		widgetPresetFocused = false;
		dragWidget = null;
		dragWidgetNew = null;
		resizeWidgetNew = null;
		widgetSliderDrag = null;
		dragSliderKind = 0;
		dragNumberSetting = null;

		double mouseX = click.x();
		double mouseY = click.y();
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit hit = hits.get(i);
			if (hit.contains(mouseX, mouseY)) {
				handleHit(hit, mouseX, mouseY);
				return true;
			}
		}
		return true;
	}

	private void handleHit(Hit hit, double mouseX, double mouseY) {
		switch (hit.action()) {
			case NAV_CATEGORY -> selectCategory((Category) hit.data());
			case NAV_PAGE -> selectPage((Page) hit.data());
			case SEARCH_FOCUS -> searchFocused = true;
			case SEARCH_CLEAR -> {
				searchQuery = "";
				searchFocused = true;
				resetCenterScroll();
				selectedModule = null;
			}
			case SELECT_MODULE -> {
				selectedModule = (Module) hit.data();
				detailTargetScroll = 0.0;
				detailScroll = 0.0;
			}
			case TOGGLE_MODULE -> ((Module) hit.data()).toggle();
			case CLOSE_DETAIL -> selectedModule = null;
			case KEYBIND -> {
				Module module = (Module) hit.data();
				captureGuiKey = false;
				captureModule = captureModule == module ? null : module;
			}
			case GUI_KEYBIND -> {
				captureModule = null;
				captureGuiKey = !captureGuiKey;
			}
			case RESET_MODULE -> ((Module) hit.data()).resetSettings();
			case SETTING_BOOL -> ((BoolSetting) hit.data()).toggle();
			case MODE_PREV -> ((ModeSetting) hit.data()).cycle(-1);
			case MODE_NEXT -> ((ModeSetting) hit.data()).cycle(1);
			case SETTING_STRING -> editSetting = (StringSetting) hit.data();
			case SLIDER_START -> beginSlider(hit, mouseX);
			case HUD_MOVE -> {
				dragWidget = (HudWidget) hit.data();
				dragOffsetX = mouseX - hit.x();
				dragOffsetY = mouseY - hit.y();
			}
			case HUD_TOGGLE -> {
				HudWidget widget = (HudWidget) hit.data();
				widget.setEnabled(!widget.isEnabled());
			}
			case HUD_RESET -> hudManager.resetAll();
			case THEME_SELECT -> applyTheme((GuiTheme.Theme) hit.data());
			case TOGGLE_QUICK, CLIENT_TOGGLE -> toggleClientSetting((ToggleKey) hit.data());
			case SOUND_PRESET_PREV -> cycleSoundPreset(-1);
			case SOUND_PRESET_NEXT -> cycleSoundPreset(1);
			case COMPAT_PROFILE_PREV -> cycleCompatProfile(-1);
			case COMPAT_PROFILE_NEXT -> cycleCompatProfile(1);
			case PROFILE_FOCUS -> profileFocused = true;
			case PROFILE_SAVE -> saveProfileFromInput();
			case PROFILE_LOAD -> loadProfile((String) hit.data());
			case PROFILE_DELETE -> deleteProfile((String) hit.data());
			case FRIEND_FOCUS -> friendFocused = true;
			case FRIEND_ADD -> addFriendFromInput();
			case FRIEND_REMOVE -> {
				if (friendManager.remove((String) hit.data())) {
					setFriendStatus("Removed from friends.", false);
				}
			}
			case W_SELECT -> {
				selectedWidget = (Widget) hit.data();
				detailTargetScroll = 0.0;
				detailScroll = 0.0;
			}
			case W_TOGGLE -> {
				Widget widget = (Widget) hit.data();
				widget.setEnabled(!widget.isEnabled());
				widgetManager.markDirty();
			}
			case W_DRAG -> {
				Widget widget = (Widget) hit.data();
				selectedWidget = widget;
				dragWidgetNew = widget;
				double scale = Math.max(0.0001F, wPrevScale);
				double virtualX = (mouseX - wPrevX) / scale;
				double virtualY = (mouseY - wPrevY) / scale;
				double scaledW = widget.getWidth() * widget.getScale();
				double scaledH = widget.getHeight() * widget.getScale();
				widgetDragOffsetX = virtualX - widget.getX() * Math.max(0.0, VW - scaledW);
				widgetDragOffsetY = virtualY - widget.getY() * Math.max(0.0, VH - scaledH);
			}
			case W_RESIZE -> {
				Widget widget = (Widget) hit.data();
				selectedWidget = widget;
				resizeWidgetNew = widget;
			}
			case W_SLIDER -> {
				WSliderRef ref = (WSliderRef) hit.data();
				selectedWidget = ref.widget();
				widgetSliderDrag = ref;
				widgetSliderX1 = hit.x();
				widgetSliderW = hit.w();
				applyWidgetSlider(ref, (mouseX - hit.x()) / Math.max(1.0, hit.w()));
			}
			case W_RESET_ONE -> {
				if (selectedWidget != null) {
					selectedWidget.reset();
					widgetManager.markDirty();
					setWidgetStatus("Widget reset to defaults.", false);
				}
			}
			case W_RESET_ALL -> {
				for (Widget widget : widgetManager.getWidgets()) {
					widget.reset();
				}
				widgetManager.markDirty();
				setWidgetStatus("All widgets reset to defaults.", false);
			}
			case W_STYLE_PREV -> {
				widgetManager.getConfig().setStyle(widgetManager.getConfig().getStyle().next(-1));
				widgetManager.markDirty();
			}
			case W_STYLE_NEXT -> {
				widgetManager.getConfig().setStyle(widgetManager.getConfig().getStyle().next(1));
				widgetManager.markDirty();
			}
			case W_ACCENT -> {
				widgetManager.getConfig().setAccentIndex((Integer) hit.data());
				widgetManager.markDirty();
			}
			case W_SNAP -> {
				widgetManager.getConfig().setSnapToGrid(!widgetManager.getConfig().isSnapToGrid());
				widgetManager.markDirty();
			}
			case W_ANIM -> {
				widgetManager.getConfig().setAnimations(!widgetManager.getConfig().isAnimations());
				widgetManager.markDirty();
			}
			case W_PRESET_PREV -> cycleWidgetPreset(-1);
			case W_PRESET_NEXT -> cycleWidgetPreset(1);
			case W_PRESET_APPLY -> {
				String name = currentWidgetPresetName();
				if (name != null && widgetManager.applyPreset(name)) {
					setWidgetStatus("Applied preset: " + name, false);
				} else {
					setWidgetStatus("Could not apply the preset.", true);
				}
			}
			case W_PRESET_SAVE -> saveWidgetPresetFromInput();
			case W_PRESET_DELETE -> {
				String name = currentWidgetPresetName();
				if (name == null) {
					setWidgetStatus("No preset selected.", true);
				} else if (widgetManager.isBuiltinPreset(name)) {
					setWidgetStatus("Built-in presets cannot be deleted.", true);
				} else if (widgetManager.deleteUserPreset(name)) {
					if (widgetPresetIndex > 0) {
						widgetPresetIndex--;
					}
					setWidgetStatus("Deleted preset: " + name, false);
				} else {
					setWidgetStatus("Could not delete the preset.", true);
				}
			}
			case W_PRESET_FOCUS -> {
				widgetPresetFocused = true;
			}
			default -> {
			}
		}
	}

	private void beginSlider(Hit hit, double mouseX) {
		if (hit.data() == VOLUME_SLIDER) {
			dragSliderKind = 2;
			dragSliderX1 = hit.x();
			dragSliderW = hit.w();
			applyVolume(mouseX);
		} else if (hit.data() instanceof NumberSetting number) {
			dragSliderKind = 1;
			dragNumberSetting = number;
			dragSliderX1 = hit.x();
			dragSliderW = hit.w();
			number.setFromFraction((mouseX - hit.x()) / (double) hit.w());
		}
	}

	private void applyVolume(double mouseX) {
		if (dragSliderW <= 0.0) {
			return;
		}
		double fraction = (mouseX - dragSliderX1) / dragSliderW;
		clientSettings.setSoundVolume(Math.round(Math.max(0.0, Math.min(1.0, fraction)) * 100.0));
	}

	@Override
	public boolean mouseReleased(Click click) {
		boolean wasWidgetDrag = dragWidgetNew != null || resizeWidgetNew != null || widgetSliderDrag != null;
		dragWidgetNew = null;
		resizeWidgetNew = null;
		widgetSliderDrag = null;
		if (wasWidgetDrag) {
			widgetManager.markDirty();
		}
		dragWidget = null;
		dragSliderKind = 0;
		dragNumberSetting = null;
		return super.mouseReleased(click);
	}

	@Override
	public boolean mouseDragged(Click click, double offsetX, double offsetY) {
		if (closing || openAnim < 0.995F) {
			return true;
		}
		double mouseX = click.x();
		double mouseY = click.y();
		if (dragWidget != null) {
			TextRenderer tr = MinecraftClient.getInstance().textRenderer;
			String label = HudManager.labelFor(dragWidget.getKind(), MinecraftClient.getInstance());
			int ww = HudManager.widgetWidth(tr, label);
			int wh = HudManager.widgetHeight(tr);
			double availW = Math.max(1, previewW - ww);
			double availH = Math.max(1, previewH - wh);
			dragWidget.setX((mouseX - dragOffsetX - previewX) / availW);
			dragWidget.setY((mouseY - dragOffsetY - previewY) / availH);
			return true;
		}
		if (dragWidgetNew != null && wPrevScale > 0.0F) {
			double virtualX = (mouseX - wPrevX) / wPrevScale - widgetDragOffsetX;
			double virtualY = (mouseY - wPrevY) / wPrevScale - widgetDragOffsetY;
			double scaledW = dragWidgetNew.getWidth() * dragWidgetNew.getScale();
			double scaledH = dragWidgetNew.getHeight() * dragWidgetNew.getScale();
			double maxX = Math.max(0.0, VW - scaledW);
			double maxY = Math.max(0.0, VH - scaledH);
			if (widgetManager.getConfig().isSnapToGrid()) {
				virtualX = Math.round(virtualX / W_GRID) * W_GRID;
				virtualY = Math.round(virtualY / W_GRID) * W_GRID;
			}
			virtualX = Math.max(0.0, Math.min(maxX, virtualX));
			virtualY = Math.max(0.0, Math.min(maxY, virtualY));
			dragWidgetNew.setX(maxX <= 0.001 ? 0.0 : virtualX / maxX);
			dragWidgetNew.setY(maxY <= 0.001 ? 0.0 : virtualY / maxY);
			widgetManager.markDirty();
			return true;
		}
		if (resizeWidgetNew != null && wPrevScale > 0.0F) {
			double baseW = resizeWidgetNew.getWidth();
			if (baseW > 0.0) {
				double oldScaledW = baseW * resizeWidgetNew.getScale();
				double oldMaxX = Math.max(0.0, VW - oldScaledW);
				double anchorX = resizeWidgetNew.getX() * oldMaxX;
				double virtualX = (mouseX - wPrevX) / wPrevScale;
				float newScale = (float) ((virtualX - anchorX) / baseW);
				resizeWidgetNew.setScale(newScale);
				double newMaxX = Math.max(0.0, VW - baseW * resizeWidgetNew.getScale());
				resizeWidgetNew.setX(newMaxX <= 0.001 ? 0.0 : anchorX / newMaxX);
				widgetManager.markDirty();
			}
			return true;
		}
		if (widgetSliderDrag != null && widgetSliderW > 0.0) {
			applyWidgetSlider(widgetSliderDrag, (mouseX - widgetSliderX1) / widgetSliderW);
			return true;
		}
		if (dragSliderKind == 1 && dragNumberSetting != null && dragSliderW > 0.0) {
			dragNumberSetting.setFromFraction((mouseX - dragSliderX1) / dragSliderW);
			return true;
		}
		if (dragSliderKind == 2 && dragSliderW > 0.0) {
			applyVolume(mouseX);
			return true;
		}
		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		if (closing || openAnim < 0.995F) {
			return true;
		}
		if (GuiTheme.inside(mouseX, mouseY, centerX, panelY, centerW, panelH)) {
			targetScroll = Math.max(0.0, Math.min(scrollMax, targetScroll - verticalAmount * 30.0));
			return true;
		}
		if (GuiTheme.inside(mouseX, mouseY, detailX, panelY, detailW, panelH)) {
			detailTargetScroll = Math.max(0.0, Math.min(detailMaxScroll, detailTargetScroll - verticalAmount * 24.0));
			return true;
		}
		return false;
	}

	// ------------------------------------------------------------------ keyboard

	@Override
	public boolean keyPressed(KeyInput input) {
		if (closing) {
			return true;
		}
		int key = input.key();
		if (widgetPresetFocused) {
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				saveWidgetPresetFromInput();
				return true;
			}
			if (input.isEscape()) {
				widgetPresetFocused = false;
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				widgetPresetInput = dropLast(widgetPresetInput);
				return true;
			}
			if (key == GLFW.GLFW_KEY_DELETE) {
				widgetPresetInput = "";
				return true;
			}
			return true;
		}
		if (captureGuiKey) {
			if (!input.isEscape()) {
				if (key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE) {
					keybindManager.getGuiKey().setKey(KeybindManager.DEFAULT_GUI_KEY);
				} else {
					keybindManager.getGuiKey().setKey(key);
				}
			}
			captureGuiKey = false;
			return true;
		}
		if (captureModule != null) {
			boolean clear = input.isEscape() || key == GLFW.GLFW_KEY_DELETE || key == GLFW.GLFW_KEY_BACKSPACE;
			captureModule.getKeybind().setKey(clear ? Keybind.NONE : key);
			captureModule = null;
			return true;
		}
		if (editSetting != null) {
			if (input.isEscape() || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				stopStringEdit();
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				editSetting.set(dropLast(editSetting.getValue()));
				return true;
			}
			if (key == GLFW.GLFW_KEY_DELETE) {
				editSetting.set("");
				return true;
			}
			return true;
		}
		if (hasTextFocus()) {
			if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
				if (profileFocused) {
					saveProfileFromInput();
				} else if (friendFocused) {
					addFriendFromInput();
				} else {
					searchFocused = false;
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_BACKSPACE) {
				if (searchFocused) {
					searchQuery = dropLast(searchQuery);
					resetCenterScroll();
				} else if (profileFocused) {
					profileName = dropLast(profileName);
				} else {
					friendName = dropLast(friendName);
				}
				return true;
			}
			if (key == GLFW.GLFW_KEY_DELETE) {
				if (searchFocused) {
					searchQuery = "";
					resetCenterScroll();
				} else if (profileFocused) {
					profileName = "";
				} else {
					friendName = "";
				}
				return true;
			}
			if (input.isEscape()) {
				if (searchFocused && !searchQuery.isEmpty()) {
					searchQuery = "";
					resetCenterScroll();
				} else {
					clearTextFocus();
				}
				return true;
			}
			return true;
		}
		if (input.isEscape() || key == KeybindManager.DEFAULT_ANARCHY_KEY) {
			beginClose();
			return true;
		}
		return super.keyPressed(input);
	}

	@Override
	public boolean charTyped(CharInput input) {
		if (closing || captureModule != null || captureGuiKey) {
			return true;
		}
		if (!input.isValidChar()) {
			return super.charTyped(input);
		}
		int codepoint = input.codepoint();
		if (codepoint == 167) {
			return true;
		}
		String addition = new String(Character.toChars(codepoint));
		if (widgetPresetFocused) {
			if (!Character.isISOControl(codepoint) && widgetPresetInput.length() + addition.length() <= 20
					&& (Character.isLetterOrDigit(codepoint) || codepoint == ' ' || codepoint == '_' || codepoint == '-')) {
				widgetPresetInput += addition;
			}
			return true;
		}
		if (editSetting != null) {
			if (!Character.isISOControl(codepoint)) {
				String current = editSetting.getValue();
				if (current.length() + addition.length() <= editSetting.getMaxLength()) {
					editSetting.set(current + addition);
				}
			}
			return true;
		}
		if (searchFocused) {
			if (!Character.isISOControl(codepoint) && searchQuery.length() + addition.length() <= 40) {
				searchQuery += addition;
				resetCenterScroll();
			}
			return true;
		}
		if (profileFocused) {
			if (isProfileChar(codepoint) && profileName.length() < 24) {
				profileName += addition;
			}
			return true;
		}
		if (friendFocused) {
			if ((Character.isLetterOrDigit(codepoint) || codepoint == '_') && friendName.length() < 16) {
				friendName += addition;
			}
			return true;
		}
		return super.charTyped(input);
	}

	private static boolean isProfileChar(int codepoint) {
		return Character.isLetterOrDigit(codepoint) || codepoint == ' ' || codepoint == '_' || codepoint == '-';
	}

	private static String dropLast(String value) {
		if (value == null || value.isEmpty()) {
			return "";
		}
		return value.substring(0, value.offsetByCodePoints(value.length(), -1));
	}

	// ------------------------------------------------------------------ navigation, actions, status

	private void resetCenterScroll() {
		scroll = 0.0;
		targetScroll = 0.0;
	}

	private void resetScrolls() {
		scroll = 0.0;
		targetScroll = 0.0;
		scrollMax = 0.0;
		detailScroll = 0.0;
		detailTargetScroll = 0.0;
		detailMaxScroll = 0.0;
	}

	private void selectCategory(Category category) {
		page = Page.CATEGORY;
		selectedCategory = category;
		selectedModule = null;
		searchQuery = "";
		searchFocused = false;
		clearTextFocus();
		stopStringEdit();
		captureModule = null;
		captureGuiKey = false;
		dragWidget = null;
		dragSliderKind = 0;
		dragNumberSetting = null;
		widgetPresetFocused = false;
		dragWidgetNew = null;
		resizeWidgetNew = null;
		widgetSliderDrag = null;
		resetScrolls();
		hits.clear();
	}

	private void selectPage(Page target) {
		if (page == target) {
			return;
		}
		page = target;
		clearTextFocus();
		stopStringEdit();
		captureModule = null;
		captureGuiKey = false;
		dragWidget = null;
		dragSliderKind = 0;
		dragNumberSetting = null;
		widgetPresetFocused = false;
		dragWidgetNew = null;
		resizeWidgetNew = null;
		widgetSliderDrag = null;
		resetScrolls();
		hits.clear();
	}

	private void applyTheme(GuiTheme.Theme theme) {
		GuiTheme.setTheme(theme);
		clientSettings.setTheme(theme.getDisplayName());
	}

	private void toggleClientSetting(ToggleKey key) {
		if (key == ToggleKey.ANIMATIONS) {
			clientSettings.setGuiAnimations(!clientSettings.isGuiAnimations());
			if (!clientSettings.isGuiAnimations()) {
				openAnim = 1.0F;
			}
		} else if (key == ToggleKey.SOUNDS) {
			boolean enable = !clientSettings.isSoundsEnabled();
			clientSettings.setSoundsEnabled(enable);
			if (enable) {
				SoundManager.playToggle(true);
			}
		} else if (key == ToggleKey.NOTIFICATIONS) {
			clientSettings.setNotificationsEnabled(!clientSettings.isNotificationsEnabled());
		} else if (key == ToggleKey.HUD) {
			clientSettings.setHudEnabled(!clientSettings.isHudEnabled());
		}
	}

	private void cycleSoundPreset(int direction) {
		String[] presets = ClientSettings.SOUND_PRESETS;
		int index = 0;
		for (int i = 0; i < presets.length; i++) {
			if (presets[i].equals(clientSettings.getSoundPreset())) {
				index = i;
				break;
			}
		}
		clientSettings.setSoundPreset(presets[Math.floorMod(index + direction, presets.length)]);
	}

	private void cycleCompatProfile(int direction) {
		clientSettings.setCompatProfile(clientSettings.getCompatProfile().next(direction));
		CompatMonitor.setProfile(clientSettings.getCompatProfile());
	}

	private void clearTextFocus() {
		searchFocused = false;
		profileFocused = false;
		friendFocused = false;
	}

	private boolean hasTextFocus() {
		return searchFocused || profileFocused || friendFocused;
	}

	private void stopStringEdit() {
		editSetting = null;
	}

	private void saveProfileFromInput() {
		String name = ProfileManager.sanitizeName(profileName);
		if (name.isEmpty()) {
			setProfileStatus("Enter a profile name. Use letters, numbers, spaces, _ or -.", true);
			return;
		}
		boolean existed = profileManager.list().contains(name);
		if (profileManager.save(name)) {
			profileName = name;
			profileFocused = false;
			setProfileStatus((existed ? "Updated" : "Saved") + " profile: " + name, false);
		} else {
			setProfileStatus("Could not save the profile.", true);
		}
	}

	private void loadProfile(String name) {
		if (profileManager.load(name)) {
			configManager.save();
			profileName = name;
			setProfileStatus("Loaded profile: " + name, false);
		} else {
			setProfileStatus("Could not load the profile.", true);
		}
	}

	private void deleteProfile(String name) {
		if (profileManager.delete(name)) {
			setProfileStatus("Deleted profile: " + name, false);
		} else {
			setProfileStatus("Could not delete the profile.", true);
		}
	}

	private void addFriendFromInput() {
		String raw = friendName.trim();
		String cleaned = FriendManager.clean(raw);
		if (raw.isEmpty()) {
			setFriendStatus("Enter a player name.", true);
		} else if (cleaned.isEmpty()) {
			setFriendStatus("Use letters, numbers or _.", true);
		} else if (!friendManager.add(cleaned)) {
			setFriendStatus("Already on your friends list.", true);
		} else {
			friendName = "";
			friendFocused = false;
			setFriendStatus("Added " + cleaned + " to friends.", false);
		}
	}

	private void setProfileStatus(String message, boolean error) {
		profileStatus = message;
		profileStatusError = error;
		profileStatusUntil = System.currentTimeMillis() + 5000L;
	}

	private void setFriendStatus(String message, boolean error) {
		friendStatus = message;
		friendStatusError = error;
		friendStatusUntil = System.currentTimeMillis() + 5000L;
	}

	private static String liveStatus(String message, long until) {
		if (message == null || message.isEmpty() || System.currentTimeMillis() >= until) {
			return "";
		}
		return message;
	}

	private void beginClose() {
		if (closing) {
			return;
		}
		captureModule = null;
		captureGuiKey = false;
		clearTextFocus();
		stopStringEdit();
		dragWidget = null;
		dragWidgetNew = null;
		resizeWidgetNew = null;
		widgetSliderDrag = null;
		widgetPresetFocused = false;
		dragSliderKind = 0;
		dragNumberSetting = null;
		if (!clientSettings.isGuiAnimations()) {
			closing = false;
			super.close();
		} else {
			closing = true;
		}
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void removed() {
		captureModule = null;
		captureGuiKey = false;
		clearTextFocus();
		stopStringEdit();
		dragWidget = null;
		dragWidgetNew = null;
		resizeWidgetNew = null;
		widgetSliderDrag = null;
		widgetPresetFocused = false;
		dragSliderKind = 0;
		dragNumberSetting = null;
		hits.clear();
		if (widgetManager != null) {
			widgetManager.saveNow();
		}
		if (GhostClient.get() != null) {
			GhostClient.get().getConfigManager().save();
		}
		super.removed();
	}

	// ------------------------------------------------------------------ text helpers

	private static String trim(TextRenderer tr, String text, int maxWidth) {
		if (text == null || text.isEmpty() || maxWidth <= 0) {
			return "";
		}
		if (tr.getWidth(text) <= maxWidth) {
			return text;
		}
		int ellipsisWidth = tr.getWidth("...");
		if (maxWidth < ellipsisWidth) {
			return ".";
		}
		int end = text.length();
		while (end > 0 && tr.getWidth(text.substring(0, end)) + ellipsisWidth > maxWidth) {
			end -= Character.charCount(text.codePointBefore(end));
		}
		if (end <= 0) {
			return "...";
		}
		return text.substring(0, end).stripTrailing() + "...";
	}

	/** Keeps the end of a long value visible, for text boxes and the search field. */
	private static String tail(TextRenderer tr, String text, int maxWidth) {
		if (text == null || text.isEmpty() || maxWidth <= 0) {
			return "";
		}
		if (tr.getWidth(text) <= maxWidth) {
			return text;
		}
		int start = 0;
		while (start < text.length() && tr.getWidth(text.substring(start)) > maxWidth) {
			start += Character.charCount(text.codePointAt(start));
		}
		return start >= text.length() ? "" : text.substring(start);
	}

	private static List<String> wrap(TextRenderer tr, String text, int maxWidth) {
		List<String> lines = new ArrayList<>();
		if (text == null || text.isEmpty()) {
			lines.add("");
			return lines;
		}
		if (maxWidth <= 8) {
			lines.add("");
			return lines;
		}
		for (String paragraph : text.split("\n")) {
			StringBuilder line = new StringBuilder();
			for (String word : paragraph.split(" ")) {
				if (word.isEmpty()) {
					continue;
				}
				String candidate = line.isEmpty() ? word : line + " " + word;
				if (tr.getWidth(candidate) <= maxWidth) {
					line.setLength(0);
					line.append(candidate);
					continue;
				}
				if (!line.isEmpty()) {
					lines.add(line.toString());
					line.setLength(0);
				}
				String rest = word;
				while (tr.getWidth(rest) > maxWidth) {
					int end = 0;
					while (end < rest.length()) {
						int next = end + Character.charCount(rest.codePointAt(end));
						if (tr.getWidth(rest.substring(0, next)) > maxWidth) {
							break;
						}
						end = next;
					}
					if (end == 0) {
						end = Character.charCount(rest.codePointAt(0));
					}
					lines.add(rest.substring(0, end));
					rest = rest.substring(end);
				}
				line.append(rest);
			}
			lines.add(line.toString());
		}
		if (lines.isEmpty()) {
			lines.add("");
		}
		return lines;
	}
}
