# Dark Mode in Jameica/Hibiscus

Diese Dokumentation beschreibt, wie der Dark Mode in Jameica (und Hibiscus)
implementiert ist, welche Probleme dabei auftreten und wie Add-on-Entwickler
ihre eigenen Ansichten/Dialoge Dark-Mode-fähig machen.

Branch: `dark-mode-refactor-clean` (Jameica, Hibiscus und Hibiscus Mashup)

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
| `gui/util/Color.java` | `BACKGROUND`/`FOREGROUND`/`WIDGET_BG`/`WIDGET_FG` lesen die Palette dynamisch statt einmalig beim Klassenladen. `COMMENT`, `BORDER`, `LINK`, `LINK_ACTIVE` werden ohne Benutzereinstellung aus der aktuellen Palette abgeleitet. `Color.invalidateCache()` leert nur den Cache — die geteilten `Color`-Objekte werden **nicht** `dispose()`d, weil Controls sie noch referenzieren (ein `dispose()` ließ sie auf die native Cocoa-Farbe zurückfallen). |
| `gui/GUI.java` | `ThemeManager.checkForThemeChange()` im Main-Loop (max. alle 500 ms). `applyThemeToShell()` (öffentlich): wendet die Palette auf **alle Shells** (Hauptfenster + Dialoge) an — Composites, Labels, `CLabel`s, `Canvas`, Tables (inkl. Header und Item-Foregrounds), Trees, Text/Combo/Spinner, `TabFolder` (inkl. Tab-Aufschriften via `setForeground`). Rekursion durchläuft zusätzlich `ScrolledComposite.getContent()` und `TabItem.getControl()` (beides taucht nicht in `getChildren()` auf). Nach jedem Theme-Wechsel, nach jedem View-Bind und nach jedem Dialog-`paint()` — plus ein zweiter Durchlauf nach 150 ms für per `asyncExec` nachträglich erzeugte Controls. Keine View-Rebinds. |
| `gui/dialogs/AbstractDialog.java` | Ruft nach `paint()` `GUI.applyThemeToShell()` auf, damit neu geöffnete Dialoge sofort in der aktuellen Palette erscheinen. |
| `gui/util/Container.java`, `Headline.java`, `LabelGroup.java`, `TabGroup.java` | Überschriften (`addHeadline`, `Headline`, `Group`-Titel) erhalten explizit `Color.FOREGROUND`/`Color.BACKGROUND`; `addHeadline` färbt sich per `ThemeListener` selbst neu. `TabGroup` setzt die Tab-Aufschriftfarbe über `TabFolder.setForeground()`. |
| `gui/parts/TitlePart.java` | View-Überschrift wird mit `Color.FOREGROUND` gezeichnet. |
| `gui/parts/TablePart.java` | Tabellen-/Header-Farben beim Erzeugen aus der Palette und per `ThemeListener` neu bei jedem Wechsel. |
| `gui/parts/ButtonArea.java` | Composite wird beim Erzeugen mit `INHERIT_NONE` + Paletten-Hintergrund gesetzt und per `ThemeListener` neu gefärbt. |
| `gui/parts/FormTextPart.java` | Hyperlink-/Textfarben per `ThemeListener` neu (Link-Farben im Dark Mode aufgehellt, auch bei gespeicherter `color.link.*`-Einstellung). |
| `gui/parts/PanelButton.java` | Hintergrund wird mit der aktuellen Palette gefüllt (das Bild ist transparent); Text mit `Color.FOREGROUND`. Canvas-Hintergrund nutzt die Palette statt `SWT.COLOR_LIST_BACKGROUND` (Cocoa-Systemfarbe, wechselt nicht mit). |
| `gui/calendar/DayRendererImpl.java`, `CalendarPart.java` | RGB-Clamping, Termin-Farben nur bei ausreichendem Kontrast, Kalender rendert per `ThemeListener` neu. |
| `lib/swt/macos-aarch64/swt.jar`, `lib/swt/macos64/swt.jar` | SWT **3.131 → 3.135** (Eclipse 4.41) — nur macOS. Mit 3.131 zeichnet Cocoa den Fenster-/Composite-Grund im Hell-Modus hellgrau statt weiß. Windows/Linux-JARs und alle anderen UI-JARs (JFace, `ui.forms`, …) bleiben im Originalstand. |

### 2.2 Hibiscus

| Bereich | Änderung |
|---|---|
| `gui/ColorUtil.java` | `chartBackground()`/`chartForeground()` (theme-abhängig). Benutzerdefinierte Umsatz-Kategorien-Farben und Soll/Haben-Farben werden im Dark Mode bei zu geringem Kontrast zum Hintergrund aufgehellt. |
| `gui/chart/BarChart.java`, `LineChart.java`, `VergleichBarChart.java` | Feste `COLOR_WHITE`/`COLOR_BLACK`/`COLOR_DARK_GRAY` durch die `ColorUtil`-Helfer ersetzt. |
| `gui/parts/UmsatzList.java`, `KontoList.java`, `EmpfaengerList.java` | Normale `Color.FOREGROUND`-Sets entfernt (native Vordergrundfarbe); semantische Farben (`COMMENT`, `ERROR`, `LINK`) bleiben. |

