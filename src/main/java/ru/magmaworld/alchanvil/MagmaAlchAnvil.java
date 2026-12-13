package ru.magmaworld.alchanvil;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.Directional;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.entity.ExpBottleEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import java.io.File;
import java.io.IOException;
import java.util.*;

public class MagmaAlchAnvil extends JavaPlugin implements Listener {
    private NamespacedKey customKey, enchKey;
    private File blocksFile;
    private YamlConfiguration blocksConfig;
    private final Set<String> anvils = new HashSet<>();
    private final Set<String> brewers = new HashSet<>();
    private final Set<String> fFast = new HashSet<>();
    private final Set<String> fDouble = new HashSet<>();
    private final Set<String> fUltra = new HashSet<>();
    private final Map<UUID, Set<String>> selectedGrind = new HashMap<>();
    private final Map<Enchantment, Integer> limits = Map.of(
            Enchantment.EFFICIENCY, 10, Enchantment.FORTUNE, 5,
            Enchantment.UNBREAKING, 5, Enchantment.PROTECTION, 5, Enchantment.SHARPNESS, 7
    );
        private static final Map<String, String> RU_ENCH = Map.ofEntries(
            Map.entry("sharpness", "Острота"), Map.entry("smite", "Небесная кара"),
            Map.entry("bane_of_arthropods", "Бич членистоногих"), Map.entry("knockback", "Отдача"),
            Map.entry("fire_aspect", "Заговор огня"), Map.entry("looting", "Добыча"),
            Map.entry("sweeping_edge", "Разящий клинок"), Map.entry("efficiency", "Эффективность"),
            Map.entry("silk_touch", "Шёлковое касание"), Map.entry("unbreaking", "Прочность"),
            Map.entry("fortune", "Удача"), Map.entry("power", "Сила"),
            Map.entry("punch", "Откидывание"), Map.entry("flame", "Воспламенение"),
            Map.entry("infinity", "Бесконечность"), Map.entry("protection", "Защита"),
            Map.entry("fire_protection", "Огнеупорность"), Map.entry("feather_falling", "Невесомость"),
            Map.entry("blast_protection", "Взрывоустойчивость"), Map.entry("projectile_protection", "Защита от снарядов"),
            Map.entry("respiration", "Подводное дыхание"), Map.entry("aqua_affinity", "Подводник"),
            Map.entry("thorns", "Шипы"), Map.entry("depth_strider", "Подводная ходьба"),
            Map.entry("frost_walker", "Ледоход"), Map.entry("soul_speed", "Скорость души"),
            Map.entry("swift_sneak", "Проворство"), Map.entry("mending", "Починка"),
            Map.entry("vanishing_curse", "Проклятие утраты"), Map.entry("binding_curse", "Проклятие несъёмности"),
            Map.entry("loyalty", "Верность"), Map.entry("impaling", "Пронзатель"),
            Map.entry("riptide", "Тягун"), Map.entry("channeling", "Громовержец"),
            Map.entry("multishot", "Тройной выстрел"), Map.entry("quick_charge", "Быстрая перезарядка"),
            Map.entry("piercing", "Пронзающая стрела"), Map.entry("luck_of_the_sea", "Везучий рыбак"),
            Map.entry("lure", "Приманка"), Map.entry("density", "Плотность"),
            Map.entry("breach", "Прорыв"), Map.entry("wind_burst", "Порыв ветра"),
            Map.entry("auto_planter", "Авто-посадка"), Map.entry("drop_mult", "Умножение дропа"),
            Map.entry("experienced", "Опытный"), Map.entry("filter", "Фильтр"),
            Map.entry("haste", "Спешка"), Map.entry("lava_lover", "Лавоход"),
            Map.entry("lava_walker", "Хождение по лаве"), Map.entry("magnet", "Магнит"),
            Map.entry("mob_exp", "Опыт с мобов"), Map.entry("mob_magnet", "Магнит мобов"),
            Map.entry("night_vision", "Ночное зрение"), Map.entry("patron", "Покровитель"),
            Map.entry("smelter", "Плавитель"), Map.entry("speed", "Скорость"),
            Map.entry("trench", "Траншея"), Map.entry("unbreakable", "Нерушимость"),
            Map.entry("warner", "Предупреждатель"), Map.entry("wither", "Иссушение")
    );

