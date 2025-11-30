package net.citizensnpcs.api.util;

import com.google.common.collect.Lists;
import com.google.common.io.BaseEncoding;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.event.CitizensDeserialiseMetaEvent;
import net.citizensnpcs.api.event.CitizensSerialiseMetaEvent;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.DyeColor;
import org.bukkit.FireworkEffect;
import org.bukkit.Material;
import org.bukkit.FireworkEffect.Builder;
import org.bukkit.FireworkEffect.Type;
import org.bukkit.block.Banner;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.inventory.meta.Repairable;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

public class ItemStorage {
   private static boolean SUPPORTS_1_14_API = true;
   private static boolean SUPPORTS_ATTRIBUTES = true;
   private static boolean SUPPORTS_CUSTOM_MODEL_DATA = true;

   private static void deserialiseBanner(DataKey root, Banner meta) {
      if (root.keyExists("banner.basecolor")) {
         meta.setBaseColor(DyeColor.valueOf(root.getString("banner.basecolor")));
      }

      if (root.keyExists("banner.patterns")) {
         for (DataKey sub : root.getRelative("banner.patterns").getIntegerSubKeys()) {
            Pattern pattern = new Pattern(DyeColor.valueOf(sub.getString("color")), PatternType.getByIdentifier(sub.getString("type")));
            meta.addPattern(pattern);
         }
      }
   }

   private static Iterable<Color> deserialiseColors(DataKey key) {
      List<Color> colors = Lists.newArrayList();

      for (DataKey sub : key.getIntegerSubKeys()) {
         colors.add(Color.fromRGB(sub.getInt("rgb")));
      }

      return colors;
   }

   private static Enchantment deserialiseEnchantment(String string) {
      Enchantment enchantment = null;

      if (enchantment == null) {
         enchantment = Enchantment.getByName(string);
      }

      return enchantment;
   }

   private static Map<Enchantment, Integer> deserialiseEnchantments(DataKey root, ItemStack res) {
      Map<Enchantment, Integer> enchantments = new HashMap<>();

      for (DataKey subKey : root.getSubKeys()) {
         Enchantment enchantment = deserialiseEnchantment(subKey.name());
         if (enchantment != null) {
            enchantments.put(enchantment, subKey.getInt(""));
         }
      }

      return enchantments;
   }

   private static FireworkEffect deserialiseFireworkEffect(DataKey key) {
      Builder effect = FireworkEffect.builder();
      effect.flicker(key.getBoolean("flicker"));
      effect.trail(key.getBoolean("trail"));
      effect.with(Type.valueOf(key.getString("type")));
      effect.withColor(deserialiseColors(key.getRelative("colors")));
      effect.withFade(deserialiseColors(key.getRelative("fadecolors")));
      return effect.build();
   }

