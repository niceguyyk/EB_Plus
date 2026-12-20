================================================================================
WISP FOREST ACCESSORIES API - REFERENZ & CODE-BAUSTEINE (FABRIC 1.21.1)
================================================================================

Diese Datei enthaelt die wichtigsten Klassen, Methoden, Events und Code-Beispiele,
um die Accessories-Mod (io.wispforest.accessories) in deine eigene Fabric-1.21.1-Mod
einzubinden und Items (wie z.B. das Collar aus Eternally Bound) abzufragen oder
eigene Accessories zu programmieren.

--------------------------------------------------------------------------------
1. GRADLE EINBINDUNG (build.gradle)
--------------------------------------------------------------------------------
repositories {
    maven { url 'https://maven.wispforest.io/releases' }
    maven { url 'https://maven.shedaniel.me/' }
}

dependencies {
    modImplementation "io.wispforest:accessories-fabric:1.1.0-beta.29+1.21.1"
}

--------------------------------------------------------------------------------
2. AUSGERUESTETE ITEMS ABFRAGEN (AccessoriesCapability)
--------------------------------------------------------------------------------
Paket: io.wispforest.accessories.api.AccessoriesCapability
Paket: io.wispforest.accessories.api.slot.SlotEntryReference
Paket: io.wispforest.accessories.api.AccessoriesContainer

WICHTIG: AccessoriesCapability.get(entity) kann NULL zurueckgeben, wenn das
Entity keine Accessory-Slots besitzt! Immer auf null pruefen.

// Beispiel-Klasse zum Auslesen von ausgeruesteten Accessories:
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesContainer;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AccessoryQueryHelper {

    // A) Pruefen, ob ein bestimmtes Item ausgeruestet ist (true/false)
    public static boolean hasItemEquipped(LivingEntity entity, Item targetItem) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        if (capability == null) return false;

        return capability.isEquipped(targetItem);
    }

    // B) Pruefen per Bedingung (Predicate), z.B. nach Data Component oder Item-Typ
    public static boolean hasMatchingItemEquipped(LivingEntity entity) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        if (capability == null) return false;

        return capability.isEquipped(stack -> !stack.isEmpty());
    }

    // C) Das erste gefundene ItemStack + SlotReference abrufen
    public static Optional<ItemStack> getFirstEquippedStack(LivingEntity entity, Item targetItem) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        if (capability == null) return Optional.empty();

        SlotEntryReference entry = capability.getFirstEquipped(targetItem);
        if (entry != null) {
            // entry.stack()     -> Der ausgeruestete ItemStack (fuer Data Components!)
            // entry.reference() -> Die SlotReference (Slot-Name, Index, Entity)
            return Optional.of(entry.stack());
        }
        return Optional.empty();
    }

    // D) Alle aktuell ausgeruesteten Accessories durchgehen
    public static void iterateAllEquipped(LivingEntity entity) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        if (capability == null) return;

        List<SlotEntryReference> allEquipped = capability.getAllEquipped();
        for (SlotEntryReference entry : allEquipped) {
            ItemStack stack = entry.stack();
            String slotName = entry.reference().slotName();
            int slotIndex = entry.reference().slot();
        }
    }

    // E) Gezielt auf einen bestimmten Slot-Container zugreifen (z.B. "necklace", "ring")
    public static void accessSpecificSlotContainer(LivingEntity entity, String slotType) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        if (capability == null) return;

        Map<String, AccessoriesContainer> containers = capability.getContainers();
        AccessoriesContainer container = containers.get(slotType);
        if (container != null) {
            // container.getAccessories()        -> ExpandedSimpleContainer (normale Slots)
            // container.getCosmeticAccessories()-> ExpandedSimpleContainer (kosmetische Slots)
            ItemStack stackInFirstSlot = container.getAccessories().getStack(0);
        }
    }

    // F) Pruefen, ob bereits ein anderes Exemplar ausgeruestet ist (wichtig in canEquip)
    public static boolean isDuplicateEquipped(LivingEntity entity, SlotEntryReference currentRef, Item item) {
        AccessoriesCapability capability = AccessoriesCapability.get(entity);
        if (capability == null) return false;

        return capability.isAnotherEquipped(currentRef.stack(), currentRef.reference(), item);
    }
}

--------------------------------------------------------------------------------
3. EIGENES ACCESSORY ERSTELLEN (Accessory Interface & AccessoriesAPI)
--------------------------------------------------------------------------------
Paket: io.wispforest.accessories.api.Accessory
Paket: io.wispforest.accessories.api.AccessoriesAPI
Paket: io.wispforest.accessories.api.slot.SlotReference
Paket: io.wispforest.accessories.api.DropRule