### 2.3 Hibiscus Mashup (`hibiscus.mashup`, Branch `dark-mode-refactor-clean`)

Gleicher Ansatz wie Jameica/Hibiscus: zentrale Theme-Helfer statt Systemfarben,
`applyThemeToShell()` nach jedem Dialog-`paint()`. Mashup hat keine eigene
Theme-Erkennung — es delegiert an Jameicas `Color`/`ThemeManager`.

| Bereich | Änderung |
|---|---|
| `org/eclipse/wb/swt/SWTResourceManager.java` | Zentrale Helfer `getThemeBackground()` / `getThemeForeground()` / `getThemeLink()` / `getThemeHoverBackground()` — delegieren an Jameicas `Color.BACKGROUND` / `Color.FOREGROUND` / `Color.LINK` bzw. `ThemeManager.getInputBackgroundRGB()` (Fallback: SWT-Systemfarbe, falls Jameica nicht verfügbar ist). |
| `gui/dialogs/AbstractDialog.java` | Ruft nach `paint()` `GUI.applyThemeToShell()` auf (wie Jameica). |
| `gui/dialogs/security/CaptchaDialog.java`, `ImageTANAuthDialog.java` | `getSystemColor(1)` (stale auf Cocoa) durch `getThemeBackground()` ersetzt. |
| `gui/dialogs/NotifyDialog.java`, `gui/wizards/AccountCreator.java` | `COLOR_LINK_FOREGROUND` durch `getThemeLink()` ersetzt (Dark-Mode-Aufhellung). Paint-Handler in `AccountCreator` nutzt `getThemeForeground()` statt `getSystemColor(1)`. |
| `gui/wizards/AccountCreator.java`, `AccountAssistantWizard.java`, `gui/controller/AccountAssistantControls.java` | Hover-/Normal-Zustände selbst gezeichneter Composite-Buttons: SWT-System-Schattenfarben (`COLOR_WIDGET_NORMAL_SHADOW` / `HIGHLIGHT_SHADOW`) durch `getThemeBackground()` / `getThemeHoverBackground()` ersetzt. |
| `gui/utils/Container.java` | Nur semantische `Color.ERROR`-Sets — unverändert. Views (`Welcome`, `License`) nutzen native Controls — unverändert. |

## 3. Die zentrale Farbarchitektur

### 3.1 `ThemeManager` (`de.willuhn.jameica.gui.util.ThemeManager`)

- **Erkennung:** `Display.isSystemDarkTheme()` (per Reflection, damit SWT-Versionen ohne die Methode nicht abstürzen), Fallback: Helligkeit von `COLOR_WIDGET_BACKGROUND`.
- **Palette (explizit, keine SWT-Systemfarben):**
  - Dunkel: Hintergrund `45/45/45`, Vordergrund `235/235/235`, Eingabefelder `65/65/65`
  - Hell: Hintergrund `255/255/255`, Vordergrund `0/0/0`, Eingabefelder `255/255/255` (im Hell-Modus keine Absetzung; im Dunkel-Modus `65/65/65`)
- **Wechsel:** `checkForThemeChange()` im `GUI.loop()` (gedrosselt auf 500 ms) → `Color.invalidateCache()` → `ThemeListener`s benachrichtigen.
- **API für Entwickler:** `isDarkMode()`, `getBackgroundRGB()`, `getForegroundRGB()`, `getInputBackgroundRGB()`, `getBorderRGB()`, `addThemeListener()` / `removeThemeListener()`.

### 3.2 `Color` (`de.willuhn.jameica.gui.util.Color`)

- Systemfarben (`BACKGROUND`, `FOREGROUND`, `WIDGET_BG`, `WIDGET_FG`, `WHITE`, `BLACK`) werden bei jedem Zugriff aktuell aus der Palette gelesen — **keine festen RGB-Werte, kein einmaliger Cache beim Klassenladen**.
- Abgeleitete Farben (`COMMENT` = Mittelwert, `BORDER` = Mischung, `LINK`/`LINK_ACTIVE` = hellblau im Dark Mode) werden nur ohne eigene Benutzereinstellung abgeleitet; benutzerdefinierte Werte in den Settings haben Vorrang.
- `getSWTColor()` cachiert pro RGB-Wert; nach einem Theme-Wechsel ruft `ThemeManager` `Color.invalidateCache()`, das den Cache leert, aber die (geteilten) `Color`-Objekte **nicht** disposed — Controls, die sie noch halten, behalten dadurch ihre Farbe.

### 3.3 `GUI.applyThemeToShell()`

Wird bei Theme-Wechsel, nach jedem `startView()` (nach `bind()`) und nach jedem Dialog-`paint()` aufgerufen und durchläuft **alle Shells** (`Display.getShells()`). Ein zweiter Durchlauf nach 150 ms (`timerExec`) fängt Controls ab, die Parts per `asyncExec` erst danach erzeugen (`TitlePart`, `NotificationPanel`, `PanelButton`).