   private static void deserialiseMeta(DataKey root, ItemStack res) {
      if (root.keyExists("encoded-meta")) {
         byte[] raw = BaseEncoding.base64().decode(root.getString("encoded-meta"));

         try {
            BukkitObjectInputStream inp = new BukkitObjectInputStream(new ByteArrayInputStream(raw));
            ItemMeta meta = (ItemMeta)inp.readObject();
            res.setItemMeta(meta);
            Bukkit.getPluginManager().callEvent(new CitizensDeserialiseMetaEvent(root, res));
            return;
         } catch (IOException var18) {
            var18.printStackTrace();
         } catch (ClassNotFoundException var19) {
            var19.printStackTrace();
         }
      }


       SUPPORTS_CUSTOM_MODEL_DATA = false;

      if (root.keyExists("flags")) {
         ItemMeta meta = ensureMeta(res);

         for (DataKey key : root.getRelative("flags").getIntegerSubKeys()) {
            meta.addItemFlags(new ItemFlag[]{ItemFlag.valueOf(key.getString(""))});
         }

         res.setItemMeta(meta);
      }

      if (root.keyExists("lore")) {
         ItemMeta meta = ensureMeta(res);
         List<String> lore = Lists.newArrayList();

         for (DataKey key : root.getRelative("lore").getIntegerSubKeys()) {
            lore.add(key.getString(""));
         }

         meta.setLore(lore);
         res.setItemMeta(meta);
      }

      if (root.keyExists("displayname")) {
         ItemMeta meta = ensureMeta(res);
         meta.setDisplayName(root.getString("displayname"));
         res.setItemMeta(meta);
      }

      if (root.keyExists("firework")) {
         FireworkMeta meta = ensureMeta(res);

         for (DataKey sub : root.getRelative("firework.effects").getIntegerSubKeys()) {
            meta.addEffect(deserialiseFireworkEffect(sub));
         }

         meta.setPower(root.getInt("firework.power"));
         res.setItemMeta(meta);
      }

      if (root.keyExists("book")) {
         BookMeta meta = ensureMeta(res);

         for (DataKey sub : root.getRelative("book.pages").getIntegerSubKeys()) {
            meta.addPage(new String[]{sub.getString("")});
         }

         meta.setTitle(root.getString("book.title"));
         meta.setAuthor(root.getString("book.author"));
         res.setItemMeta(meta);
      }

      if (root.keyExists("armor")) {
         LeatherArmorMeta meta = ensureMeta(res);
         meta.setColor(Color.fromRGB(root.getInt("armor.color")));
         res.setItemMeta(meta);
      }

      if (root.keyExists("map")) {
         MapMeta meta = ensureMeta(res);
         meta.setScaling(root.getBoolean("map.scaling"));
         res.setItemMeta(meta);
      }

      if (root.keyExists("blockstate")) {
         BlockStateMeta meta = ensureMeta(res);
         if (root.keyExists("blockstate.banner")) {
            Banner banner = (Banner)meta.getBlockState();
            deserialiseBanner(root.getRelative("blockstate"), banner);
            banner.update(true);
            meta.setBlockState(banner);
         }

         res.setItemMeta(meta);
      }

      if (root.keyExists("enchantmentstorage")) {
         EnchantmentStorageMeta meta = ensureMeta(res);

         for (DataKey key : root.getRelative("enchantmentstorage").getSubKeys()) {
            meta.addStoredEnchant(deserialiseEnchantment(key.name()), key.getInt(""), true);
         }

         res.setItemMeta(meta);
      }

      if (root.keyExists("skull")) {
         SkullMeta meta = ensureMeta(res);
         if (root.keyExists("skull.owner") && !root.getString("skull.owner").isEmpty()) {
            meta.setOwner(root.getString("skull.owner", ""));
         }

         if (root.keyExists("skull.texture") && !root.getString("skull.texture").isEmpty()) {
            CitizensAPI.getSkullMetaProvider().setTexture(root.getString("skull.texture", ""), meta);
         }

         res.setItemMeta(meta);
      }

      if (root.keyExists("banner")) {
         BannerMeta metax = ensureMeta(res);
         if (root.keyExists("banner.basecolor")) {
            metax.setBaseColor(DyeColor.valueOf(root.getString("banner.basecolor")));
         }

         if (root.keyExists("banner.patterns")) {
            for (DataKey sub : root.getRelative("banner.patterns").getIntegerSubKeys()) {
               Pattern pattern = new Pattern(DyeColor.valueOf(sub.getString("color")), PatternType.getByIdentifier(sub.getString("type")));
               metax.addPattern(pattern);
            }
         }

         res.setItemMeta(metax);
      }

      if (root.keyExists("potion")) {
         PotionMeta metaxx = ensureMeta(res);


         for (DataKey sub : root.getRelative("potion.effects").getIntegerSubKeys()) {
            int duration = sub.getInt("duration");
            int amplifier = sub.getInt("amplifier");
            PotionEffectType type = PotionEffectType.getByName(sub.getString("type"));
            boolean ambient = sub.getBoolean("ambient");
            metaxx.addCustomEffect(new PotionEffect(type, duration, amplifier, ambient), true);
         }

         res.setItemMeta(metaxx);
      }


       SUPPORTS_1_14_API = false;

      if (root.keyExists("repaircost") && res.getItemMeta() instanceof Repairable) {
         ItemMeta metaxx = ensureMeta(res);
         ((Repairable)metaxx).setRepairCost(root.getInt("repaircost"));
         res.setItemMeta(metaxx);
      }

      if (root.keyExists("attributes") && SUPPORTS_ATTRIBUTES) {
         ItemMeta metaxx = ensureMeta(res);


          SUPPORTS_ATTRIBUTES = false;

         res.setItemMeta(metaxx);
      }

      ItemMeta metaxx = res.getItemMeta();
      if (metaxx != null) {

         res.setItemMeta(metaxx);
      }

      Bukkit.getPluginManager().callEvent(new CitizensDeserialiseMetaEvent(root, res));
   }

   private static <T extends ItemMeta> T ensureMeta(ItemStack stack) {
      if (!stack.hasItemMeta()) {
         stack.setItemMeta(Bukkit.getServer().getItemFactory().getItemMeta(stack.getType()));
      }

      return (T)stack.getItemMeta();
   }

