# BugList 2.8.0 – Gyro-Effekte, 04.12.2026

## Umsetzung

Version **2.8.0 (80)**, unverändertes Release-Paket **com.buglist**. Einstellungen haben einen einzigen Einstieg **Darstellung**, dahinter **Design**, **Effekte**, **Bewegung** mit Vorschau, Gyro-Schalter und Intensität. Vier neue frei schwebende Szenen: Holo-Prisma, Ringplanet, Solarkompass, Plasma-Portal. Automatische Designzuordnung, unabhängige Auswahl, originale AK und „Ohne Effekt“ sind verfügbar.

Die Bewegung verwendet relative Kalibrierung, gewickelte Winkel und kritisch gedämpfte Bildintegration. Zeichnen liest die Position direkt; Listen werden nicht für jedes Bild neu zusammengesetzt. Sensoren sind an Sichtbarkeit und RESUMED-Lifecycle gebunden. Die AK überblendet Atlasbilder und verwendet sanftere Federn. Ziehen und Antippen ergänzen die Sensorsteuerung. Leuchtringe bestehen aus zusammenhängenden Pfaden ohne überlagerte Segmentkappen.

## Datenbankkompatibilität

**Kein Unterschied an Room-Schemata, Tabellen, DAOs, Datenbankname, Schlüsselverwaltung, SQLCipher-Konfiguration oder Migrationen gegenüber 2.7.0.** Schemaversion bleibt **9**. Die zusätzlichen Einstellungen liegen in DataStore; Backup-Felder haben Standardwerte für ältere Dateien. Der alte ausgeschaltete Effekt bleibt ausgeschaltet.

Erneut alle **neun historischen verschlüsselten Datenbankschemata 1–9** mit Produktionsmigrationen geöffnet und wieder geöffnet. Daten, IDs, Referenzen, Zahlungen und Metadaten werden geprüft; Version 9 wird tabellenweise auf unveränderten Inhalt verglichen. Integritäts- und Fremdschlüsselprüfungen bestehen. Nachweis im vollständigen [Android-Testlog](instrumentation.txt). Nur synthetische Dateien; die private Datenbank des Nutzers wurde nicht geöffnet. Dies belegt die getesteten historischen Formate, keine pauschale Garantie für unbekannte beschädigte Dateien.

## Verifikation

| Prüfung | Ergebnis |
| --- | --- |
| Debug, Android-Test-APK und signierter R8-Release | Erfolgreich, Gradle MCP Build b-2 |
| Kotlin-/Java-Kompilierung | Erfolgreich |
| Unit-Tests | **144/144** |
| Vollständige Android-Suite | **58/58** |
| Zusätzliche kompakte UI-Suite | **3/3** |
| Lint | **0 Fehler, 176 Warnungen** |
| Signatur | Vorhandenes Zertifikat, SHA-256 `b65244887feea55db81a044007d8d337af9a7a9d46a6bc59de69f0c4fb540923` |
| Release-Upgrade auf Testemulator | `install -r` von 2.7.0 (79) auf 2.8.0 (80) erfolgreich, ohne Datenlöschung |
| Release-Start | Authentifizierungsoberfläche mit Versionsanzeige 2.8.0 erreicht, kein AndroidRuntime-Absturz |
| Diff-Prüfung | `git diff --check` erfolgreich; keine neuen Zugangsdaten in den neuen Quelldateien |

Logs: [Gradle](gradle.txt), [Android](instrumentation.txt), [kompakte UI](compact-ui.txt). Keine Coverage-Prozentzahl erhoben. Ein erster Endlauf scheiterte ausschließlich am mehrdeutigen Testselektor „Plasma-Portal“ (Vorschautext und Radiozeile); auf das bedienbare Element eingeschränkt und vollständig erfolgreich wiederholt. Frühere Zwischenstände sind nicht der Abnahmenachweis.

## Visuelle Prüfung

Isolierter lokaler Emulator **BugList_QA_API36**, Android 16/API 36, 420 dpi. Nach Neustart ADB **emulator-5554**, zuvor **emulator-5556**. Jede Aktion explizit adressiert. Das persönliche angeschlossene Telefon blieb unberührt.

- 1080×2400, etwa 411×914 dp; zusätzlich 945×2100, **360×800 dp**.
- Alle vier Designs mit synthetischer Bilanz und 150 % Schrift im isolierten Auswahltest.
- Neue Szenen in neutraler und synthetisch geneigter Lage; Bitmapvergleich prüft die Änderung der Geometrie.
- Reale ViewModels und verschlüsselte Debug-Datenbank: Hauptseite, neue Einstellungsroute, Designwahl, unabhängige Effektwahl, Bewegungsbereich, Person, Schuldformular, Tilgungsdialog und Statistik. Auswahl bleibt beim Wechsel von Orbit zu Neon erhalten.
- Bewegung abgeschaltet: statische Szene, deaktivierte Impulsaktion und sichtbarer Hinweis „Bewegung pausiert“.
- Die unten verlinkten Screenshots tatsächlich visuell angesehen. Keine Überlagerung von Geldbeträgen durch Effekte; kompakte und große Schrift geprüft. Aufnahme von Formularen und Statistiken in der vorangehenden [Basisprüfung](../2026-12-04/README.md), Funktionsablauf erneut ausgeführt.

| Ansicht | Nachweis |
| --- | --- |
| Alle fünf Szenen | [Gyro-Effekte](gyro-effects.png) |
| Aufgeräumte Einstellungen | [Hauptseite](settings-main.png) |
| Design-Unterseite | [Design](appearance-design.png) |
| Unabhängige Auswahl | [Effekte](appearance-effects.png) |
| Intensität und Schalter | [Bewegung](appearance-motion.png) |
| Neon-Hauptseite | [Dashboard](dashboard-neon.png) |
| 360 dp, 150 % Schrift | [Große Schrift](compact-large-text.png) |
| 360 dp, Bewegungsbereich | [Kompakte Einstellungen](compact-motion.png) |
| 360 dp, Neon | [Kompaktes Dashboard](compact-dashboard.png) |

## Grenzen

Die Dämpfung ist numerisch für 60/90/120 Hz geprüft; dies ist keine gemessene Bildraten- oder Energieverbrauchsaussage auf einem physischen Telefon. Tatsächliches Bewegungsgefühl, Geräte-Sensorqualität, reale Biometrie und fehlende Sensorausstattung wurden nicht auf einem physischen Gerät getestet. Der Release-Starttest endet an der Authentifizierung, da im Emulator keine Biometrie eingerichtet ist; die vollständigen Bildschirmabläufe laufen im isolierten Debug-Paket. Die bestehenden Grenzen zu externem Backup-Rückweg und realem Zwei-Geräte-Sync aus der Basisprüfung gelten weiterhin.

## Auslieferungsartefakt

`app-release.apk`, Version 2.8.0 (80), SHA-256:

```text
c682d803f635af5a4775ae5989bd2c0e759e57c2a49111a4c5612512c8dd753f
```

Quellen und Designentscheidungen: [DESIGN.md](../../../DESIGN.md). Keine zusätzlichen Player oder fremden Animationsdateien integriert.