Du kannst entweder `Accessory` direkt in deiner eigenen Item-Klasse implementieren
oder es ueber `AccessoriesAPI.registerAccessory(item, accessoryInstance)` fuer ein
beliebiges (auch fremdes/Vanilla) Item registrieren.

import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.Accessory;
import io.wispforest.accessories.api.DropRule;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class CustomAccessoryItem extends Item implements Accessory {

    public CustomAccessoryItem(Settings settings) {
        super(settings);
    }

    // Wird jeden Tick aufgerufen, solange das Item ausgeruestet ist
    @Override
    public void tick(ItemStack stack, SlotReference reference) {
        // reference.entity() -> Das tragende LivingEntity (z.B. PlayerEntity)
    }

    // Wird aufgerufen, wenn das Item angelegt wird
    @Override
    public void onEquip(ItemStack stack, SlotReference reference) {
    }

    // Wird aufgerufen, wenn das Item abgelegt wird
    @Override
    public void onUnequip(ItemStack stack, SlotReference reference) {
    }

    // Bestimmt, ob das Item ueberhaupt angelegt werden darf
    @Override
    public boolean canEquip(ItemStack stack, SlotReference reference) {
        return true;
    }

    // Bestimmt, ob das Item wieder ausgezogen werden darf (z.B. fuer Curse/Lock-Effekte!)
    @Override
    public boolean canUnequip(ItemStack stack, SlotReference reference) {
        return true; // false verhindert das Ausziehen im Inventar
    }

    // Verhalten beim Tod des Traegers (z.B. Soulbound wie bei Eternally Bound Lock!)
    @Override
    public DropRule getDropRule(ItemStack stack, SlotReference reference, DamageSource source) {
        // DropRule.KEEP    -> Bleibt im Slot (Soulbound)
        // DropRule.DROP    -> Faellt auf den Boden
        // DropRule.DESTROY -> Wird zerstoert
        // DropRule.DEFAULT -> Standard-Verhalten der Gamerule
        return DropRule.DEFAULT;
    }

    // Wird aufgerufen, wenn das Entity stirbt
    @Override
    public void onDeath(ItemStack stack, SlotReference reference) {
    }

    // Wird aufgerufen, wenn das Item durch Haltbarkeit/Schaden zerbricht
    @Override
    public void onBreak(ItemStack stack, SlotReference reference) {
    }
}

// Alternative Registrierung fuer bestehende Items (in onInitialize):
// AccessoriesAPI.registerAccessory(myExistingItem, new Accessory() { ... });

--------------------------------------------------------------------------------
4. ATTRIBUTE MODIFIERS HINZUFUEGEN (z.B. +Leben, +Speed, +Ruestung)
--------------------------------------------------------------------------------
Paket: io.wispforest.accessories.api.attributes.AccessoryAttributeBuilder

In deiner Accessory-Klasse kannst du `getDynamicModifiers` ueberschreiben, um
Attribute dynamisch (je nach ItemStack / Data Components) hinzuzufuegen:

@Override
public void getDynamicModifiers(ItemStack stack, SlotReference reference, AccessoryAttributeBuilder builder) {
    // Beispiel: +2.0 maximale Gesundheit
    builder.addStackable(
        EntityAttributes.GENERIC_MAX_HEALTH,
        new EntityAttributeModifier(
            Identifier.of("deinemod", "collar_health"),
            2.0,
            EntityAttributeModifier.Operation.ADD_VALUE
        )
    );
}

--------------------------------------------------------------------------------
5. SPEZIAL-EVENTS DER ACCESSORIES API
--------------------------------------------------------------------------------
Paket: io.wispforest.accessories.api.events.*

Accessories bietet eingebaute Events, auf die du dich in `onInitialize()`
registrieren kannst:

1) AccessoryChangeCallback.EVENT
   -> Wird gefeuert, sobald sich ein Item in irgendeinem Accessory-Slot aendert
      (Anlegen, Ausziehen, Austauschen).
   Syntax:
   AccessoryChangeCallback.EVENT.register((prevStack, currentStack, reference, stateChange) -> {
       // prevStack: Vorheriges Item | currentStack: Neues Item
   });

2) AllowEntityModificationCallback.EVENT
   -> Steuert, ob ein Spieler das Accessory-Inventar eines anderen Entities
      (z.B. gezähmtes Tier oder anderer Spieler) oeffnen/bearbeiten darf.

