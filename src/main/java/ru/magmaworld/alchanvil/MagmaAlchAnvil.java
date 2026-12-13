package ru.magmaworld.alchanvil;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.Directional;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BrewingStartEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionType;
import java.io.File;
import java.io.IOException;
import java.util.*;

public class MagmaAlchAnvil extends JavaPlugin implements Listener {
    private NamespacedKey customKey;
    private File blocksFile;
    private YamlConfiguration blocksConfig;
    private final Set<String> anvils = new HashSet<>();
    private final Set<String> brewers = new HashSet<>();
    private final Set<String> fFast = new HashSet<>();
    private final Set<String> fDouble = new HashSet<>();
    private final Set<String> fUltra = new HashSet<>();
    private final Map<Enchantment, Integer> limits = Map.of(
            Enchantment.EFFICIENCY, 10, Enchantment.FORTUNE, 5,
            Enchantment.UNBREAKING, 5, Enchantment.PROTECTION, 5, Enchantment.SHARPNESS, 7
    );

    @Override
    public void onEnable() {
        customKey = new NamespacedKey(this, "custom_block");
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
                    List.of("• Нерушимая наковальня", "• Лимиты чар: Острота VII, Эфф. X, Удача V", "• Скрещивает зелья II и III уровней"));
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

    private void makePotionStackable(ItemStack it) {
        if (it == null || it.getType() != Material.POTION) return;
        ItemMeta m = it.getItemMeta();
        if (m != null && (!m.hasMaxStackSize() || m.getMaxStackSize() < 64)) {
            m.setMaxStackSize(64);
            it.setItemMeta(m);
        }
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent e) { makePotionStackable(e.getItem().getItemStack()); }

    @EventHandler
    public void onInvOpen(InventoryOpenEvent e) {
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

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Block b = e.getBlock();
        String k = locKey(b.getLocation());
        String dropType = anvils.remove(k) ? "anvil" : brewers.remove(k) ? "brewer" :
                fFast.remove(k) ? "furnace_fast" : fDouble.remove(k) ? "furnace_double" :
                fUltra.remove(k) ? "furnace_ultra" : null;
        if (dropType != null) {
            saveBlocks();
            e.setDropItems(false);
            if (e.getPlayer().getGameMode() != GameMode.CREATIVE) {
                if (b.getState() instanceof Container cont) {
                    for (ItemStack content : cont.getInventory().getContents()) {
                        if (content != null && content.getType() != Material.AIR) {
                            b.getWorld().dropItemNaturally(b.getLocation(), content.clone());
                        }
                    }
                    cont.getInventory().clear();
                }
                b.getWorld().dropItemNaturally(b.getLocation(), getCustomItem(dropType));
            }
        }
    }

    @EventHandler
    public void onBrew(BrewingStartEvent e) {
        if (brewers.contains(locKey(e.getBlock().getLocation()))) e.setTotalBrewTime(200);
    }

    @EventHandler
    public void onFurnaceStart(FurnaceStartSmeltEvent e) {
        String k = locKey(e.getBlock().getLocation());
        if (fFast.contains(k) || fUltra.contains(k)) e.setTotalCookTime(Math.max(1, e.getTotalCookTime() / 2));
    }

    @EventHandler
    public void onFurnaceSmelt(FurnaceSmeltEvent e) {
        String k = locKey(e.getBlock().getLocation());
        if (fDouble.contains(k) || fUltra.contains(k)) {
            ItemStack res = e.getResult();
            res.setAmount(Math.min(res.getMaxStackSize(), res.getAmount() * 2));
            e.setResult(res);
        }
    }
        @EventHandler(priority = EventPriority.HIGHEST)
    public void onAnvil(PrepareAnvilEvent e) {
        AnvilInventory inv = e.getInventory();
        if (inv.getLocation() == null || !anvils.contains(locKey(inv.getLocation()))) return;
        ItemStack l = inv.getItem(0), r = inv.getItem(1);
        if (l == null || r == null) return;
        if (l.getType() == Material.POTION && r.getType() == Material.POTION) {
            PotionEffectType t1 = getPotEff(l, 1), t2 = getPotEff(r, 1);
            if (t1 != null && t1.equals(t2)) {
                int c = Math.min(l.getAmount(), r.getAmount());
                e.setResult(makePot(List.of(t1), c));
                inv.setRepairCost(c * 10);
                return;
            }
            PotionEffectType s1 = getPotEff(l, 2), s2 = getPotEff(r, 2);
            if (s1 != null && s2 != null && !s1.equals(s2)) {
                int c = Math.min(l.getAmount(), r.getAmount());
                e.setResult(makePot(List.of(PotionEffectType.STRENGTH, PotionEffectType.SPEED), c));
                inv.setRepairCost(c * 10);
                return;
            }
        }
        ItemStack res = l.clone();
        Map<Enchantment, Integer> le = getEnch(l), re = getEnch(r);
        if (re.isEmpty()) return;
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
        if (ok) { e.setResult(res); inv.setRepairCost(Math.max(1, cost)); }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onClick(InventoryClickEvent e) {
        if (e.getCurrentItem() != null) makePotionStackable(e.getCurrentItem());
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
            if (l != null && r != null && res != null && l.getType() == Material.POTION && r.getType() == Material.POTION) {
                Player p = (Player) e.getWhoClicked();
                int cost = inv.getRepairCost();
                if (p.getGameMode() != GameMode.CREATIVE && p.getLevel() < cost) return;
                e.setCancelled(true);
                int used = res.getAmount();
                if (p.getGameMode() != GameMode.CREATIVE) p.setLevel(p.getLevel() - cost);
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

    private ItemStack makePot(List<PotionEffectType> types, int amt) {
        ItemStack it = new ItemStack(Material.POTION, amt);
        PotionMeta m = (PotionMeta) it.getItemMeta();
        m.clearCustomEffects();
        m.setMaxStackSize(64);
        for (PotionEffectType t : types) m.addCustomEffect(new PotionEffect(t, 3600, 2), true);
        if (types.size() > 1) {
            m.setColor(Color.fromRGB(255, 170, 0));
            m.displayName(txt("Зелье Мощности", NamedTextColor.GOLD, true));
        } else if (types.get(0).equals(PotionEffectType.STRENGTH)) {
            m.setColor(Color.fromRGB(147, 36, 35));
            m.displayName(txt("Зелье силы III", NamedTextColor.RED, false));
        } else {
            m.setColor(Color.fromRGB(124, 175, 198));
            m.displayName(txt("Зелье стремительности III", NamedTextColor.AQUA, false));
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