    @Override
    public void onEnable() {
        customKey = new NamespacedKey(this, "custom_block");
        enchKey = new NamespacedKey(this, "grind_ench");
        blocksFile = new File(getDataFolder(), "blocks.yml");
        if (!blocksFile.exists()) blocksFile.getParentFile().mkdirs();
        blocksConfig = YamlConfiguration.loadConfiguration(blocksFile);
        anvils.addAll(blocksConfig.getStringList("anvils"));
        brewers.addAll(blocksConfig.getStringList("brewers"));
        fFast.addAll(blocksConfig.getStringList("fFast"));
        fDouble.addAll(blocksConfig.getStringList("fDouble"));
        fUltra.addAll(blocksConfig.getStringList("fUltra"));
        getServer().getPluginManager().registerEvents(this, this);
    }

    private String locKey(Location l) { return l.getWorld().getName() + ":" + l.getBlockX() + ":" + l.getBlockY() + ":" + l.getBlockZ(); }
    private void saveBlocks() {
        blocksConfig.set("anvils", new ArrayList<>(anvils));
        blocksConfig.set("brewers", new ArrayList<>(brewers));
        blocksConfig.set("fFast", new ArrayList<>(fFast));
        blocksConfig.set("fDouble", new ArrayList<>(fDouble));
        blocksConfig.set("fUltra", new ArrayList<>(fUltra));
        try { blocksConfig.save(blocksFile); } catch (IOException ignored) {}
    }
    private Component txt(String s, NamedTextColor c, boolean bold) {
        Component comp = Component.text(s, c).decoration(TextDecoration.ITALIC, false);
        return bold ? comp.decoration(TextDecoration.BOLD, true) : comp;
    }
        public ItemStack getCustomItem(String type) {
        return switch (type.toLowerCase()) {
            case "anvil" -> makeItem(Material.ANVIL, "Наковальня Древних", NamedTextColor.GOLD, "ANVIL",
                    List.of("• Нерушимая наковальня (без лимита 40 lvl)", "• Лимиты чар: Острота VII, Эфф. X, Удача V", "• Скрещивает зелья II и III уровней"));
            case "brewer" -> makeItem(Material.BREWING_STAND, "Алхимический котёл", NamedTextColor.LIGHT_PURPLE, "BREWER",
                    List.of("• Варит зелья в 2 раза быстрее"));
            case "furnace_fast" -> makeItem(Material.FURNACE, "Печь Скорости", NamedTextColor.AQUA, "F_FAST",
                    List.of("• Переплавляет предметы в 2 раза быстрее"));
            case "furnace_double" -> makeItem(Material.FURNACE, "Печь Изобилия", NamedTextColor.GREEN, "F_DOUBLE",
                    List.of("• Умножает переплавленный лут в ×2"));
            case "furnace_ultra" -> makeItem(Material.FURNACE, "Магматическая Печь", NamedTextColor.RED, "F_ULTRA",
                    List.of("• Плавит в 2 раза быстрее", "• Умножает переплавленный лут в ×2"));
            default -> null;
        };
    }

