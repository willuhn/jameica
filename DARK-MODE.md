# Dark Mode in Jameica/Hibiscus

Diese Dokumentation beschreibt, wie der Dark Mode in Jameica (und Hibiscus)
implementiert ist, welche Probleme dabei auftreten und wie Add-on-Entwickler
ihre eigenen Ansichten/Dialoge Dark-Mode-fähig machen.

Branch: `dark-mode-refactor-clean` (Jameica und Hibiscus)

---

## 1. Grundprinzip

> **Native SWT-Controls möglichst unverändert lassen. Explizite Farben nur
> dort verwenden, wo Jameica selbst zeichnet oder eine fachliche Sonderfarbe
> benötigt.**

Das allein reicht nicht: Auf macOS (Cocoa) folgen SWT-Systemfarben dem
Dark Mode nicht zuverlässig, und bereits erzeugte Controls behalten ihre
Farben bei einem Laufzeitwechsel. Deshalb gibt es eine zentrale
Theme-/Farblogik und einen kontrollierten Refresh bei Theme-Wechseln.

## 2. Was wurde geändert?

### 2.1 Jameica

| Bereich | Änderung |
|---|---|
| `Main.java` | Vor dem ersten `Display`-Erzeugen: `org.eclipse.swt.display.useSystemTheme=true` setzen. Ohne diese Property bleibt SWT auf Cocoa im Light-Appearance (Systemfarben hell, native Controls dunkel). |
| `gui/util/ThemeManager.java` (neu) | Zentrale, plattformübergreifende Theme-Erkennung und Palette (siehe Abschnitt 3). |
| `gui/util/Color.java` | `BACKGROUND`/`FOREGROUND`/`WIDGET_BG`/`WIDGET_FG` lesen die Palette dynamisch statt einmalig beim Klassenladen. `COMMENT`, `BORDER`, `LINK`, `LINK_ACTIVE` werden ohne Benutzereinstellung aus der aktuellen Palette abgeleitet. `Color.invalidateCache()` gibt gecachte SWT-Farben kontrolliert frei. |
| `gui/GUI.java` | `ThemeManager.checkForThemeChange()` im Main-Loop (max. alle 500 ms). `applyThemeToShell()`: wendet die Palette auf Composites, Labels, `CLabel`s, Tables (inkl. Header und Item-Foregrounds), Trees, Text/Combo/Spinner an — nach jedem Theme-Wechsel **und nach jedem View-Bind**. Keine View-Rebinds, keine Timer-Nachläufe. |
| `gui/util/Container.java`, `Headline.java`, `LabelGroup.java`, `TabGroup.java` | Überschriften (`addHeadline`, `Headline`, `Group`-Titel) erhalten explizit `Color.FOREGROUND`/`Color.BACKGROUND`. |
| `gui/parts/TitlePart.java` | View-Überschrift wird mit `Color.FOREGROUND` gezeichnet. |
| `gui/parts/PanelButton.java` | Hintergrund wird mit der aktuellen Palette gefüllt (das Bild ist transparent); Text mit `Color.FOREGROUND`. |
| `gui/calendar/DayRendererImpl.java`, `CalendarPart.java` | RGB-Clamping, Termin-Farben nur bei ausreichendem Kontrast, Kalender rendert per `ThemeListener` neu. |
| `lib/swt/macos-aarch64/swt.jar`, `lib/swt/macos64/swt.jar` | SWT **3.131 → 3.135** (Eclipse 4.41) — nur macOS. Mit 3.131 zeichnet Cocoa den Fenster-/Composite-Grund im Hell-Modus hellgrau statt weiß. Windows/Linux-JARs und alle anderen UI-JARs (JFace, `ui.forms`, …) bleiben im Originalstand. |

### 2.2 Hibiscus