   public static ItemStack loadItemStack(DataKey root) {
      Material material = null;
         String raw = root.getString("type", root.getString("id"));
         if (raw == null || raw.length() == 0) {
            return null;
         }

         material = Material.matchMaterial(raw);

      if (material != null && material != Material.AIR) {
         ItemStack res = new ItemStack(material, root.getInt("amount"), (short)root.getInt("durability", root.getInt("data", 0)));
         if (root.keyExists("mdata") && res.getData() != null) {
            res.getData().setData((byte)root.getInt("mdata"));
         }

         if (root.keyExists("enchantments")) {
            Map<Enchantment, Integer> enchantments = deserialiseEnchantments(root.getRelative("enchantments"), res);
            res.addUnsafeEnchantments(enchantments);
         }

         deserialiseMeta(root.getRelative("meta"), res);
         return res;
      } else {
         return null;
      }
   }

   private static void migrateForSave(DataKey key) {
      key.removeKey("data");
      key.removeKey("id");
   }

   public static void saveItem(DataKey key, ItemStack item) {
      if (item == null) {
         item = new ItemStack(Material.AIR);
      }

      migrateForSave(key);
         key.setString("type", item.getType().name());

      key.setInt("amount", item.getAmount());
      key.setInt("durability", item.getDurability());
      if (!SpigotUtil.isUsing1_13API() && item.getData() != null) {
         key.setInt("mdata", item.getData().getData());
      } else {
         key.removeKey("mdata");
      }

      if (item.hasItemMeta()) {
         ItemMeta meta = item.getItemMeta();
         serialiseMeta(key.getRelative("meta"), meta);
      } else {
         key.removeKey("meta");
      }

      serialiseEnchantments(key.getRelative("enchantments"), item.getEnchantments());
   }

   private static void serialiseEnchantments(DataKey key, Map<Enchantment, Integer> enchantments) {
      for (Entry<Enchantment, Integer> enchantment : enchantments.entrySet()) {
         key.setInt(enchantment.getKey().getName(), enchantment.getValue());
      }
   }

   private static void serialiseMeta(DataKey key, ItemMeta meta) {
      key.removeKey("encoded-meta");
      if (meta instanceof SkullMeta) {
         serialiseSkull(key, meta);
         Bukkit.getPluginManager().callEvent(new CitizensSerialiseMetaEvent(key, meta));
      } else {
         ByteArrayOutputStream out = new ByteArrayOutputStream();

         try {
            BukkitObjectOutputStream bukkitOut = new BukkitObjectOutputStream(out);
            bukkitOut.writeObject(meta);
         } catch (IOException var5) {
            var5.printStackTrace();
         } catch (NullPointerException var6) {
            Messaging.severe("Spigot error when saving item meta");
            var6.printStackTrace();
            return;
         }

         String encoded = BaseEncoding.base64().encode(out.toByteArray());
         key.setString("encoded-meta", encoded);
         Bukkit.getPluginManager().callEvent(new CitizensSerialiseMetaEvent(key, meta));
      }
   }

   private static void serialiseSkull(DataKey key, ItemMeta meta) {

       SUPPORTS_CUSTOM_MODEL_DATA = false;

       SUPPORTS_ATTRIBUTES = false;

      key.removeKey("flags");
      int j = 0;

      for (ItemFlag flag : ItemFlag.values()) {
         if (meta.hasItemFlag(flag)) {
            key.setString("flags." + j++, flag.name());
         }
      }

      if (meta instanceof Repairable) {
         Repairable rep = (Repairable)meta;
         key.setInt("repaircost", rep.getRepairCost());
      } else {
         key.removeKey("repaircost");
      }

      if (meta.hasLore()) {
         List<String> lore = meta.getLore();
         DataKey root = key.getRelative("lore");

         for (int i = 0; i < lore.size(); i++) {
            root.setString(Integer.toString(i), lore.get(i));
         }
      } else {
         key.removeKey("lore");
      }

      if (meta.hasDisplayName()) {
         key.setString("displayname", meta.getDisplayName());
      } else {
         key.removeKey("displayname");
      }

      if (meta instanceof SkullMeta) {
         SkullMeta skull = (SkullMeta)meta;
         String texture = CitizensAPI.getSkullMetaProvider().getTexture(skull);
         if (texture == null) {
            key.removeKey("skull.texture");
         } else {
            key.setString("skull.texture", CitizensAPI.getSkullMetaProvider().getTexture(skull));
         }

         key.setString("skull.owner", skull.getOwner());
      } else {
         key.removeKey("skull");
      }
   }
}
