package com.altnoir.filthdomain.client;

import com.altnoir.filthdomain.content.miasma.MiasmaExposure;
import com.altnoir.filthdomain.init.FDBlocks;
import com.altnoir.filthdomain.init.FDItems;
import com.altnoir.filthdomain.network.SkillWorkbenchPayloads;
import com.altnoir.filthdomain.network.SkillWorkbenchPayloads.State;
import com.altnoir.filthdomain.network.SkillWorkbenchPayloads.Status;
import com.mojang.blaze3d.platform.InputConstants;
import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.screen.ApricityScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.EnumMap;
import java.util.Locale;

final class SkillWorkbenchScreen extends ApricityScreen {
    private static final String TRANSLATION = "gui.poopsky_filthdomain.skills.";

    private final EnumMap<Skill, Element> cards = new EnumMap<>(Skill.class);
    private State state;
    private Skill selected = Skill.CAPACITY;
    private boolean progressPage;
    private boolean awaitingPurchase;
    private Document boundDocument;
    private long boundGeneration;

    private SkillWorkbenchScreen(State state) {
        super("poopsky_filthdomain/skills.html");
        this.state = state;
        setPauseGame(false);
        setShowDefaultBackground(false);
    }

    static void receive(State state) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || !minecraft.player.level().dimension().location().equals(state.dimension())) {
            return;
        }
        if (state.status() == Status.OPEN) {
            minecraft.setScreen(new SkillWorkbenchScreen(state));
        } else if (minecraft.screen instanceof SkillWorkbenchScreen screen
                && screen.state.pos().equals(state.pos()) && screen.state.dimension().equals(state.dimension())) {
            screen.state = state;
            screen.awaitingPurchase = false;
            screen.updateView();
        }
    }

    @Override
    protected void init() {
        super.init();
        bindDocument();
    }

    @Override
    public void tick() {
        super.tick();
        if (minecraft == null || minecraft.player == null
                || !minecraft.player.level().dimension().location().equals(state.dimension())) {
            onClose();
            return;
        }
        bindDocument();
        updateView();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (minecraft != null && minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode))) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        Document document = getLinkedDocument();
        if (!progressPage && document != null && vertical != 0.0D) {
            Element scroll = document.getElementById("skill-scroll");
            if (scroll != null) {
                var bounds = scroll.getBoundingClientRect();
                double x = mouseX / document.getViewportScaleX();
                double y = mouseY / document.getViewportScaleY();
                if (x >= bounds.left && x < bounds.right && y >= bounds.top && y < bounds.bottom) {
                    // AUI gets first chance through MouseScrolled.Pre; use the screen coordinates if it did not consume it.
                    double before = scroll.getTargetScrollTop();
                    scroll.setScrollTop(before - vertical * 50.0D);
                    if (scroll.getTargetScrollTop() != before) return true;
                }
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private void bindDocument() {
        Document document = getLinkedDocument();
        if (document == null || document.getElementById("skill-list") == null
                || (document == boundDocument && document.getRefreshGeneration() == boundGeneration)) {
            return;
        }
        boundDocument = document;
        boundGeneration = document.getRefreshGeneration();
        cards.clear();
        Element list = element("skill-list");
        list.setTextContent("");
        for (Category category : Category.values()) {
            Element group = document.createElement("section");
            group.setClassName("group panel");
            Element heading = document.createElement("h2");
            heading.setTextContent(label("group." + category.key));
            group.appendChild(heading);
            for (Skill skill : Skill.values()) {
                if (skill.category != category) continue;
                Element card = document.createElement("button");
                card.setAttribute("id", "skill-" + skill.key);
                if (skill.selectable) {
                    card.addEventListener("click", event -> {
                        selected = skill;
                        updateView();
                    });
                } else {
                    card.setAttribute("disabled", "");
                }
                cards.put(skill, card);
                group.appendChild(card);
            }
            list.appendChild(group);
        }
        bindButton("tab-skills", "tab.skills", () -> showProgress(false));
        bindButton("tab-progress", "tab.progress", () -> showProgress(true));
        bindButton("buy", "upgrade", this::purchase);
        text("title", "title");
        text("current-label", "current");
        text("next-label", "next");
        text("progress-title", "tab.progress");
        updateView();
    }

    private void showProgress(boolean enabled) {
        progressPage = enabled;
        updateView();
    }

    private void bindButton(String id, String key, Runnable action) {
        text(id, key);
        element(id).addEventListener("click", event -> action.run());
    }

    private void updateView() {
        if (boundDocument == null || boundDocument != getLinkedDocument()
                || boundDocument.getRefreshGeneration() != boundGeneration || minecraft == null || minecraft.player == null) {
            return;
        }
        LocalPlayer player = minecraft.player;
        boolean atWorkbench = canUse(player);
        int rank = state.rank();
        int maximum = MiasmaExposure.MAX_CAPACITY_LEVEL;
        int bubbles = MiasmaExposure.bubblesAtLevel(rank);
        element("tab-skills").setClassName(progressPage ? "tab" : "tab active");
        element("tab-progress").setClassName(progressPage ? "tab active" : "tab");
        element("skills-page").setClassName(progressPage ? "hidden" : "skills-page");
        element("progress-page").setClassName(progressPage ? "progress-page" : "hidden");

        if (progressPage) {
            text("progress-amount", "remaining", decimal(MiasmaExposure.remainingPoints(player)), bubbles * 2);
            text("progress-rate", "rate", decimal(MiasmaExposure.pointsPerSecond(player)));
            return;
        }

        cards.forEach((skill, card) -> {
            card.setClassName(skill == selected ? "skill button button-primary" : "skill button button-normal");
            card.setTextContent(label(skill.key) + (skill == Skill.CAPACITY ? "   " + rank + " / " + maximum : ""));
        });
        text("skill-name", selected.key);
        text("skill-scope", "dimension");
        text("description", selected.key + ".description");
        boolean capacity = selected == Skill.CAPACITY;
        element("capacity-details").setClassName(capacity ? "capacity-details" : "hidden");
        element("planned-note").setClassName(capacity ? "hidden" : "status");
        text("planned-note", "planned");
        if (!capacity) return;

        boolean maxed = rank >= maximum;
        int shards = player.getInventory().countItem(FDItems.FILTH_DOMAIN_SHARD.get());
        int cost = SkillWorkbenchPayloads.costForRank(rank);
        text("current-bubbles", "bubbles", bubbles);
        text("current-points", "points", bubbles * 2);
        text("next-bubbles", maxed ? "max_rank" : "bubbles", bubbles + 1);
        text("next-points", maxed ? "empty" : "points", (bubbles + 1) * 2);
        text("cost", maxed ? "owned" : "cost", maxed ? shards : cost, shards);

        boolean purchasable = atWorkbench && !maxed && shards >= cost && !awaitingPurchase;
        Element buy = element("buy");
        if (purchasable) buy.removeAttribute("disabled");
        else buy.setAttribute("disabled", "");
        text("buy", maxed ? "max_rank" : "upgrade");
        String status = maxed ? "empty" : !atWorkbench ? "unavailable" : awaitingPurchase ? "pending"
                : shards < cost ? "missing" : state.status() == Status.UPGRADED ? "upgraded" : "empty";
        text("purchase-status", status, Math.max(0, cost - shards));
    }

    private void purchase() {
        LocalPlayer player = minecraft.player;
        if (selected != Skill.CAPACITY || awaitingPurchase || player == null || !canUse(player)
                || state.rank() >= MiasmaExposure.MAX_CAPACITY_LEVEL
                || player.getInventory().countItem(FDItems.FILTH_DOMAIN_SHARD.get()) < SkillWorkbenchPayloads.costForRank(state.rank())) {
            return;
        }
        awaitingPurchase = true;
        PacketDistributor.sendToServer(new SkillWorkbenchPayloads.Upgrade(state.dimension(), state.pos(), state.rank()));
        updateView();
    }

    private boolean canUse(LocalPlayer player) {
        var level = player.level();
        return player.isAlive() && !player.isSpectator() && level.dimension().location().equals(state.dimension())
                && player.canInteractWithBlock(state.pos(), 0.0D) && level.hasChunkAt(state.pos())
                && level.getBlockState(state.pos()).is(FDBlocks.SKILL_WORKBENCH.get());
    }

    private Element element(String id) {
        return boundDocument.getElementById(id);
    }

    private void text(String id, String key, Object... args) {
        element(id).setTextContent(label(key, args));
    }

    private static String label(String key, Object... args) {
        return Component.translatable(TRANSLATION + key, args).getString();
    }

    private static String decimal(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private enum Category {
        MIASMA("miasma"), CULTIVATION("cultivation"), MINING("mining"), LOOT("loot");

        private final String key;

        Category(String key) {
            this.key = key;
        }
    }

    private enum Skill {
        CAPACITY(Category.MIASMA, "capacity", true),
        RESISTANCE(Category.MIASMA, "resistance", true),
        FOOD(Category.CULTIVATION, "food", false),
        ABSORPTION(Category.CULTIVATION, "absorption", false),
        MINING_SPEED(Category.MINING, "mining_speed", false),
        HAMMER_RANGE(Category.MINING, "hammer_range", false),
        CANNON_DURATION(Category.MINING, "cannon_duration", false),
        ORE_YIELD(Category.LOOT, "ore_yield", false),
        ELITE_YIELD(Category.LOOT, "elite_yield", false);

        private final Category category;
        private final String key;
        private final boolean selectable;

        Skill(Category category, String key, boolean selectable) {
            this.category = category;
            this.key = key;
            this.selectable = selectable;
        }
    }
}