| Bereich | Änderung |
|---|---|
| `gui/ColorUtil.java` | `chartBackground()`/`chartForeground()` (theme-abhängig). Benutzerdefinierte Umsatz-Kategorien-Farben und Soll/Haben-Farben werden im Dark Mode bei zu geringem Kontrast zum Hintergrund aufgehellt. |
| `gui/chart/BarChart.java`, `LineChart.java`, `VergleichBarChart.java` | Feste `COLOR_WHITE`/`COLOR_BLACK`/`COLOR_DARK_GRAY` durch die `ColorUtil`-Helfer ersetzt. |
| `gui/parts/UmsatzList.java`, `KontoList.java`, `EmpfaengerList.java` | Normale `Color.FOREGROUND`-Sets entfernt (native Vordergrundfarbe); semantische Farben (`COMMENT`, `ERROR`, `LINK`) bleiben. |

## 3. Die zentrale Farbarchitektur

### 3.1 `ThemeManager` (`de.willuhn.jameica.gui.util.ThemeManager`)

- **Erkennung:** `Display.isSystemDarkTheme()` (per Reflection, damit SWT-Versionen ohne die Methode nicht abstürzen), Fallback: Helligkeit von `COLOR_WIDGET_BACKGROUND`.
- **Palette (explizit, keine SWT-Systemfarben):**
  - Dunkel: Hintergrund `45/45/45`, Vordergrund `235/235/235`, Eingabefelder `65/65/65`
  - Hell: Hintergrund `255/255/255`, Vordergrund `0/0/0`, Eingabefelder `242/242/242`
- **Wechsel:** `checkForThemeChange()` im `GUI.loop()` (gedrosselt auf 500 ms) → `Color.invalidateCache()` → `ThemeListener`s benachrichtigen.
- **API für Entwickler:** `isDarkMode()`, `getBackgroundRGB()`, `getForegroundRGB()`, `getInputBackgroundRGB()`, `getBorderRGB()`, `addThemeListener()` / `removeThemeListener()`.

### 3.2 `Color` (`de.willuhn.jameica.gui.util.Color`)

- Systemfarben (`BACKGROUND`, `FOREGROUND`, `WIDGET_BG`, `WIDGET_FG`, `WHITE`, `BLACK`) werden bei jedem Zugriff aktuell aus der Palette gelesen — **keine festen RGB-Werte, kein einmaliger Cache beim Klassenladen**.
- Abgeleitete Farben (`COMMENT` = Mittelwert, `BORDER` = Mischung, `LINK`/`LINK_ACTIVE` = hellblau im Dark Mode) werden nur ohne eigene Benutzereinstellung abgeleitet; benutzerdefinierte Werte in den Settings haben Vorrang.
- `getSWTColor()` cachiert pro RGB-Wert; nach einem Theme-Wechsel ruft `ThemeManager` `Color.invalidateCache()`.

### 3.3 `GUI.applyThemeToShell()`

Wird bei Theme-Wechsel und nach jedem `startView()` (nach `bind()`) aufgerufen und durchläuft die Shell rekursiv:

- **Composites:** `INHERIT_NONE` + Paletten-Hintergrund (sonst ignoriert `INHERIT_FORCE` die Farbe).
- **Labels/`CLabel`s:** Paletten-Hintergrund und -Vordergrund.
- **Tables:** Hintergrund, Vordergrund, Header-Farben; Item-Foregrounds werden zurückgesetzt (native Standardfarbe).
- **Trees:** Hintergrund + rekursives Zurücksetzen der `TreeItem`-Vordergrundfarben (die werden beim Erzeugen gesetzt und bleiben sonst im alten Theme).
- **Text/Combo/Spinner:** abgesetzte Eingabe-Füllung + Paletten-Vordergrund.
- **Buttons bleiben nativ** (sie folgen dem System-Appearance selbst).

## 4. Anleitung für Add-on-Entwickler

### 4.1 Grundregeln

