================================================================================
ETERNALLY BOUND - CODE-INTEGRATION & API-LEITFADEN (FABRIC 1.21.1)
================================================================================
HINWEIS: Die einzelnen Java-Dateien im Unterordner `src/main` des Codeberg-Repos
waren ueber die Websuche nicht direkt einsehbar. Diese Datei kombiniert daher
alle verifizierten Mod-Daten (Items, IDs, Leash-Modi) mit den konkreten
Fabric-1.21.1- & Accessories-Code-Mustern, mit denen du direkt auf das Collar,
die Data Components (Owner/Verknuepfung, Lock, Mute) und die Leash zugreifst.

--------------------------------------------------------------------------------
1. GRADLE & FABRIC.MOD.JSON EINBINDUNG
--------------------------------------------------------------------------------
// build.gradle:
repositories {
    exclusiveContent {
        forRepository {
            maven {
                name = "Modrinth"
                url = "https://api.modrinth.com/maven"
            }
        }
        filter {
            includeGroup "maven.modrinth"
        }
    }
    maven { url 'https://maven.wispforest.io/releases' }
    maven { url 'https://maven.shedaniel.me/' }
}

dependencies {
    modImplementation "maven.modrinth:hRTEKFOy:rEpCWfTB"
    modImplementation "io.wispforest:accessories-fabric:1.1.0-beta.29+1.21.1"
}

// fabric.mod.json (Optionaler oder zwingender Support):
"depends": {
  "eternally-bound": ">=1.1.0"
}
// Oder falls deine Mod auch ohne Eternally Bound laufen soll:
"suggests": {
  "eternally-bound": ">=1.1.0"
}

--------------------------------------------------------------------------------
2. REGISTRIERTE ITEMS & IDENTIFIER (MOD-ID: "eternally-bound")
--------------------------------------------------------------------------------
Laut Mod-Spezifikation fuegt Eternally Bound drei faerbbare Items hinzu:
1. Collar          -> Identifier.of("eternally-bound", "collar")
2. Jingling Collar -> Identifier.of("eternally-bound", "jingling_collar")
3. Leash           -> Identifier.of("eternally-bound", "leash")

// Pruefen, ob ein ItemStack ein Collar oder eine Leash ist (ohne Mod-Klassen):
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class EternallyBoundItems {
    public static final Identifier COLLAR_ID = Identifier.of("eternally-bound", "collar");
    public static final Identifier JINGLING_COLLAR_ID = Identifier.of("eternally-bound", "jingling_collar");
    public static final Identifier LEASH_ID = Identifier.of("eternally-bound", "leash");

    public static Item getCollarItem() {
        return Registries.ITEM.get(COLLAR_ID);
    }

    public static Item getJinglingCollarItem() {
        return Registries.ITEM.get(JINGLING_COLLAR_ID);
    }

    public static Item getLeashItem() {
        return Registries.ITEM.get(LEASH_ID);
    }

    public static boolean isAnyCollar(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Identifier id = Registries.ITEM.getId(stack.getItem());
        return id.equals(COLLAR_ID) || id.equals(JINGLING_COLLAR_ID);
    }

    public static boolean isLeash(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return Registries.ITEM.getId(stack.getItem()).equals(LEASH_ID);
    }
}

--------------------------------------------------------------------------------
3. PRUEFEN, OB EIN SPIELER EIN COLLAR TRAEGT (UEBER ACCESSORIES)
--------------------------------------------------------------------------------
Eternally Bound nutzt einen eigenen Accessory-Slot fuer das Collar. Ueber die
AccessoriesCapability kannst du den getragenen ItemStack auslesen:

import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.slot.SlotEntryReference;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import java.util.Optional;

public class EternallyBoundPlayerHelper {

    // Gibt das getragene Collar (normal oder jingling) als Optional<ItemStack> zurueck
    public static Optional<ItemStack> getWornCollar(PlayerEntity player) {
        AccessoriesCapability capability = AccessoriesCapability.get(player);
        if (capability == null) {
            return Optional.empty();
        }

        // Alle ausgeruesteten Accessories durchsuchen
        for (SlotEntryReference entry : capability.getAllEquipped()) {
            ItemStack stack = entry.stack();
            if (EternallyBoundItems.isAnyCollar(stack)) {
                return Optional.of(stack);
            }
        }
        return Optional.empty();
    }

    // Schnelle boolean-Abfrage, ob der Spieler irgendein Collar anhat
    public static boolean hasCollarEquipped(PlayerEntity player) {
        return getWornCollar(player).isPresent();
    }
}

