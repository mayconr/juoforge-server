package com.github.mayconr.juoserver.game.item.template;

import com.github.mayconr.juoserver.game.model.DefaultAttributeMap;
import com.github.mayconr.juoserver.game.model.Direction;
import com.github.mayconr.juoserver.game.model.ItemFlag;
import com.github.mayconr.juoserver.game.model.ItemMaterial;
import com.github.mayconr.juoserver.game.model.ItemResistances;
import com.github.mayconr.juoserver.game.model.ItemLocationType;
import com.github.mayconr.juoserver.game.model.Layer;
import com.github.mayconr.juoserver.game.model.UOItemData;
import com.github.mayconr.juoserver.game.model.WeaponStyle;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.mayconr.juoserver.infrastructure.template.BaseTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ItemTemplate(String name,
                           String displayName,
                           Layer layer,
                           int modelId,
                           boolean movable,
                           int hue,
                           String stockType,
                           int basePrice,
                           List<ItemFlag> flags,
                           Map<String, Object> attr,

                           // Cotainer
                           int containerGumpId,
                           // Mount
                           String mountName,
                           // Weapon
                           Weapon weapon,
                           String script,
                           // Weight of one unit; null when the template does not declare it
                           Integer unitWeight,
                           String family,
                           // Raw material
                           Material material,
                           ItemResistances resistances,
                           // Items whose model alternates with the next one, such as weapons with two directions
                           boolean flippable)

            implements BaseTemplate {
    public ItemTemplate {
        resistances = resistances == null ? ItemResistances.NONE : resistances;
        family = family == null ? "OTHER" : family;
        attr = attr == null ? Map.of() : Map.copyOf(attr);
        flags = flags == null ? Collections.emptyList() : List.copyOf(flags);
        rejectStackableFlag(name, flags);
    }

    /** Stackability is resolved from the client tiledata of the graphic, so templates must not declare it. */
    private static void rejectStackableFlag(String name, List<ItemFlag> flags) {
        if (flags.contains(ItemFlag.STACKABLE)) {
            throw new IllegalArgumentException("Item template " + name
                    + " must not declare STACKABLE; it is resolved from the client tiledata of its modelId");
        }
    }

    /** Nullable JSON input distinguishes an omitted movable flag from explicit false. */
    @JsonCreator
    public ItemTemplate(
            @JsonProperty("name") String name,
            @JsonProperty("displayName") String displayName,
            @JsonProperty("layer") Layer layer,
            @JsonProperty("modelId") int modelId,
            @JsonProperty("movable") Boolean movable,
            @JsonProperty("hue") int hue,
            @JsonProperty("stockType") String stockType,
            @JsonProperty("basePrice") int basePrice,
            @JsonProperty("flags") List<ItemFlag> flags,
            @JsonProperty("attr") Map<String, Object> attr,
            @JsonProperty("containerGumpId") int containerGumpId,
            @JsonProperty("mountName") String mountName,
            @JsonProperty("weapon") Weapon weapon,
            @JsonProperty("script") String script,
            @JsonProperty("unitWeight") Integer unitWeight,
            @JsonProperty("family") String family,
            @JsonProperty("material") Material material,
            @JsonProperty("resistances") ItemResistances resistances,
            @JsonProperty("flippable") boolean flippable) {
        this(name, displayName, layer, modelId, movable == null || movable.booleanValue(), hue,
                stockType, basePrice, flags, attr, containerGumpId, mountName, weapon, script, unitWeight, family,
                material, resistances, flippable);
    }

    /** Creates a template that cannot be flipped. */
    public ItemTemplate(String name, String displayName, Layer layer, int modelId,
                        boolean movable, int hue, String stockType, int basePrice,
                        List<ItemFlag> flags, Map<String, Object> attr, int containerGumpId,
                        String mountName, Weapon weapon, String script, int unitWeight, String family,
                        Material material, ItemResistances resistances) {
        this(name, displayName, layer, modelId, movable, hue, stockType, basePrice,
                flags, attr, containerGumpId, mountName, weapon, script, Integer.valueOf(unitWeight), family,
                material, resistances, false);
    }

    /** Creates a template without resistance contributions. */
    public ItemTemplate(String name, String displayName, Layer layer, int modelId,
                        boolean movable, int hue, String stockType, int basePrice,
                        List<ItemFlag> flags, Map<String, Object> attr, int containerGumpId,
                        String mountName, Weapon weapon, String script, int unitWeight, String family,
                        Material material) {
        this(name, displayName, layer, modelId, movable, hue, stockType, basePrice,
                flags, attr, containerGumpId, mountName, weapon, script, unitWeight, family, material,
                ItemResistances.NONE);
    }

    /** Creates a template without raw material properties. */
    public ItemTemplate(String name, String displayName, Layer layer, int modelId,
                        boolean movable, int hue, String stockType, int basePrice,
                        List<ItemFlag> flags, Map<String, Object> attr, int containerGumpId,
                        String mountName, Weapon weapon, String script, int unitWeight, String family) {
        this(name, displayName, layer, modelId, movable, hue, stockType, basePrice,
                flags, attr, containerGumpId, mountName, weapon, script, unitWeight, family, null);
    }

    public ItemTemplate(String name, String displayName, Layer layer, int modelId,
                        boolean movable, int hue, String stockType, int basePrice,
                        List<ItemFlag> flags, Map<String, Object> attr, int containerGumpId,
                        String mountName, Weapon weapon, String script, int unitWeight) {
        this(name, displayName, layer, modelId, movable, hue, stockType, basePrice,
                flags, attr, containerGumpId, mountName, weapon, script, unitWeight, "OTHER");
    }

    public ItemTemplate(String name, String displayName, Layer layer, int modelId,
                        boolean movable, int hue, String stockType, int basePrice,
                        List<ItemFlag> flags, Map<String, Object> attr, int containerGumpId,
                        String mountName, Weapon weapon, String script) {
        this(name, displayName, layer, modelId, movable, hue, stockType, basePrice,
                flags, attr, containerGumpId, mountName, weapon, script, 0);
    }

    public ItemTemplate(String name, String displayName, Layer layer, int modelId,
                        boolean movable, int hue, String stockType, int basePrice,
                        List<ItemFlag> flags, Map<String, Object> attr, int containerGumpId,
                        String mountName, Weapon weapon) {
        this(name, displayName, layer, modelId, movable, hue, stockType, basePrice,
                flags, attr, containerGumpId, mountName, weapon, null);
    }

    public record Weapon(WeaponStyle style, BaseDamage baseDamage, int radius) { }

    public record BaseDamage(int min, int max) {}

    /**
     * Optional physical properties of a raw material; {@code null} when the item is not a material.
     *
     * @param density       mass per volume of the material
     * @param hardness      resistance to scratching and deformation
     * @param toughness     resistance to fracture under impact
     * @param magicAffinity how readily the material holds magic
     */
    public record Material(int density, int hardness, int toughness, int magicAffinity) {

        /** Converts the template material into the material carried by an item instance. */
        public ItemMaterial toItemMaterial() {
            return new ItemMaterial(density, hardness, toughness, magicAffinity);
        }
    }

    /** Item instance material derived from this template; {@code null} when the template has none. */
    private ItemMaterial itemMaterial() {
        return material == null ? null : material.toItemMaterial();
    }

    public UOItemData toData(int serialId) {
        final var data = new UOItemData();
        data.setId(UUID.randomUUID());
        data.setTemplate(name);
        data.setSerialId(serialId);
        data.setModelId(modelId);
        data.setX(0);
        data.setY(0);
        data.setZ(0);
        data.setName(name);
        data.setDisplayName(displayName);
        data.setPersistentAttrMap(new DefaultAttributeMap(attr));
        data.setLayer(layer);
        data.setAmount(1);
        data.setUnitWeight(unitWeight == null ? 0 : unitWeight);
        data.setMaterial(itemMaterial());
        data.setResistances(resistances);
        data.setHue(hue);
        data.setMovable(movable);
        data.setHidden(false);
        data.setDirection(Direction.NORTH);
        data.setFlags(new ArrayList<>(flags));
        data.setContainerGumpId(containerGumpId);
        data.setLocationType(ItemLocationType.ORPHAN);
        return data;
    }
}