    private ItemStack makeItem(Material mat, String name, NamedTextColor col, String tag, List<String> loreLines) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        m.displayName(txt(name, col, true));
        m.setEnchantmentGlintOverride(true);
        List<Component> lore = new ArrayList<>();
        for (String line : loreLines) lore.add(txt(line, NamedTextColor.GRAY, false));
        m.lore(lore);
        m.getPersistentDataContainer().set(customKey, PersistentDataType.STRING, tag);
        it.setItemMeta(m);
        return it;
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String lbl, String[] args) {
        if (args.length < 3 || !args[0].equalsIgnoreCase("give")) {
            s.sendMessage(txt("/magmaalch give <игрок> <anvil|brewer|furnace_fast|furnace_double|furnace_ultra> [кол-во]", NamedTextColor.RED, false));
            return true;
        }
        Player p = Bukkit.getPlayer(args[1]);
        if (p == null) { s.sendMessage(txt("Игрок не в сети.", NamedTextColor.RED, false)); return true; }
        int amt = 1;
        if (args.length >= 4) { try { amt = Integer.parseInt(args[3]); } catch (NumberFormatException ignored) {} }
        ItemStack it = getCustomItem(args[2]);
        if (it == null) { s.sendMessage(txt("Неверный тип предмета.", NamedTextColor.RED, false)); return true; }
        it.setAmount(amt);
        p.getInventory().addItem(it);
        s.sendMessage(txt("Выдано игроку " + p.getName(), NamedTextColor.GREEN, false));
        return true;
    }

    private void giveInstantExp(Player p, int exp) {
        if (exp <= 0) return;
        List<ItemStack> eq = new ArrayList<>(Arrays.asList(p.getInventory().getArmorContents()));
        eq.add(p.getInventory().getItemInMainHand());
        eq.add(p.getInventory().getItemInOffHand());
        Collections.shuffle(eq);
        for (ItemStack item : eq) {
            if (exp <= 0) break;
            if (item != null && item.containsEnchantment(Enchantment.MENDING) && item.getItemMeta() instanceof Damageable dmg && dmg.hasDamage()) {
                int repair = Math.min(dmg.getDamage(), exp * 2);
                dmg.setDamage(dmg.getDamage() - repair);
                item.setItemMeta(dmg);
                exp -= (repair + 1) / 2;
            }
        }
        if (exp > 0) p.giveExp(exp);
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.3f, 1.2f);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExpBottle(ExpBottleEvent e) {
        if (e.getEntity().getShooter() instanceof Player p) { giveInstantExp(p, e.getExperience()); e.setExperience(0); e.setShowEffect(false); }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onOrbSpawn(EntitySpawnEvent e) {
        if (!(e.getEntity() instanceof ExperienceOrb orb)) return;
        Player nearest = null;
        double best = 36.0;
        for (Player p : orb.getWorld().getPlayers()) {
            double d = p.getLocation().distanceSquared(orb.getLocation());
            if (d < best) { best = d; nearest = p; }
        }
        if (nearest != null) { giveInstantExp(nearest, orb.getExperience()); e.setCancelled(true); }
    }

    private boolean isPotionMat(Material m) { return m == Material.POTION || m == Material.SPLASH_POTION || m == Material.LINGERING_POTION; }
    private void makePotionStackable(ItemStack it) {
        if (it == null || !isPotionMat(it.getType())) return;
        ItemMeta m = it.getItemMeta();
        if (m != null && (!m.hasMaxStackSize() || m.getMaxStackSize() < 64)) { m.setMaxStackSize(64); it.setItemMeta(m); }
    }

    @EventHandler public void onPickup(EntityPickupItemEvent e) { makePotionStackable(e.getItem().getItemStack()); }
    @EventHandler public void onInvOpen(InventoryOpenEvent e) {
        for (ItemStack it : e.getInventory().getContents()) makePotionStackable(it);
        for (ItemStack it : e.getPlayer().getInventory().getContents()) makePotionStackable(it);
    }
        @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        ItemMeta m = e.getItemInHand().getItemMeta();
        if (m == null) return;
        String t = m.getPersistentDataContainer().get(customKey, PersistentDataType.STRING);
        if (t == null) return;
        String k = locKey(e.getBlock().getLocation());
        switch (t) {
            case "ANVIL" -> anvils.add(k);
            case "BREWER" -> brewers.add(k);
            case "F_FAST" -> fFast.add(k);
            case "F_DOUBLE" -> fDouble.add(k);
            case "F_ULTRA" -> fUltra.add(k);
        }
        saveBlocks();
    }

    private boolean dropCustomBlock(Block b, boolean shouldDrop) {
        String k = locKey(b.getLocation());
        String dropType = anvils.remove(k) ? "anvil" : brewers.remove(k) ? "brewer" :
                fFast.remove(k) ? "furnace_fast" : fDouble.remove(k) ? "furnace_double" :
                fUltra.remove(k) ? "furnace_ultra" : null;
        if (dropType == null) return false;
        saveBlocks();
        if (shouldDrop) {
            if (b.getState() instanceof Container cont) {
                for (ItemStack c : cont.getInventory().getContents())
                    if (c != null && c.getType() != Material.AIR) b.getWorld().dropItemNaturally(b.getLocation(), c.clone());
                cont.getInventory().clear();
            }
            b.getWorld().dropItemNaturally(b.getLocation(), getCustomItem(dropType));
        }
        return true;
    }

    @EventHandler public void onBreak(BlockBreakEvent e) { if (dropCustomBlock(e.getBlock(), e.getPlayer().getGameMode() != GameMode.CREATIVE)) e.setDropItems(false); }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true) public void onEntityExplode(EntityExplodeEvent e) { e.blockList().removeIf(b -> { if (dropCustomBlock(b, true)) { b.setType(Material.AIR); return true; } return false; }); }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true) public void onBlockExplode(BlockExplodeEvent e) { e.blockList().removeIf(b -> { if (dropCustomBlock(b, true)) { b.setType(Material.AIR); return true; } return false; }); }
    @EventHandler public void onBrew(BrewingStartEvent e) { if (brewers.contains(locKey(e.getBlock().getLocation()))) e.setTotalBrewTime(200); }
    @EventHandler public void onFurnaceStart(FurnaceStartSmeltEvent e) { String k = locKey(e.getBlock().getLocation()); if (fFast.contains(k) || fUltra.contains(k)) e.setTotalCookTime(Math.max(1, e.getTotalCookTime() / 2)); }
    @EventHandler public void onFurnaceSmelt(FurnaceSmeltEvent e) { String k = locKey(e.getBlock().getLocation()); if (fDouble.contains(k) || fUltra.contains(k)) { ItemStack res = e.getResult(); res.setAmount(Math.min(res.getMaxStackSize(), res.getAmount() * 2)); e.setResult(res); } }

    private ItemStack pane(Material mat) {
        ItemStack it = new ItemStack(mat);
        ItemMeta m = it.getItemMeta();
        m.displayName(txt(" ", NamedTextColor.GRAY, false));
        it.setItemMeta(m);
        return it;
    }

    private Map<String, Integer> getAllItemEnchants(ItemStack target) {
        Map<String, Integer> map = new LinkedHashMap<>();
        if (target == null || target.getType() == Material.AIR) return map;
        for (var en : target.getEnchantments().entrySet()) {
            map.put("vanilla:" + en.getKey().getKey().getKey(), en.getValue());
        }
        if (target.hasItemMeta()) {
            PersistentDataContainer pdc = target.getItemMeta().getPersistentDataContainer();
            for (NamespacedKey k : pdc.getKeys()) {
                if (k.getNamespace().equals("magmaenchants")) {
                    Integer lvl = pdc.get(k, PersistentDataType.INTEGER);
                    if (lvl != null) map.put("custom:" + k.getKey(), lvl);
                }
            }
        }
        return map;
    }
        @EventHandler
    public void onGrindstoneOpen(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null || e.getClickedBlock().getType() != Material.GRINDSTONE) return;
        e.setCancelled(true);
        Player p = e.getPlayer();
        selectedGrind.put(p.getUniqueId(), new HashSet<>());
        Component title = MiniMessage.miniMessage().deserialize("<!italic><bold><gradient:#FF5500:#FFAA00>Точило</gradient></bold> <dark_gray>|</dark_gray> <gold>MagmaWorld</gold>");
        Inventory gui = Bukkit.createInventory(null, 45, title);
        refreshGrindGui(p, gui);
        p.openInventory(gui);
    }

    private void refreshGrindGui(Player p, Inventory gui) {
        ItemStack orange = pane(Material.ORANGE_STAINED_GLASS_PANE), black = pane(Material.BLACK_STAINED_GLASS_PANE);
        for (int i = 0; i < 45; i++) {
            if (i != 19) gui.setItem(i, (i < 9 || i >= 36) ? orange : black);
        }
        ItemStack target = gui.getItem(19);
        Map<String, Integer> allEnch = getAllItemEnchants(target);
        Set<String> sel = selectedGrind.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>());
        sel.removeIf(id -> !allEnch.containsKey(id));

        if (!allEnch.isEmpty()) {
            int[] slots = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24, 29, 30, 31, 32, 33};
            int idx = 0;
            List<String> diamondLines = new ArrayList<>();
            if (target.hasItemMeta() && target.getItemMeta().hasLore()) {
                for (Component line : target.getItemMeta().lore()) {
                    String plain = PlainTextComponentSerializer.plainText().serialize(line);
                    if (plain.contains("♦")) diamondLines.add(plain.replace("♦", "").trim());
                }
            }
            int customIdx = 0;
            for (var en : allEnch.entrySet()) {
                if (idx >= slots.length) break;
                String id = en.getKey();
                String rawKey = id.substring(id.indexOf(':') + 1);
                int lvl = en.getValue();
                boolean isSel = sel.contains(id);

                String displayTitle;
                if (id.startsWith("custom:") && customIdx < diamondLines.size()) {
                    displayTitle = diamondLines.get(customIdx++);
                } else {
                    displayTitle = RU_ENCH.getOrDefault(rawKey.toLowerCase(), rawKey.toUpperCase()) + " " + lvl;
                }

                ItemStack book = new ItemStack(isSel ? Material.ENCHANTED_BOOK : Material.BOOK);
                ItemMeta bm = book.getItemMeta();
                if (isSel) bm.setEnchantmentGlintOverride(true);
                bm.displayName(txt((isSel ? "[✔] Снять: " : "[✖] Оставить: ") + displayTitle, isSel ? NamedTextColor.RED : NamedTextColor.GOLD, true));
                bm.lore(List.of(txt(isSel ? "• Нажмите, чтобы отменить выбор" : "• Нажмите, чтобы выбрать для снятия", NamedTextColor.GRAY, false)));
                bm.getPersistentDataContainer().set(enchKey, PersistentDataType.STRING, id);
                book.setItemMeta(bm);
                gui.setItem(slots[idx++], book);
            }
        }
        ItemStack confirm = new ItemStack(sel.isEmpty() ? Material.RED_STAINED_GLASS_PANE : Material.LIME_CONCRETE);
        ItemMeta cm = confirm.getItemMeta();
        if (!sel.isEmpty()) cm.setEnchantmentGlintOverride(true);
        cm.displayName(txt(sel.isEmpty() ? "Положите предмет слева" : "✔ Подтвердить (" + sel.size() + ")", sel.isEmpty() ? NamedTextColor.RED : NamedTextColor.GREEN, true));
        cm.lore(List.of(txt(sel.isEmpty() ? "• Слот с левого края для предмета" : "• Нажмите, чтобы снять выбранные чары", NamedTextColor.GRAY, false)));
        confirm.setItemMeta(cm);
        gui.setItem(25, confirm);
    }

    @EventHandler
    public void onGrindClose(InventoryCloseEvent e) {
        if (!PlainTextComponentSerializer.plainText().serialize(e.getView().title()).equals("Точило | MagmaWorld")) return;
        selectedGrind.remove(e.getPlayer().getUniqueId());
        ItemStack item = e.getInventory().getItem(19);
        if (item != null && item.getType() != Material.AIR)
            e.getPlayer().getInventory().addItem(item).values().forEach(left -> e.getPlayer().getWorld().dropItemNaturally(e.getPlayer().getLocation(), left));
    }

    private void removeSelectedEnchants(ItemStack target, Set<String> sel) {
        ItemMeta meta = target.getItemMeta();
        if (meta == null) return;
        List<Component> lore = meta.hasLore() ? new ArrayList<>(meta.lore()) : new ArrayList<>();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();

        List<String> customKeysBefore = new ArrayList<>();
        for (NamespacedKey k : pdc.getKeys()) {
            if (k.getNamespace().equals("magmaenchants")) customKeysBefore.add(k.getKey());
        }
        Set<Integer> diamondIndicesToRemove = new HashSet<>();

        for (String id : sel) {
            String rawKey = id.substring(id.indexOf(':') + 1);
            if (id.startsWith("vanilla:")) {
                Enchantment ench = Registry.ENCHANTMENT.get(NamespacedKey.minecraft(rawKey));
                if (ench != null) meta.removeEnchant(ench);
            } else if (id.startsWith("custom:")) {
                int idx = customKeysBefore.indexOf(rawKey);
                if (idx != -1) diamondIndicesToRemove.add(idx);
                pdc.remove(new NamespacedKey("magmaenchants", rawKey));
            }
        }

        if (!diamondIndicesToRemove.isEmpty() && !lore.isEmpty()) {
            List<Component> newLore = new ArrayList<>();
            int diamondCounter = 0;
            for (Component line : lore) {
                String plain = PlainTextComponentSerializer.plainText().serialize(line);
                if (plain.contains("♦")) {
                    if (!diamondIndicesToRemove.contains(diamondCounter++)) newLore.add(line);
                } else {
                    newLore.add(line);
                }
            }
            meta.lore(newLore.isEmpty() ? null : newLore);
        }
        target.setItemMeta(meta);
                }
        @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvil(PrepareAnvilEvent e) {
        AnvilInventory inv = e.getInventory();
        if (inv.getLocation() == null || !anvils.contains(locKey(inv.getLocation()))) return;
        inv.setMaximumRepairCost(999999);
        ItemStack l = inv.getItem(0), r = inv.getItem(1);
        if (l == null || r == null) return;
        if (isPotionMat(l.getType()) && l.getType() == r.getType()) {
            Material potMat = l.getType();
            PotionEffectType t1 = getPotEff(l, 1), t2 = getPotEff(r, 1);
            if (t1 != null && t1.equals(t2)) {
                int c = Math.min(l.getAmount(), r.getAmount());
                e.setResult(makePot(potMat, List.of(t1), c));
                inv.setRepairCost(Math.min(39, c * 10));
                return;
            }
            PotionEffectType s1 = getPotEff(l, 2), s2 = getPotEff(r, 2);
            if (s1 != null && s2 != null && !s1.equals(s2)) {
                int c = Math.min(l.getAmount(), r.getAmount());
                e.setResult(makePot(potMat, List.of(PotionEffectType.STRENGTH, PotionEffectType.SPEED), c));
                inv.setRepairCost(Math.min(39, c * 10));
                return;
            }
        }
        ItemStack res = l.clone();
        Map<Enchantment, Integer> le = getEnch(l), re = getEnch(r);
        if (!re.isEmpty()) {
            boolean ok = false;
            int cost = 0;
            for (var en : re.entrySet()) {
                Enchantment ench = en.getKey();
                int rl = en.getValue(), ll = le.getOrDefault(ench, 0);
                if (l.getType() != Material.ENCHANTED_BOOK && !ench.canEnchantItem(l)) continue;
                int max = limits.getOrDefault(ench, ench.getMaxLevel());
                int nl = (ll == rl) ? Math.min(ll + 1, max) : Math.min(Math.max(ll, rl), max);
                if (nl > ll) { setEnch(res, ench, nl); ok = true; cost += nl * 2; }
            }
            if (ok) { e.setResult(res); inv.setRepairCost(Math.min(39, Math.max(1, cost))); return; }
        }
        if (inv.getRepairCost() >= 40) inv.setRepairCost(39);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (e.getCurrentItem() != null) makePotionStackable(e.getCurrentItem());
        Player p = (Player) e.getWhoClicked();

        if (PlainTextComponentSerializer.plainText().serialize(e.getView().title()).equals("Точило | MagmaWorld")) {
            Inventory top = e.getView().getTopInventory();
            if (e.getClickedInventory() == top && e.getSlot() != 19) {
                e.setCancelled(true);
                ItemStack clicked = e.getCurrentItem();
                if (clicked == null) return;
                if (e.getSlot() == 25) {
                    ItemStack target = top.getItem(19);
                    Set<String> sel = selectedGrind.get(p.getUniqueId());
                    if (target != null && sel != null && !sel.isEmpty()) {
                        removeSelectedEnchants(target, sel);
                        sel.clear();
                        p.playSound(p.getLocation(), Sound.BLOCK_GRINDSTONE_USE, 1f, 1f);
                        refreshGrindGui(p, top);
                    }
                    return;
                }
                if (clicked.hasItemMeta() && clicked.getItemMeta().getPersistentDataContainer().has(enchKey, PersistentDataType.STRING)) {
                    String id = clicked.getItemMeta().getPersistentDataContainer().get(enchKey, PersistentDataType.STRING);
                    if (id != null) {
                        Set<String> sel = selectedGrind.computeIfAbsent(p.getUniqueId(), k -> new HashSet<>());
                        if (!sel.add(id)) sel.remove(id);
                        p.playSound(p.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1f);
                        refreshGrindGui(p, top);
                    }
                }
                return;
            }
            Bukkit.getScheduler().runTask(this, () -> refreshGrindGui(p, top));
            return;
        }

        if (!(e.getInventory() instanceof AnvilInventory inv)) return;
        if (inv.getLocation() == null || !anvils.contains(locKey(inv.getLocation()))) return;
        Block b = inv.getLocation().getBlock();
        Bukkit.getScheduler().runTask(this, () -> {
            if (b.getType() == Material.CHIPPED_ANVIL || b.getType() == Material.DAMAGED_ANVIL) {
                if (b.getBlockData() instanceof Directional old) { Directional nd = (Directional) Material.ANVIL.createBlockData(); nd.setFacing(old.getFacing()); b.setBlockData(nd); }
                else b.setType(Material.ANVIL);
            }
        });
        if (e.getRawSlot() == 2) {
            ItemStack l = inv.getItem(0), r = inv.getItem(1), res = inv.getItem(2);
            if (l != null && r != null && res != null && isPotionMat(l.getType()) && l.getType() == r.getType()) {
                int used = res.getAmount();
                int realCost = used * 10;
                if (p.getGameMode() != GameMode.CREATIVE && p.getLevel() < realCost) return;
                e.setCancelled(true);
                if (p.getGameMode() != GameMode.CREATIVE) p.setLevel(p.getLevel() - realCost);
                if (e.isShiftClick()) p.getInventory().addItem(res.clone()); else p.setItemOnCursor(res.clone());
                l.setAmount(l.getAmount() - used); r.setAmount(r.getAmount() - used);
                inv.setItem(0, l.getAmount() > 0 ? l : null); inv.setItem(1, r.getAmount() > 0 ? r : null); inv.setItem(2, null);
                p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 1f, 1f);
            }
        }
    }

    private PotionEffectType getPotEff(ItemStack it, int amp) {
        if (!(it.getItemMeta() instanceof PotionMeta m) || m.getCustomEffects().size() > 1) return null;
        for (PotionEffect ef : m.getCustomEffects())
            if (ef.getAmplifier() == amp && (ef.getType().equals(PotionEffectType.STRENGTH) || ef.getType().equals(PotionEffectType.SPEED))) return ef.getType();
        if (amp == 1) {
            if (m.getBasePotionType() == PotionType.STRONG_STRENGTH) return PotionEffectType.STRENGTH;
            if (m.getBasePotionType() == PotionType.STRONG_SWIFTNESS) return PotionEffectType.SPEED;
        }
        return null;
    }

    private ItemStack makePot(Material mat, List<PotionEffectType> types, int amt) {
        ItemStack it = new ItemStack(mat, amt);
        PotionMeta m = (PotionMeta) it.getItemMeta();
        m.clearCustomEffects();
        m.setMaxStackSize(64);
        for (PotionEffectType t : types) m.addCustomEffect(new PotionEffect(t, 3600, 2), true);
        String prefix = mat == Material.SPLASH_POTION ? "Взрывное " : mat == Material.LINGERING_POTION ? "Туманное " : "";
        if (types.size() > 1) {
            m.setColor(Color.fromRGB(255, 170, 0));
            m.displayName(txt(prefix + "Зелье Мощности", NamedTextColor.GOLD, true));
        } else if (types.get(0).equals(PotionEffectType.STRENGTH)) {
            m.setColor(Color.fromRGB(147, 36, 35));
            m.displayName(txt(prefix + "Зелье силы III", NamedTextColor.RED, false));
        } else {
            m.setColor(Color.fromRGB(124, 175, 198));
            m.displayName(txt(prefix + "Зелье стремительности III", NamedTextColor.AQUA, false));
        }
        it.setItemMeta(m);
        return it;
    }

    private Map<Enchantment, Integer> getEnch(ItemStack it) { return (it.getItemMeta() instanceof EnchantmentStorageMeta bm) ? bm.getStoredEnchants() : it.getEnchantments(); }
    private void setEnch(ItemStack it, Enchantment e, int l) {
        if (it.getItemMeta() instanceof EnchantmentStorageMeta bm) { bm.addStoredEnchant(e, l, true); it.setItemMeta(bm); }
        else it.addUnsafeEnchantment(e, l);
    }
        }
