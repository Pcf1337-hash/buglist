# BugList 2.8.1 – große Effekte in der Kopfzeile

## Platzierung und Figuren

Version **2.8.1 (81)**. Die große zusätzliche Dashboard-Szene aus 2.8.0 entfällt. Alle Begleiter stehen exakt auf der horizontalen Bildschirmmitte zwischen „BugList“ und den Aktionen und zeichnen über den unteren Rand der Kopfzeile hinaus. Die originale AK hängt an ihrer Kette. Ihre Grafik ist 108 dp breit, der Layoutparameter beträgt 124 dp; die vier freien Figuren verwenden eine 144-dp-Zeichenfläche. Die Toolbar reserviert Platz für den Schriftzug und ihre Aktionen. Das kompakte Canvas nimmt keine Touch-Gesten an, damit die darunterliegende Liste bedienbar bleibt; die größere Vorschau in den Einstellungen lässt sich weiterhin antippen und ziehen.

„Netto-Bilanz“ steht klein links direkt über dem tatsächlichen Betrag. Der obere Innenabstand der Bilanz hält Zahlen unterhalb der überhängenden Zeichnung. Bei Scrollen, Suche oder Bearbeiten wird die Zeichnung ausgeblendet. Die Darstellungseinstellungen behalten Design-, Effekt- und Bewegungsauswahl; ihre Reiter bleiben beim Scrollen erreichbar.

Mehr Details: innerer Kristall, Facettengravuren und schwebende Splitter; schattierte Planetenbänder und Ringstaub; Kompasszähne, Schrauben und Messringe; ein Plasma-Tunnel mit mehreren Tiefenebenen und Lichtfilamenten. Keine neuen Abhängigkeiten oder fremden Assets.

## Datenbanken

**Keine Änderungen an Datenbank, Schemata, Migrationen, Schlüsselverwaltung, SQLCipher, Repositories oder Anwendungsfällen gegenüber 2.8.0.** Schemaversion bleibt 9. Die vollständige Android-Suite prüft erneut die neun verschlüsselten historischen Schemaversionen und deren Inhalte. Die private Datenbank des Nutzers wurde nicht geöffnet. Die Tests belegen die unterstützten historischen Formate mit synthetischen Dateien; sie sind keine Garantie für unbekannte beschädigte Dateien.

## Prüfung

| Check | Ergebnis |
| --- | --- |
| Debug und Android-Test-APK | Erfolgreich, Gradle MCP b-5/b-6 |
| Unit-Tests | **144/144 bestanden**, Gradle MCP b-5 |
| Lint | **0 Fehler, 176 Warnungen**, Gradle MCP b-5 |
| Signierter R8-Release | Erfolgreich, Gradle MCP b-7 |
| Kompakt mit echter 150-%-Systemschrift | **1/1 bestanden**, [Log](final-compact.txt) |
| Vollständige Android-Suite | **58/58 bestanden**, [Log](instrumentation.txt) |
| Signatur | Gleiches Zertifikat wie 2.8.0, SHA-256 `b65244887feea55db81a044007d8d337af9a7a9d46a6bc59de69f0c4fb540923` |
| Release-Update und Start | `install -r` erfolgreich, installierte Version 2.8.1 (81), Authentifizierungsoberfläche mit Versionsanzeige erreicht |
| Diff-Prüfung | Erfolgreich; keine Zugangsdaten in den neuen Effektquellen |

Der Bildschirmtest prüft rechnerisch, dass jede der fünf Grafiken auf der horizontalen Bildschirmmitte liegt und ihre Unterkante oberhalb des Geldbetrags bleibt. Die normale Aufnahme und die Aufnahme bei 360 dp/150 % Schrift wurden tatsächlich angesehen. Designwechsel, unabhängige Effektwahl, Bewegungsbereich, Person, Schuldformular, Tilgungsdialog und Statistik laufen erneut durch. Das isolierte Paket **com.buglist.dev** verwendet synthetische Testpersonen.

Umgebung: lokaler **BugList_QA_API36**, Android 16/API 36, explizit **emulator-5554**. 1080×2400 bei 420 dpi sowie 945×2100 (**360×800 dp**) mit Systemschrift 1,5. Danach Display und Schrift zurückgesetzt. Das persönliche angeschlossene Telefon blieb unberührt. Ein langsamer Emulatorstart erforderte Cold Boot; ein vorzeitiger Installationsversuch vor Verfügbarkeit des Paketdienstes war kein App-Fehler. Frühere Zwischenaufnahmen und fehlgeschlagene Selektoren wurden durch die abschließenden Nachweise ersetzt.

Ein früher gemeinsamer Release-/Lint-Lauf traf einen internen Lint/Hilt-Dateizugriffsfehler bei gleichzeitig erzeugten Quellen. Getrennte Build-/Lint-Läufe bestehen; keine Prüfungen unterdrückt. Beim abschließenden Release-Inkrement fehlte die generierte Klasse Hilt_MainActivity. KSP, Java- und Hilt-Kompilierung wurden gezielt erneut ausgeführt; der Release-Build besteht ohne zusätzliche Warnungsunterdrückung. Eine Coverage-Prozentzahl wurde nicht erhoben.

## Screenshots

| Ansicht | Nachweis |
| --- | --- |
| Große AK mittig in der Kopfzeile | [AK](ak-placement.png) |
| AK bei 360 dp und 150 % Schrift | [Große Schrift](ak-large-text.png) |
| Holo-Prisma | [Prisma](prism.png) |
| Ringplanet | [Planet](saturn.png) |
| Solarkompass | [Kompass](compass.png) |
| Plasma-Portal | [Portal](portal.png) |
| Portal bei 360 dp und 150 % Schrift | [Kompaktes Portal](portal-large-text.png) |
| Detailübersicht der Figuren | [Figuren](detailed-effects.png) |

Alle Screenshots enthalten synthetische Daten. Die Detailübersicht zeigt die größere Einstellungsdarstellung; deren unterer weißer Rest gehört zum isolierten Testcontainer.

## Grenzen und Artefakt

Keine physische Messung von Bildrate, Akkuverbrauch oder Gyro-Gefühl. Die numerische Dämpfung ist durch bestehende Tests geprüft. Der Release-Starttest endet an der Authentifizierung ohne eingerichtete Emulator-Biometrie; die vollständigen Bildschirmabläufe wurden im Debug-Paket geprüft. Beim Start lag einmal ein Dialog „System UI isn't responding“ über der App; nach „Wait“ war die Release-Authentifizierungsoberfläche mit v2.8.1 erreichbar. Kein AndroidRuntime-Absturz der App im Startcheck. Biometrie auf echter Hardware und Zwei-Geräte-Live-Sync wurden nicht neu geprüft. Grenzen zu externem Backup-Rückweg gelten aus der [Basisprüfung](../2026-12-04/README.md) weiter.

APK: Paket **com.buglist**, Version **2.8.1 (81)**, SHA-256:

```text
10df9882d20d679467956cdafe751573738dd4c5e963a926f8df5943b92581db
```

Buildnachweise: [Debug](gradle-debug.txt), [Release](gradle-release.txt). Gestaltung: [DESIGN.md](../../../DESIGN.md).
