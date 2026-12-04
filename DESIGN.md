# BugList – auswählbare Designs

## Produkt und Bestand

BugList ist eine lokale, verschlüsselte Schuldverwaltung. Beträge, Zahlungsrichtung und Aktionen haben Vorrang. Die gebündelten Schriften Oswald, Roboto Condensed und Bebas Neue bleiben Teil der Identität. Bestehende Installationen starten weiterhin mit Cyan. Das Design wird getrennt von den Finanzdaten in DataStore gespeichert.

## Varianten

| Design | Oberfläche | Bewegung |
| --- | --- | --- |
| Cyan | Bisheriges Navy/Cyan, vertraute Bilanzdarstellung | Holo-Prisma mit räumlichen Facetten und Lichtkern |
| Orbit | Tiefes Violett, neue Bilanzkarte | Ringplanet mit perspektivischen Umlaufbahnen und Lichtmond |
| Gold | Graphit und warmes Gold, neue Bilanzkarte | Solarkompass mit Lamellen, Nadel und wandernder Reflexion |
| Neon Pulse | Cyan und Pink auf dunklem Petrol | Plasma-Portal mit gegenläufigen räumlichen Leuchtbögen und Partikeln |

## Darstellung und Interaktion ab 2.8.0

Unter **Einstellungen → Darstellung** liegen drei Bereiche: **Design**, **Effekte**, **Bewegung**. Die Hauptseite enthält nur einen Einstieg. Die Live-Vorschau zeigt die tatsächliche Auswahl. „Passend zum Design“ wählt die Zuordnung oben; alle vier neuen Szenen und der originale AK-Anhänger „Mr. L“ lassen sich unabhängig vom Design auswählen. „Ohne Effekt“ entfernt die Szene. Der alte ausgeschaltete Anhänger-Schalter bleibt als ausgeschalteter Effekt erhalten.

Ab **2.8.1** entfällt der zusätzliche Szenenbereich auf dem Dashboard. Der Begleiter sitzt **exakt auf der horizontalen Bildschirmmitte in der Kopfzeile** und ragt über die untere Trennlinie in den oberen Rand der Bilanz. Die AK ist 124 dp breit (mit 108 dp breiter Grafik), die anderen Objekte verwenden eine 144-dp-Zeichenfläche. Die AK hängt an ihrer Kette; die anderen Objekte schweben frei. Der Titel reserviert die Objektbreite. „Netto-Bilanz“ steht klein links direkt über dem Betrag; der obere Abstand schützt die Zahlen auch bei großer Schrift. Beim Scrollen, Suchen und Bearbeiten wird die überhängende Grafik ausgeblendet. In den Darstellungseinstellungen bleibt die größere, beschriftete Vorschau erhalten; deren Reiter bleiben beim Scrollen oben erreichbar. Antippen und Ziehen sind dort möglich, das Dashboard reagiert auf die Sensoren und lässt die Listenbedienung frei.

Die Figuren haben zusätzliche räumliche Details: innere Kristallstruktur und geätzte Facetten, schattierte Planetenbänder und einzelne Ringpartikel, mechanische Kompasszähne mit Schrauben und Gravuren sowie ein Plasma-Tunnel mit mehreren Tiefenebenen und Lichtfilamenten. Tippen spielt einen Lichtimpuls ab; Ziehen kippt die neuen Objekte, Loslassen federt weich zurück. Einstellungen bieten getrennte Schalter für Animation und Neigung sowie eine Intensität von 0,35 bis 1,65.

Die Sensorsteuerung verwendet bevorzugt Androids Game Rotation Vector, ersatzweise Rotation Vector, Gravity oder Accelerometer. Der erste Messwert kalibriert die aktuelle Haltung. Relative Schwerkraft und gewickelte Winkel vermeiden Sprünge bei aufrechter Haltung und am Winkelübergang. Exakte kritisch gedämpfte Integration glättet die Werte unabhängig von 60/90/120 Hz; nach dem Auslaufen endet die Bildanforderung. Das ist durch numerische Tests belegt, keine Messung der Bildrate eines physischen Telefons. Die AK überblendet benachbarte Atlasbilder und verwendet stärker gedämpfte Federn.

