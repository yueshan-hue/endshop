package com.example.examplemod.gui;

import com.besson.endfield.blockEntity.custom.ProtocolAnchorCoreBlockEntity;
import com.example.examplemod.network.OpenAnchorGUIPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@OnlyIn(Dist.CLIENT)
public class ProtocolCoreStorageGUI extends Screen {

    private static final int CLOSE_BUTTON_SIZE = 20;

    private final int guiType;
    private ShopGUI parentGUI;

    private int panelX, panelY, panelWidth, panelHeight;
    private int closeButtonX, closeButtonY;
    private int storageBtnX, storageBtnY, storageBtnWidth, storageBtnHeight;
    private int searchBtnX, searchBtnY, searchBtnWidth, searchBtnHeight;

    // 分隔线文字
    private static final String UPPER_TEXT = "100格内";
    private static final String LOWER_TEXT = "200格内";

    // 边框颜色（用于直线）
    private static final int BORDER_COLOR = 0xFF808080;

    // 滑条相关变量
    private int upperScrollbarX, upperScrollbarY, upperScrollbarHeight;
    private int lowerScrollbarX, lowerScrollbarY, lowerScrollbarHeight;
    private int upperScrollbarThumbY, lowerScrollbarThumbY;
    private static final int SCROLLBAR_WIDTH = 1;
    private static final int THUMB_WIDTH = 3;
    private static final int THUMB_HEIGHT = 8;
    private boolean isDraggingUpperScroll = false;
    private boolean isDraggingLowerScroll = false;
    private int dragStartY;
    private int dragStartThumbY;

    // 滚动偏移
    private int upperScrollOffset = 0;
    private int lowerScrollOffset = 0;

    // 搜索结果
    private List<BlockPos> upperResults = new ArrayList<>();
    private List<BlockPos> lowerResults = new ArrayList<>();
    private boolean hasSearched = false;
    private boolean isSearching = false;

    // 按钮高度和每页显示数量
    private static final int BUTTON_HEIGHT = 16;
    private static final int TEXT_LINE_HEIGHT = 12;
    private int upperButtonsPerPage = 0;
    private int lowerLinesPerPage = 0;

    // 线程池用于异步搜索
    private static final ExecutorService SEARCH_EXECUTOR = Executors.newSingleThreadExecutor();
    private CompletableFuture<Void> currentSearchTask = null;