3) AdjustAttributeModifierCallback.EVENT
   -> Erlaubt das nachtraegliche Anpassen von Attributen eines Accessories.

4) Gameplay-Spezial-Events (aus dem Paket io.wispforest.accessories.api.events.extra):
   - PiglinNeutralInducer.EVENT     -> Macht Traeger neutral gegenueber Piglins (wie Goldruestung)
   - EndermanMasked.EVENT           -> Verhindert Enderman-Aggro beim Anschauen (wie Kuerbis)
   - CanWalkOnPowderedSnow.EVENT    -> Erlaubt Laufen auf Pulverschnee (wie Lederstiefel)
   - FortuneAdjustment.EVENT        -> Erhoeht Glueck (Fortune) beim Abbauen
   - LootingAdjustment.EVENT        -> Erhoeht Pluenderung (Looting) beim Toeten von Mobs

   Beispiel fuer Piglin-Neutralitaet:
   PiglinNeutralInducer.EVENT.register((entity) -> {
       AccessoriesCapability cap = AccessoriesCapability.get(entity);
       if (cap != null && cap.isEquipped(DEIN_ITEM)) {
           return TriState.TRUE;
       }
       return TriState.DEFAULT;
   });

--------------------------------------------------------------------------------
6. DATAPACK-DATEIEN FUER SLOTS (src/main/resources/data/...)
--------------------------------------------------------------------------------
Damit ein Item in einen Slot passt, braucht es:
1) Ein Item-Tag unter:
   data/accessories/tags/item/<slotname>.json  (z.B. necklace.json, ring.json, cape.json)
   Inhalt:
   {
     "replace": false,
     "values": [
       "deinemod:dein_item_id"
     ]
   }

2) Optional eigene Slot-Typen definieren unter:
   data/deinemod/accessories/slot/<slotname>.json
   data/deinemod/accessories/entity/<entity_binding>.json

3) Optional Programmatische Unique Slots (im Java-Code):
   Paket: io.wispforest.accessories.api.UniqueSlotHandling
   UniqueSlotHandling.EVENT.register(collector -> {
       // Eigene mod-spezifische Slots per Code registrieren
   });

--------------------------------------------------------------------------------
7. CLIENT-SIDE RENDERING (3D-Modell am Spieler anzeigen)
--------------------------------------------------------------------------------
Paket: io.wispforest.accessories.api.client.AccessoriesRendererRegistry
Paket: io.wispforest.accessories.api.client.AccessoryRenderer
Paket: io.wispforest.accessories.api.client.SimpleAccessoryRenderer

In deinem ClientModInitializer (`onInitializeClient`):

// A) Standard-Item-Rendering deaktivieren (wenn das Item unsichtbar sein soll)
AccessoriesRendererRegistry.registerNoRenderer(DEIN_ITEM);

// B) Eigenen Renderer registrieren
AccessoriesRendererRegistry.registerRenderer(DEIN_ITEM, () -> new AccessoryRenderer() {
    @Override
    public <M extends LivingEntity> void render(
            ItemStack stack,
            SlotReference reference,
            MatrixStack matrices,
            EntityModel<M> model,
            VertexConsumerProvider multiBufferSource,
            int light,
            float limbSwing,
            float limbSwingAmount,
            float partialTicks,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        // Hier Modell an Koerperteil ausrichten (z.B. AccessoryRenderer.transformToModelPart)
        // und rendern
    }
});

--------------------------------------------------------------------------------
8. DATA COMPONENTS FUER ACCESSORIES (1.21.1)
--------------------------------------------------------------------------------
Paket: io.wispforest.accessories.api.components.AccessoriesDataComponents

Accessories stellt eigene Data Components bereit, die du auf beliebige ItemStacks
setzen kannst (auch per /give oder Code), z.B.:
- AccessoriesDataComponents.NESTED_ACCESSORIES
- AccessoriesDataComponents.RENDER_TRANSFORMATIONS
- AccessoriesDataComponents.CUSTOM_RENDERER
- AccessoriesDataComponents.ATTRIBUTES
- AccessoriesDataComponents.SLOT_VALIDATION

================================================================================
TIPP ZUM WEITEREN NACHSCHLAGEN IN INTELLIJ IDEA:
Oeffne unter "External Libraries" die JAR-Datei `accessories-fabric-...` und
schaue in das Paket `io.wispforest.accessories.api` – dort siehst du alle
Methoden-Signaturen im Detail.
================================================================================