## Gemeinsame Regeln

- Ein unveränderlicher Farbdatensatz je Composition versorgt alle Ansichten und Dialoge. Geldfarben bleiben semantisch: Grün = Forderung, Rot = Verbindlichkeit. Vorzeichen und Beschriftungen ergänzen die Farbe.
- Die Designauswahl verwendet beschriftete Radio-Elemente mit Vorschau und sichtbarem Auswahlrahmen. Ganze Einstellungszeilen sind bedienbar.
- Beträge passen ihre Schrift bei Platzmangel an und bleiben einzeilig. Fließende Zeilen berücksichtigen große Systemschrift. Inhalte bleiben scrollbar.
- Keine interpolierten Kontostände: Während dekorativer Animationen steht stets der tatsächliche Geldbetrag auf dem Bildschirm.
- Eigene Animationen respektieren den Schalter „Animationen“ und Androids Animationsskala. Ein Eintritt dauert 2,6 Sekunden, ein ausgelöster Lichtimpuls 2,2 Sekunden. Sensoren sind nur bei sichtbarer Szene und fortgesetzter Activity aktiv. Die Bewegung läuft in Zeichen-/Grafikebenen, nicht durch fortlaufende Neuberechnung der Schuldlisten.
- Datenbankname, Schemaversion 9, Entitäten, Schlüsselverwaltung und Migrationskette bleiben unverändert. Kein destruktiver Migrationsfallback.

## Recherche vom 04.12.2026

Geprüfte externe Beispiele:

- [LottieFiles: Loading (Neon spinning)](https://lottiefiles.com/free-animation/loading-neon-spinning-FFZd9nLVYk): kleiner Neon-Loader; die Anbieterseite nennt die Lottie Simple License.
- [Rive: Neon Light Glow, jakec-B6WRF](https://rive.app/marketplace/12173-23132-neon-light-glow/): zusammengesetzte Leuchtringe; die Seite nennt CC BY.
- [Rive: Interactive Neon Cube, serpil](https://rive.app/marketplace/28691-54261-3d-creator-interactive-neon-cube/): interaktive räumliche Animation, CC BY laut Assetseite.
- [LottieFiles: Lizenzinformationen](https://help.lottiefiles.com/animation-licensing-basics-).
- [Android: Compose-Animationen und Performance](https://developer.android.com/develop/ui/compose/animation/quick-guide).
- [Kenney Space Kit](https://kenney.nl/assets/space-kit): frei verfügbare Weltraummodelle, CC0 laut Anbieter; als Referenz für freistehende räumliche Objekte geprüft.
- [Android: Positionssensoren](https://developer.android.com/develop/sensors-and-location/sensors/sensors_position): Game Rotation Vector für relative Drehung ohne Einfluss des Magnetfeldes.
- [Android: Sensortypen](https://source.android.com/docs/core/interaction/sensors/sensor-types): Eigenschaften und Grenzen der Sensorfusion.

Die vier neuen Szenen sind eigene native Canvas-Implementierungen mit perspektivischer Projektion. Leuchtbögen werden als zusammenhängende Pfade gezeichnet, damit Segmentenden keine sichtbaren Perlen erzeugen. Keine fremden Animationsdateien oder zusätzlichen Player-Bibliotheken werden mitgeliefert. Die Recherche dient der visuellen Richtung und Effektarten; alle Szenen funktionieren vollständig offline. Die vorhandenen AK-Assets bleiben erhalten.

## Visuelle Prüfung

Screenshots und ausgeführte Prüfungen: [Basisprüfung 2.7.0](docs/qa/2026-12-04/README.md), [Gyro-Prüfung 2.8.0](docs/qa/2026-12-04-gyro/README.md). Screenshots enthalten ausschließlich synthetische Testdaten.