    public ProtocolCoreStorageGUI(int type, ShopGUI parent) {
        super(Component.literal("协议核心存储"));
        this.guiType = type;
        this.parentGUI = parent;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (parentGUI != null) {
            parentGUI.render(guiGraphics, mouseX, mouseY, partialTick);
        }

        int guiX = (this.width - 400) / 2;
        int guiY = (this.height - 225) / 2;
        closeButtonX = guiX + 400 - CLOSE_BUTTON_SIZE - 2;
        closeButtonY = guiY + 2;

        panelX = guiX + (400 * 2 / 3);
        panelY = closeButtonY + CLOSE_BUTTON_SIZE + 5;
        panelWidth = 400 / 3;
        panelHeight = (guiY + 225) - panelY;

        String storageBtnText = "协议核心存储";
        int storageBtnTextWidth = this.font.width(storageBtnText);
        storageBtnWidth = storageBtnTextWidth + 20;
        storageBtnHeight = 16;
        storageBtnX = panelX - 5;
        storageBtnY = panelY + 5;

        searchBtnX = storageBtnX + storageBtnWidth + 2;
        searchBtnY = storageBtnY;
        searchBtnHeight = storageBtnHeight;
        searchBtnWidth = (panelX + panelWidth - 5) - searchBtnX;

        var pose = guiGraphics.pose();
        pose.pushPose();
        pose.translate(0, 0, 200);

        // 绘制右侧面板
        guiGraphics.fill(panelX, panelY,
                panelX + panelWidth, panelY + panelHeight,
                0xFFC0C0C0);
        guiGraphics.renderOutline(panelX, panelY, panelWidth, panelHeight, BORDER_COLOR);

        // 绘制协议核心存储按钮
        boolean storageHovered = mouseX >= storageBtnX && mouseX < storageBtnX + storageBtnWidth &&
                mouseY >= storageBtnY && mouseY < storageBtnY + storageBtnHeight;

        int storageBtnBgColor = storageHovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
        guiGraphics.fill(storageBtnX, storageBtnY,
                storageBtnX + storageBtnWidth, storageBtnY + storageBtnHeight,
                storageBtnBgColor);
        guiGraphics.renderOutline(storageBtnX, storageBtnY, storageBtnWidth, storageBtnHeight, BORDER_COLOR);

        int storageBtnTextX = storageBtnX + (storageBtnWidth - this.font.width(storageBtnText)) / 2;
        int storageBtnTextY = storageBtnY + (storageBtnHeight - 9) / 2;
        guiGraphics.drawString(this.font, storageBtnText, storageBtnTextX, storageBtnTextY, 0x333333, false);

        // 绘制查找按钮
        boolean searchHovered = mouseX >= searchBtnX && mouseX < searchBtnX + searchBtnWidth &&
                mouseY >= searchBtnY && mouseY < searchBtnY + searchBtnHeight;

        int searchBtnBgColor;
        String searchDisplayText;
        if (isSearching) {
            searchBtnBgColor = 0xFF808080;
            searchDisplayText = "搜索中...";
        } else {
            searchBtnBgColor = searchHovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
            searchDisplayText = "查找";
        }

        guiGraphics.fill(searchBtnX, searchBtnY,
                searchBtnX + searchBtnWidth, searchBtnY + searchBtnHeight,
                searchBtnBgColor);
        guiGraphics.renderOutline(searchBtnX, searchBtnY, searchBtnWidth, searchBtnHeight, BORDER_COLOR);

        int searchBtnTextX = searchBtnX + (searchBtnWidth - this.font.width(searchDisplayText)) / 2;
        int searchBtnTextY = searchBtnY + (searchBtnHeight - 9) / 2;
        guiGraphics.drawString(this.font, searchDisplayText, searchBtnTextX, searchBtnTextY, 0x333333, false);

        // 区域划分
        int buttonsBottomY = storageBtnY + storageBtnHeight + 2;
        int availableHeight = (panelY + panelHeight - 5) - buttonsBottomY;
        int areaHeight = availableHeight / 2;
        int upperAreaTopY = buttonsBottomY;
        int lowerAreaTopY = upperAreaTopY + areaHeight;

        int firstLineY = upperAreaTopY + 5;
        drawExtendedSeparator(guiGraphics, UPPER_TEXT, panelX, firstLineY, panelWidth);
        int secondLineY = lowerAreaTopY + 5;
        drawExtendedSeparator(guiGraphics, LOWER_TEXT, panelX, secondLineY, panelWidth);

        // 绘制搜索结果
        if (hasSearched && !isSearching) {
            int upperContentStartY = firstLineY + 6 + 6;
            int upperContentEndY = upperAreaTopY + areaHeight - 5;
            int upperContentHeight = upperContentEndY - upperContentStartY;
            upperButtonsPerPage = upperContentHeight / BUTTON_HEIGHT;

            int lowerContentStartY = secondLineY + 6 + 6;
            int lowerContentEndY = lowerAreaTopY + areaHeight - 5;
            int lowerContentHeight = lowerContentEndY - lowerContentStartY;
            lowerLinesPerPage = lowerContentHeight / TEXT_LINE_HEIGHT;

            // 绘制上半区域按钮
            if (!upperResults.isEmpty()) {
                int maxUpperStartIndex = Math.max(0, upperResults.size() - upperButtonsPerPage);
                int startIndex = (int)((upperScrollOffset / 100.0) * maxUpperStartIndex);
                startIndex = Math.max(0, Math.min(startIndex, maxUpperStartIndex));

                for (int i = 0; i < upperButtonsPerPage && i + startIndex < upperResults.size(); i++) {
                    BlockPos pos = upperResults.get(i + startIndex);
                    int btnY = upperContentStartY + i * BUTTON_HEIGHT;
                    int btnWidth = panelWidth - 16;
                    int btnX = panelX + 8;

                    String btnText = String.format("%d. [%d, %d, %d]",
                            i + startIndex + 1, pos.getX(), pos.getY(), pos.getZ());

                    boolean btnHovered = mouseX >= btnX && mouseX < btnX + btnWidth &&
                            mouseY >= btnY && mouseY < btnY + BUTTON_HEIGHT;
                    int btnColor = btnHovered ? 0xFFE0E0E0 : 0xFFA0A0A0;
                    guiGraphics.fill(btnX, btnY, btnX + btnWidth, btnY + BUTTON_HEIGHT, btnColor);
                    guiGraphics.renderOutline(btnX, btnY, btnWidth, BUTTON_HEIGHT, BORDER_COLOR);

                    int maxTextWidth = btnWidth - 10;
                    Component displayText = Component.literal(btnText);
                    if (font.width(btnText) > maxTextWidth) {
                        displayText = Component.literal(font.plainSubstrByWidth(btnText, maxTextWidth - 6) + "...");
                    }
                    int textX = btnX + 5;
                    int textY = btnY + (BUTTON_HEIGHT - 9) / 2;
                    guiGraphics.drawString(this.font, displayText, textX, textY, 0x333333, false);
                }
            } else {
                String noResultText = "暂无锚点";
                int textX = panelX + 8;
                int textY = upperContentStartY;
                guiGraphics.drawString(this.font, noResultText, textX, textY, 0x666666, false);
            }

            // 绘制下半区域文本
            if (!lowerResults.isEmpty()) {
                int maxLowerStartIndex = Math.max(0, lowerResults.size() - lowerLinesPerPage);
                int lowerStartIndex = (int)((lowerScrollOffset / 100.0) * maxLowerStartIndex);
                lowerStartIndex = Math.max(0, Math.min(lowerStartIndex, maxLowerStartIndex));

                for (int i = 0; i < lowerLinesPerPage && i + lowerStartIndex < lowerResults.size(); i++) {
                    BlockPos pos = lowerResults.get(i + lowerStartIndex);
                    int textY = lowerContentStartY + i * TEXT_LINE_HEIGHT;
                    int textX = panelX + 8;

                    String lineText = String.format("%d. [%d, %d, %d]",
                            i + lowerStartIndex + 1, pos.getX(), pos.getY(), pos.getZ());

                    guiGraphics.drawString(this.font, lineText, textX, textY, 0x333333, false);
                }
            } else {
                String noResultText = "暂无锚点";
                int textX = panelX + 8;
                int textY = lowerContentStartY;
                guiGraphics.drawString(this.font, noResultText, textX, textY, 0x666666, false);
            }
        } else if (isSearching) {
            String searchingText = "正在搜索...";
            int upperTextY = firstLineY + 20;
            guiGraphics.drawString(this.font, searchingText, panelX + 8, upperTextY, 0x666666, false);
            int lowerTextY = secondLineY + 20;
            guiGraphics.drawString(this.font, searchingText, panelX + 8, lowerTextY, 0x666666, false);
        }

        // 绘制滑条
        int scrollbarLineX = panelX + panelWidth - 4;

        // 上半区域滑条
        int textY = firstLineY;
        upperScrollbarY = textY + 6;
        upperScrollbarHeight = (upperAreaTopY + areaHeight - 5) - upperScrollbarY;
        upperScrollbarX = scrollbarLineX - 1;

        if (!upperResults.isEmpty() && upperResults.size() > upperButtonsPerPage) {
            upperScrollbarThumbY = upperScrollbarY + (int)((upperScrollOffset / 100.0) * (upperScrollbarHeight - THUMB_HEIGHT));
        } else {
            upperScrollbarThumbY = upperScrollbarY;
        }

        guiGraphics.fill(scrollbarLineX, upperScrollbarY,
                scrollbarLineX + 1, upperScrollbarY + upperScrollbarHeight,
                BORDER_COLOR);

        guiGraphics.fill(upperScrollbarX, upperScrollbarThumbY,
                upperScrollbarX + THUMB_WIDTH, upperScrollbarThumbY + THUMB_HEIGHT,
                0xFF666666);

        // 下半区域滑条
        int lowerTextY = secondLineY;
        lowerScrollbarY = lowerTextY + 6;
        lowerScrollbarHeight = (lowerAreaTopY + areaHeight - 5) - lowerScrollbarY;
        lowerScrollbarX = scrollbarLineX - 1;

        if (!lowerResults.isEmpty() && lowerResults.size() > lowerLinesPerPage) {
            lowerScrollbarThumbY = lowerScrollbarY + (int)((lowerScrollOffset / 100.0) * (lowerScrollbarHeight - THUMB_HEIGHT));
        } else {
            lowerScrollbarThumbY = lowerScrollbarY;
        }

        guiGraphics.fill(scrollbarLineX, lowerScrollbarY,
                scrollbarLineX + 1, lowerScrollbarY + lowerScrollbarHeight,
                BORDER_COLOR);

        guiGraphics.fill(lowerScrollbarX, lowerScrollbarThumbY,
                lowerScrollbarX + THUMB_WIDTH, lowerScrollbarThumbY + THUMB_HEIGHT,
                0xFF666666);

        pose.popPose();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int guiX = (this.width - 400) / 2;
        int guiY = (this.height - 225) / 2;
        closeButtonX = guiX + 400 - CLOSE_BUTTON_SIZE - 2;
        closeButtonY = guiY + 2;

        panelX = guiX + (400 * 2 / 3);
        panelY = closeButtonY + CLOSE_BUTTON_SIZE + 5;
        panelWidth = 400 / 3;

        String storageBtnText = "协议核心存储";
        int storageBtnTextWidth = this.font.width(storageBtnText);
        storageBtnWidth = storageBtnTextWidth + 20;
        storageBtnHeight = 16;
        storageBtnX = panelX - 5;
        storageBtnY = panelY + 5;

        boolean clickedStorage = mouseX >= storageBtnX && mouseX < storageBtnX + storageBtnWidth &&
                mouseY >= storageBtnY && mouseY < storageBtnY + storageBtnHeight;

        if (clickedStorage && button == 0) {
            Minecraft.getInstance().setScreen(new ShopGUI(guiType));
            return true;
        }

        boolean clickedSearch = mouseX >= searchBtnX && mouseX < searchBtnX + searchBtnWidth &&
                mouseY >= searchBtnY && mouseY < searchBtnY + searchBtnHeight;

        if (clickedSearch && button == 0 && !isSearching) {
            performSearchAsync();
            return true;
        }

        // 检查是否点击了上半区域的按钮
        if (hasSearched && !isSearching && !upperResults.isEmpty()) {
            int buttonsBottomY = storageBtnY + storageBtnHeight + 2;
            int availableHeight = (panelY + panelHeight - 5) - buttonsBottomY;
            int areaHeight = availableHeight / 2;
            int upperAreaTopY = buttonsBottomY;
            int firstLineY = upperAreaTopY + 5;

            int upperContentStartY = firstLineY + 6 + 6;
            int maxUpperStartIndex = Math.max(0, upperResults.size() - upperButtonsPerPage);
            int startIndex = (int)((upperScrollOffset / 100.0) * maxUpperStartIndex);
            startIndex = Math.max(0, Math.min(startIndex, maxUpperStartIndex));

            for (int i = 0; i < upperButtonsPerPage && i + startIndex < upperResults.size(); i++) {
                BlockPos pos = upperResults.get(i + startIndex);
                int btnY = upperContentStartY + i * BUTTON_HEIGHT;
                int btnWidth = panelWidth - 16;
                int btnX = panelX + 8;

                boolean btnHovered = mouseX >= btnX && mouseX < btnX + btnWidth &&
                        mouseY >= btnY && mouseY < btnY + BUTTON_HEIGHT;

                if (btnHovered && button == 0) {
                    openProtocolAnchorGUI(pos);
                    return true;
                }
            }
        }

        // 检查滑条点击
        if (mouseX >= upperScrollbarX && mouseX < upperScrollbarX + THUMB_WIDTH &&
                mouseY >= upperScrollbarThumbY && mouseY < upperScrollbarThumbY + THUMB_HEIGHT) {
            isDraggingUpperScroll = true;
            dragStartY = (int)mouseY;
            dragStartThumbY = upperScrollbarThumbY;
            return true;
        }

        if (mouseX >= lowerScrollbarX && mouseX < lowerScrollbarX + THUMB_WIDTH &&
                mouseY >= lowerScrollbarThumbY && mouseY < lowerScrollbarThumbY + THUMB_HEIGHT) {
            isDraggingLowerScroll = true;
            dragStartY = (int)mouseY;
            dragStartThumbY = lowerScrollbarThumbY;
            return true;
        }

        return false;
    }

