package com.ejemplo.tiendaplugin;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TiendaPlugin extends JavaPlugin implements Listener {

    private Economy econ = null;
    private final Map<String, List<Material>> categorias = new HashMap<>();

    private static final Set<String> ITEMS_GRANJA_EXTRA = Set.of(
            "WHEAT", "SUGAR_CANE", "BAMBOO", "CACTUS", "KELP", "DRIED_KELP_BLOCK",
            "COCOA_BEANS", "NETHER_WART", "BROWN_MUSHROOM", "RED_MUSHROOM",
            "PUMPKIN", "CARVED_PUMPKIN", "MELON", "HAY_BLOCK", "HONEYCOMB",
            "HONEY_BLOCK", "HONEYCOMB_BLOCK", "EGG", "MILK_BUCKET", "BONE_MEAL",
            "SWEET_BERRIES", "GLOW_BERRIES"
    );

    @Override
    public void onEnable() {
        if (!setupEconomy()) {
            getLogger().severe("¡No se encontró Vault o un plugin de economía! Desactivando TiendaPlugin...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        saveDefaultConfig();
        cargarCategorias();
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("TiendaPlugin activado con construcción, comidas y granja.");
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        econ = rsp.getProvider();
        return econ != null;
    }

    private void cargarCategorias() {
        List<Material> madera = new ArrayList<>();
        List<Material> lanas = new ArrayList<>();
        List<Material> concreto = new ArrayList<>();
        List<Material> cemento = new ArrayList<>();
        List<Material> vidrio = new ArrayList<>();
        List<Material> camas = new ArrayList<>();
        List<Material> granja = new ArrayList<>();

        for (Material mat : Material.values()) {
            if (!mat.isItem() || mat.isLegacy()) continue;
            String n = mat.name();

            if (esMadera(n)) {
                madera.add(mat);
            } else if (n.endsWith("_WOOL")) {
                lanas.add(mat);
            } else if (n.endsWith("_CONCRETE")) {
                concreto.add(mat);
            } else if (n.endsWith("_CONCRETE_POWDER")) {
                cemento.add(mat);
            } else if (n.equals("GLASS") || n.endsWith("_STAINED_GLASS") || n.equals("GLASS_PANE") || n.endsWith("_STAINED_GLASS_PANE")) {
                vidrio.add(mat);
            } else if (n.endsWith("_BED")) {
                camas.add(mat);
            } else if (esComidaOGranja(mat)) {
                granja.add(mat);
            }
        }

        categorias.put("MADERA", madera);
        categorias.put("LANAS", lanas);
        categorias.put("CONCRETO", concreto);
        categorias.put("CEMENTO", cemento);
        categorias.put("VIDRIO", vidrio);
        categorias.put("CAMAS", camas);
        categorias.put("GRANJA", granja);
    }

    private boolean esMadera(String n) {
        if (n.endsWith("_LOG") || n.endsWith("_WOOD") || n.endsWith("_STEM") || n.endsWith("_HYPHAE")
                || n.endsWith("_PLANKS") || n.equals("BAMBOO_BLOCK") || n.equals("STRIPPED_BAMBOO_BLOCK")) {
            return true;
        }
        String[] tiposMadera = {"OAK", "SPRUCE", "BIRCH", "JUNGLE", "ACACIA", "DARK_OAK", "MANGROVE", "CHERRY", "CRIMSON", "WARPED", "PALE_OAK"};
        for (String t : tiposMadera) {
            if (n.startsWith(t + "_STAIRS") || n.startsWith(t + "_SLAB")) return true;
        }
        return false;
    }

    private boolean esComidaOGranja(Material mat) {
        String n = mat.name();
        if (n.equals("ROTTEN_FLESH") || n.equals("SPIDER_EYE") || n.equals("PUFFERFISH") || n.equals("POISONOUS_POTATO")
                || n.equals("ENCHANTED_GOLDEN_APPLE") || n.equals("CHORUS_FRUIT") || n.equals("OMINOUS_BOTTLE")) {
            return false;
        }
        return mat.isEdible() || n.endsWith("_SEEDS") || ITEMS_GRANJA_EXTRA.contains(n);
    }

    private String obtenerClavePrecio(Material mat) {
        String n = mat.name();
        if (n.endsWith("_LOG") || n.endsWith("_WOOD") || n.endsWith("_STEM") || n.endsWith("_HYPHAE") || n.contains("BAMBOO_BLOCK")) return "troncos";
        if (n.endsWith("_PLANKS")) return "maderas";
        if (n.endsWith("_STAIRS")) return "escaleras";
        if (n.endsWith("_SLAB")) return "slabs";
        if (n.endsWith("_WOOL")) return "lanas";
        if (n.endsWith("_CONCRETE")) return "concreto";
        if (n.endsWith("_CONCRETE_POWDER")) return "cemento";
        if (n.contains("GLASS")) return "vidrio";
        if (n.endsWith("_BED")) return "camas";
        if (mat.isEdible()) return "comida";
        if (n.endsWith("_SEEDS") || ITEMS_GRANJA_EXTRA.contains(n)) return "granja";
        return null;
    }

    private double getPrecioCompra(Material mat) {
        String clave = obtenerClavePrecio(mat);
        if (clave == null) return -1;
        return getConfig().getDouble("precios." + clave + ".compra", -1);
    }

    private double getPrecioVenta(Material mat) {
        String clave = obtenerClavePrecio(mat);
        if (clave == null) return -1;
        return getConfig().getDouble("precios." + clave + ".venta", -1);
    }

    private String color(String t) {
        return ChatColor.translateAlternateColorCodes('&', t);
    }

    private ItemStack crearBoton(Material mat, String nombre, String... lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(color(nombre));
            List<String> lista = new ArrayList<>();
            for (String l : lore) lista.add(color(l));
            meta.setLore(lista);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void abrirMenuPrincipal(Player player) {
        Inventory inv = Bukkit.createInventory(null, 27, color(getConfig().getString("titulo-menu", "&8&lTienda del Servidor")));
        inv.setItem(10, crearBoton(Material.OAK_LOG, "&6&lTroncos, Maderas, Escaleras y Slabs", "&7Clic para abrir esta categoría"));
        inv.setItem(11, crearBoton(Material.RED_WOOL, "&f&lLanas de Colores", "&7Clic para abrir esta categoría"));
        inv.setItem(12, crearBoton(Material.LIGHT_BLUE_CONCRETE, "&b&lConcreto de Colores", "&7Clic para abrir esta categoría"));
        inv.setItem(13, crearBoton(Material.YELLOW_CONCRETE_POWDER, "&e&lCemento (Polvo)", "&7Clic para abrir esta categoría"));
        inv.setItem(14, crearBoton(Material.GLASS, "&3&lVidrios y Paneles", "&7Clic para abrir esta categoría"));
        inv.setItem(15, crearBoton(Material.RED_BED, "&c&lCamas de Colores", "&7Clic para abrir esta categoría"));
        inv.setItem(16, crearBoton(Material.GOLDEN_CARROT, "&a&lComidas y Granja", "&7Clic para abrir esta categoría"));
        player.openInventory(inv);
    }

    private void abrirCategoria(Player player, String cat, int pagina) {
        List<Material> lista = categorias.getOrDefault(cat, new ArrayList<>());
        int porPagina = 45;
        int totalPaginas = Math.max(1, (int) Math.ceil((double) lista.size() / porPagina));
        pagina = Math.max(1, Math.min(pagina, totalPaginas));

        Inventory inv = Bukkit.createInventory(null, 54, ChatColor.DARK_GRAY + "Tienda: " + cat + " #" + pagina);

        int inicio = (pagina - 1) * porPagina;
        int fin = Math.min(inicio + porPagina, lista.size());

        for (int i = inicio; i < fin; i++) {
            Material mat = lista.get(i);
            double compra = getPrecioCompra(mat);
            double venta = getPrecioVenta(mat);

            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                List<String> lore = new ArrayList<>();
                lore.add(ChatColor.GRAY + "-------------------");
                lore.add(ChatColor.GREEN + "Compra (1x): " + ChatColor.WHITE + "$" + compra);
                lore.add(ChatColor.GREEN + "Compra (64x): " + ChatColor.WHITE + "$" + (compra * 64));
                lore.add(ChatColor.YELLOW + "Venta (1x): " + ChatColor.WHITE + "$" + venta);
                lore.add(ChatColor.GRAY + "-------------------");
                lore.add(ChatColor.AQUA + "Clic Izquierdo: Comprar 1");
                lore.add(ChatColor.AQUA + "Clic Derecho: Comprar 64");
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            inv.setItem(i - inicio, item);
        }

        if (pagina > 1) {
            inv.setItem(45, crearBoton(Material.ARROW, "&e<- Página Anterior"));
        }
        inv.setItem(49, crearBoton(Material.BARRIER, "&cVolver al Menú Principal"));
        if (pagina < totalPaginas) {
            inv.setItem(53, crearBoton(Material.ARROW, "&ePágina Siguiente ->"));
        }

        player.openInventory(inv);
    }

    @EventHandler
    public void alClickTienda(InventoryClickEvent event) {
        String titulo = event.getView().getTitle();
        String tituloPrincipal = color(getConfig().getString("titulo-menu", "&8&lTienda del Servidor"));