- **Composites:** `INHERIT_NONE` + Paletten-Hintergrund (sonst ignoriert `INHERIT_FORCE` die Farbe).
- **Labels/`CLabel`s/`Canvas`:** Paletten-Hintergrund und -Vordergrund.
- **Tables:** Hintergrund, Vordergrund, Header-Farben; Item-Foregrounds werden zurückgesetzt (native Standardfarbe).
- **Trees:** Hintergrund + rekursives Zurücksetzen der `TreeItem`-Vordergrundfarben (die werden beim Erzeugen gesetzt und bleiben sonst im alten Theme).
- **Text/Combo/Spinner:** Eingabe-Füllung (`ThemeManager.getInputBackgroundRGB()`) + Paletten-Vordergrund.
- **`TabFolder`:** `setForeground()` für die Tab-Aufschriften (`TabItem` hat keine eigene Farb-API); Seiten werden über `TabItem.getControl()` durchlaufen, da sie nicht in `getChildren()` auftauchen. Ebenso `ScrolledComposite.getContent()`.
- **Buttons bleiben nativ** (sie folgen dem System-Appearance selbst).

> Die Shell-Rekursion allein ist nicht ausreichend: Controls, die ihre Farbe
> beim Erzeugen fest setzen und danach per `asyncExec` neu gezeichnet werden,
> färben sich am Erzeugungsort selbst per `ThemeListener` neu (Muster:
> `Container.addHeadline`, `TablePart`, `ButtonArea`).

## 4. Anleitung für Add-on-Entwickler

### 4.1 Grundregeln

1. **Keine festen RGB-Werte für Hintergrund/Vordergrund.** Nutze `Color.BACKGROUND` / `Color.FOREGROUND` (oder `ThemeManager.getBackgroundRGB()` / `getForegroundRGB()`).
2. **Native Controls nicht pauschal umfärben.** Buttons, Textfelder, Combos, Checkboxen lassen sich selbst über den Dark Mode — `setBackground()`/`setForeground()` darauf nur, wenn fachlich nötig.
3. **Fachliche Sonderfarben** (Fehler, Kommentare, Pflichtfelder, Links, manuell gewählte Farben) sind erlaubt — aber prüfe den Kontrast im Dark Mode (siehe 4.3).
4. **Eigene Zeichnungen** (`GC`, `Canvas`, Charts, Kalender) beim Zeichnen die Palette lesen, nicht beim Erzeugen cachen.
5. **Eigene Composites, Überschriften und Tabellen** beim Erzeugen mit `INHERIT_NONE` + `Color.BACKGROUND`/`Color.FOREGROUND` setzen **und** per `ThemeManager.ThemeListener` neu färben (siehe 4.4) — die Shell-Rekursion erreicht nicht alles zuverlässig (z. B. per `asyncExec` nachträglich erzeugte Controls). Eigene Dialoge: nach dem Zeichnen `GUI.applyThemeToShell()` aufrufen (wie `AbstractDialog.open()`).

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
- **Überschriften:** `Container.addHeadline()`, `Headline`, `LabelGroup` setzen Farben jetzt selbst (inkl. `ThemeListener`) — eigene Headline-Labels bitte analog färben und per `ThemeListener` nachziehen.
- **Dialoge:** Eigene Shells werden nur über `GUI.applyThemeToShell()` (alle Shells) oder `AbstractDialog` eingefärbt — eine Dialog-Shell, die manuell ohne diesen Aufruf erzeugt wird, bleibt im nativen Weiß.
- **Systemfarben vertrauen:** `Display.getSystemColor(...)` (z. B. `COLOR_LIST_BACKGROUND`, `COLOR_WIDGET_BACKGROUND`) folgt dem Dark Mode auf Cocoa nicht zuverlässig → immer Palette/`Color` verwenden. Ausnahme: `ThemeManager`-Erkennung nutzt die Helligkeit von `COLOR_WIDGET_BACKGROUND` nur als Fallback.

## 5. Verifikation

- **Start** in beiden Modi (hell/dunkel) ohne Neustart.
- **Theme-Wechsel in beiden Richtungen ohne Neustart und ohne Viewwechsel** (sonst verdecken zufällige Rebinds Fehler).
- Prüfen: Startseite, Kalender/Termine, Tabellen (Konten, Umsätze, Daueraufträge), Navigation, Charts, Einstellungs-Dialoge (Jameica + Hibiscus), Dialoge (z. B. Synchronisierungsoptionen, Konto-Limits) — jeweils in beiden Modi und nach Wechsel ohne Neustart.
- Builds: Jameica `(cd build && ant zip)`; Hibiscus `ant -Ddefine.jameica.dir=<jameica-build> fast`; Mashup `./mvnw -o -DskipTests -Djameica.home=<jameica-app> -Dhibiscus.home=<hibiscus-plugin> -Dswt.platform=macos-aarch64 compile`.