--------------------------------------------------------------------------------
4. DATA COMPONENTS AUSLESEN (OWNER / VERKNUEPFUNG, LOCK, MUTE, WANDER RANGE)
--------------------------------------------------------------------------------
In Minecraft 1.21.1 speichert Eternally Bound Zustaende (wie die Verknuepfung
zwischen Collar und Leash, den Lock-Status, das Mute-Wort oder die Leash-Modi
Yank, Restrain, Follow, Mute, Lock) als Data Components auf dem ItemStack.

SO FINDEST DU DIE EXAKTEN COMPONENT-NAMEN IN DEINER IDE (INTELLIJ):
1. Oeffne in IntelliJ links "External Libraries" -> `eternally-bound-1.1.0+1.21.1`.
2. Gehe in das Paket `nl.enjarai.eternallybound` (bzw. Unterpakete wie `item`,
   `component`, `data`).
3. Oeffne die Klasse fuer Data Components (meist `ModComponents` oder
   `EternallyBoundComponents`).

// Beispiel, wie du die Data Components von Eternally Bound in deinem Code abfragst:
import net.minecraft.component.ComponentType;
import net.minecraft.registry.Registries;

// A) Direkt ueber die Klassen von Eternally Bound (wenn als Dependency eingebunden):
// ItemStack collarStack = getWornCollar(player).orElse(ItemStack.EMPTY);
// var linkData = collarStack.get(ModComponents.DEINE_COMPONENT); // z.B. UUID / Record

// B) Generisch ueber die Data-Component-Registry (ohne Import von Mod-Klassen):
// Du kannst dir im Debug-Modus oder per Code alle Components auf dem Collar ansehen:
public static void debugCollarComponents(ItemStack collarStack) {
    collarStack.getComponents().forEach(component -> {
        Identifier compId = Registries.DATA_COMPONENT_TYPE.getId(component.type());
        Object value = component.value();
        System.out.println("Component: " + compId + " = " + value);
    });
}

// Tipp: Sobald du mit `debugCollarComponents` oder in IntelliJ die genaue
// Component-ID (z.B. "eternally-bound:collar_data" oder "eternally-bound:locked")
// siehst, kannst du sie direkt per Registry abrufen:
@SuppressWarnings("unchecked")
public static <T> T getCustomComponent(ItemStack stack, String componentPath) {
    ComponentType<T> type = (ComponentType<T>) Registries.DATA_COMPONENT_TYPE.get(
        Identifier.of("eternally-bound", componentPath)
    );
    if (type == null) return null;
    return stack.get(type);
}

--------------------------------------------------------------------------------
5. DIE 5 LEASH-FUNKTIONEN & SPIELREGELN (REFERENZ FUER EIGENE LOGIK)
--------------------------------------------------------------------------------
Wenn du eigene Mechaniken auf die Funktionen von Eternally Bound abstimmst,
gelten laut Mod-Dokumentation folgende Regeln:
- Reichweite: Die Leash funktioniert nur innerhalb von 32 Bloecken zum Partner.
- Auswahlrad: Rechtsklick gedrueckt halten oeffnet das Modus-Rad; Linksklick
  aktiviert den gewaehlten Modus.
- Die 5 Modi:
  1. Yank:     Zieht den Collar-Traeger zum Leash-Halter.
  2. Restrain: Bindet den Traeger an einen Block (Reichweite per Shift-Scroll).
  3. Follow:   Bindet den Traeger an den Leash-Halter (Reichweite per Shift-Scroll).
  4. Mute:     Ersetzt Chat-Woerter durch ein auf dem Collar eingestelltes Wort.
  5. Lock:     Verhindert das Ausziehen des Collars und macht es Soulbound
               (faellt beim Tod nicht heraus).

--------------------------------------------------------------------------------
6. SICHERE SOFT-DEPENDENCY KAPSELUNG (FABRIC LOADER)
--------------------------------------------------------------------------------
Wenn deine Mod nicht abstuerzen soll, falls ein Spieler Eternally Bound nicht
installiert hat, lagere alle Aufrufe in eine eigene Helper-Klasse aus und rufe
sie nur innerhalb dieser Pruefung auf:

import net.fabricmc.loader.api.FabricLoader;

public class ModCompat {
    public static final boolean ETERNALLY_BOUND_LOADED =
        FabricLoader.getInstance().isModLoaded("eternally-bound");

    public static boolean isPlayerCollared(PlayerEntity player) {
        if (!ETERNALLY_BOUND_LOADED) {
            return false;
        }
        return EternallyBoundPlayerHelper.hasCollarEquipped(player);
    }
}
================================================================================
