# BugList – auswählbare Designs

## Produkt und Bestand

BugList ist eine lokale, verschlüsselte Schuldverwaltung. Beträge, Zahlungsrichtung und Aktionen haben Vorrang. Die gebündelten Schriften Oswald, Roboto Condensed und Bebas Neue bleiben Teil der Identität. Bestehende Installationen starten weiterhin mit Cyan. Das Design wird getrennt von den Finanzdaten in DataStore gespeichert.

## Varianten

| Design | Oberfläche | Bewegung |
| --- | --- | --- |
| Cyan | Bisheriges Navy/Cyan, vertraute Bilanzdarstellung | Bestehender optionaler Anhänger, Übergänge |
| Orbit | Tiefes Violett, ruhige Umlaufbahnen, neue Bilanzkarte | Kurzer Eintritt eines Satelliten |
| Gold | Graphit und warmes Gold, neue Bilanzkarte | Kurzer Eintritt, optionaler Anhänger |
| Neon Pulse | Cyan und Pink auf dunklem Petrol | Gegenläufige Leuchtringe, Partikelimpuls, antippbares Energieportal |

## Gemeinsame Regeln

- Ein unveränderlicher Farbdatensatz je Composition versorgt alle Ansichten und Dialoge. Geldfarben bleiben semantisch: Grün = Forderung, Rot = Verbindlichkeit. Vorzeichen und Beschriftungen ergänzen die Farbe.
- Die Designauswahl verwendet beschriftete Radio-Elemente mit Vorschau und sichtbarem Auswahlrahmen. Ganze Einstellungszeilen sind bedienbar.
- Beträge passen ihre Schrift bei Platzmangel an und bleiben einzeilig. Fließende Zeilen berücksichtigen große Systemschrift. Inhalte bleiben scrollbar.
- Keine interpolierten Kontostände: Während dekorativer Animationen steht stets der tatsächliche Geldbetrag auf dem Bildschirm.
- Eigene Animationen respektieren den Schalter „Animationen“ und Androids Animationsskala. Das Neonportal läuft pro Auslösung 2,8 Sekunden und hält bei unsichtbarer App an. Die Bewegung läuft in Zeichen-/Grafikebenen, nicht durch fortlaufende Neuberechnung der Schuldlisten.
- Datenbankname, Schemaversion 9, Entitäten, Schlüsselverwaltung und Migrationskette bleiben unverändert. Kein destruktiver Migrationsfallback.

## Recherche vom 04.12.2026

Geprüfte externe Beispiele:

- [LottieFiles: Loading (Neon spinning)](https://lottiefiles.com/free-animation/loading-neon-spinning-FFZd9nLVYk): kleiner Neon-Loader; die Anbieterseite nennt die Lottie Simple License.
- [Rive: Neon Light Glow, jakec-B6WRF](https://rive.app/marketplace/12173-23132-neon-light-glow/): zusammengesetzte Leuchtringe; die Seite nennt CC BY.
- [Rive: Interactive Neon Cube, serpil](https://rive.app/marketplace/28691-54261-3d-creator-interactive-neon-cube/): interaktive räumliche Animation, CC BY laut Assetseite.
- [LottieFiles: Lizenzinformationen](https://help.lottiefiles.com/animation-licensing-basics-).
- [Android: Compose-Animationen und Performance](https://developer.android.com/develop/ui/compose/animation/quick-guide).

Die ausgelieferte Portalanimation ist eine eigene native Canvas-Implementierung. Keine fremden Animationsdateien oder zusätzlichen Player-Bibliotheken werden mitgeliefert. Die Recherche dient der Auswahl von visueller Richtung und Effektarten; das Portal funktioniert vollständig offline.

## Visuelle Prüfung

Screenshots und ausgeführte Prüfungen: [QA-Bericht](docs/qa/2026-12-04/README.md). Screenshots enthalten ausschließlich synthetische Testdaten.