1. **Keine festen RGB-Werte für Hintergrund/Vordergrund.** Nutze `Color.BACKGROUND` / `Color.FOREGROUND` (oder `ThemeManager.getBackgroundRGB()` / `getForegroundRGB()`).
2. **Native Controls nicht pauschal umfärben.** Buttons, Textfelder, Combos, Checkboxen lassen sich selbst über den Dark Mode — `setBackground()`/`setForeground()` darauf nur, wenn fachlich nötig.
3. **Fachliche Sonderfarben** (Fehler, Kommentare, Pflichtfelder, Links, manuell gewählte Farben) sind erlaubt — aber prüfe den Kontrast im Dark Mode (siehe 4.3).
4. **Eigene Zeichnungen** (`GC`, `Canvas`, Charts, Kalender) beim Zeichnen die Palette lesen, nicht beim Erzeugen cachen.

### 4.2 Beispiele

```java
// OK: dynamisch, theme-fähig
label.setForeground(Color.FOREGROUND.getSWTColor());
label.setBackground(Color.BACKGROUND.getSWTColor());

// OK: fachliche Sonderfarbe
label.setForeground(Color.ERROR.getSWTColor());

// NICHT OK: fester Wert, bricht im Dark Mode
label.setForeground(new Color(display, 0, 0, 0));
label.setBackground(new Color(display, 255, 255, 255));
```

```java
// Eigene Zeichnung: Farbe beim Zeichnen holen, nicht beim Erzeugen
canvas.addPaintListener(e -> {
  e.gc.setBackground(new Color(display, ThemeManager.getBackgroundRGB()));
  e.gc.setForeground(new Color(display, ThemeManager.getForegroundRGB()));
  // ...
});
```

### 4.3 Kontrast prüfen

Farbige Inhalte (z. B. Termin-Farben, Kategorie-Farben, Chart-Serien) nur verwenden, wenn sie gegen den aktuellen Hintergrund ausreichend Kontrast haben; sonst auf `Color.FOREGROUND` ausweichen. Muster aus `DayRendererImpl` / `ColorUtil`:

```java
double luminance(RGB rgb) {
  return 0.2126 * rgb.red + 0.7152 * rgb.green + 0.0722 * rgb.blue;
}
// |luminance(fg) - luminance(bg)| >= 60  →  verwendbar
```

### 4.4 Bei Theme-Wechsel neu zeichnen

Custom-Draw-Controls registrieren sich beim `ThemeManager`:

```java
ThemeManager.addThemeListener(new ThemeManager.ThemeListener() {
  public void themeChanged(boolean darkMode) {
    if (!parent.isDisposed()) refresh(); // nur neu zeichnen, kein Rebind
  }
});
```

### 4.5 Häufige Fehlerquellen (aus der Praxis)

- **Schwarze/graue Ränder:** Controls, die beim Erzeugen im anderen Theme eine Farbe bekommen haben und nie aktualisiert werden.
- **Unsichtbare Texte:** `TreeItem`/`TableItem`-Foregrounds werden beim Erzeugen gesetzt und bleiben im alten Theme stehen → bei Theme-Wechsel zurücksetzen (siehe `GUI.applyThemeToShell`).
- **`INHERIT_FORCE`:** Composites mit `INHERIT_FORCE` ignorieren explizite Hintergrundfarben.
- **Überschriften:** `Container.addHeadline()`, `Headline`, `LabelGroup` setzen Farben jetzt selbst — eigene Headline-Labels bitte analog mit `Color.FOREGROUND`/`Color.BACKGROUND` färben.
- **Systemfarben vertrauen:** `Display.getSystemColor(...)` folgt dem Dark Mode auf Cocoa nicht zuverlässig → immer Palette/`Color` verwenden.

## 5. Verifikation

- **Start** in beiden Modi (hell/dunkel) ohne Neustart.
- **Theme-Wechsel in beiden Richtungen ohne Neustart und ohne Viewwechsel** (sonst verdecken zufällige Rebinds Fehler).
- Prüfen: Startseite, Kalender/Termine, Tabellen (Konten, Umsätze, Daueraufträge), Navigation, Charts, Einstellungs-Dialoge (Jameica + Hibiscus).
- Builds: Jameica `(cd build && ant zip)`; Hibiscus `ant -Ddefine.jameica.dir=<jameica-build> fast`.