    private void openProtocolAnchorGUI(BlockPos pos) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        OpenAnchorGUIPacket packet = new OpenAnchorGUIPacket(pos);
        PacketDistributor.sendToServer(packet);

        Minecraft.getInstance().setScreen(null);
    }

    private void performSearchAsync() {
        if (currentSearchTask != null && !currentSearchTask.isDone()) {
            currentSearchTask.cancel(true);
        }

        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;

        BlockPos center = player.blockPosition();
        Level level = player.level();

        isSearching = true;
        hasSearched = false;

        currentSearchTask = CompletableFuture.supplyAsync(() -> {
            List<BlockPos> upper = new ArrayList<>();
            List<BlockPos> lower = new ArrayList<>();

            int minChunkX = (center.getX() - 200) >> 4;
            int maxChunkX = (center.getX() + 200) >> 4;
            int minChunkZ = (center.getZ() - 200) >> 4;
            int maxChunkZ = (center.getZ() + 200) >> 4;

            for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
                for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
                    if (chunk == null) continue;

                    int minX = Math.max(center.getX() - 200, chunkX << 4);
                    int maxX = Math.min(center.getX() + 200, (chunkX << 4) + 15);
                    int minZ = Math.max(center.getZ() - 200, chunkZ << 4);
                    int maxZ = Math.min(center.getZ() + 200, (chunkZ << 4) + 15);
                    int minY = Math.max(center.getY() - 200, level.getMinBuildHeight());
                    int maxY = Math.min(center.getY() + 200, level.getMaxBuildHeight());

                    for (int x = minX; x <= maxX; x++) {
                        for (int z = minZ; z <= maxZ; z++) {
                            for (int y = minY; y <= maxY; y++) {
                                BlockPos pos = new BlockPos(x, y, z);
                                var blockState = chunk.getBlockState(pos);
                                var block = blockState.getBlock();

                                String blockId = block.builtInRegistryHolder().key().location().toString();
                                if (blockId.equals("arknights_endfield:protocol_anchor_core")) {
                                    double distance = Math.sqrt(center.distSqr(pos));
                                    if (distance <= 100) {
                                        upper.add(pos.immutable());
                                    } else if (distance <= 200) {
                                        lower.add(pos.immutable());
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Comparator<BlockPos> distanceComparator = (p1, p2) -> {
                double d1 = center.distSqr(p1);
                double d2 = center.distSqr(p2);
                return Double.compare(d1, d2);
            };

            upper.sort(distanceComparator);
            lower.sort(distanceComparator);

            return new Object[]{upper, lower};
        }, SEARCH_EXECUTOR).thenAcceptAsync(result -> {
            upperResults = (List<BlockPos>) result[0];
            lowerResults = (List<BlockPos>) result[1];
            hasSearched = true;
            isSearching = false;
            upperScrollOffset = 0;
            lowerScrollOffset = 0;
        }, Minecraft.getInstance()::submit);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (isDraggingUpperScroll) {
            int deltaY = (int)mouseY - dragStartY;
            int newThumbY = dragStartThumbY + deltaY;

            int minThumbY = upperScrollbarY;
            int maxThumbY = upperScrollbarY + upperScrollbarHeight - THUMB_HEIGHT;
            newThumbY = Math.max(minThumbY, Math.min(maxThumbY, newThumbY));

            upperScrollbarThumbY = newThumbY;
            if (!upperResults.isEmpty() && upperResults.size() > upperButtonsPerPage) {
                upperScrollOffset = (int)(((newThumbY - upperScrollbarY) / (float)(upperScrollbarHeight - THUMB_HEIGHT)) * 100);
            }
            return true;
        }

        if (isDraggingLowerScroll) {
            int deltaY = (int)mouseY - dragStartY;
            int newThumbY = dragStartThumbY + deltaY;

            int minThumbY = lowerScrollbarY;
            int maxThumbY = lowerScrollbarY + lowerScrollbarHeight - THUMB_HEIGHT;
            newThumbY = Math.max(minThumbY, Math.min(maxThumbY, newThumbY));

            lowerScrollbarThumbY = newThumbY;
            if (!lowerResults.isEmpty() && lowerResults.size() > lowerLinesPerPage) {
                lowerScrollOffset = (int)(((newThumbY - lowerScrollbarY) / (float)(lowerScrollbarHeight - THUMB_HEIGHT)) * 100);
            }
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        isDraggingUpperScroll = false;
        isDraggingLowerScroll = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void drawExtendedSeparator(GuiGraphics guiGraphics, String text, int areaX, int lineY, int areaWidth) {
        int textWidth = this.font.width(text);
        int textX = areaX + (areaWidth - textWidth) / 2;

        int leftLineEndX = textX - 4;
        int rightLineStartX = textX + textWidth + 4;

        int lineStartX = areaX + 5;
        int lineEndX = areaX + areaWidth - 5;

        if (lineStartX < leftLineEndX) {
            guiGraphics.fill(lineStartX, lineY, leftLineEndX, lineY + 1, BORDER_COLOR);
        }

        if (rightLineStartX < lineEndX) {
            guiGraphics.fill(rightLineStartX, lineY, lineEndX, lineY + 1, BORDER_COLOR);
        }

        guiGraphics.drawString(this.font, text, textX, lineY - 4, 0x333333, false);
    }

    @Override
    public void renderBackground(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (currentSearchTask != null && !currentSearchTask.isDone()) {
            currentSearchTask.cancel(true);
        }
        super.onClose();
    }
}