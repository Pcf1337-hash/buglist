# BugList 2.7.0 – Prüfung vom 04.12.2026

## Ergebnis

Release-Version **2.7.0**, versionCode **79**, Paket **com.buglist**. Debug-Tests laufen separat in **com.buglist.dev**. Die Release-APK liegt unter `app/build/outputs/apk/release/app-release.apk`; APK-Signaturprüfung erfolgreich (v2, ein Signierer).

## Kompatibilität mit vorhandenen Datenbanken

- Datenbankname `buglist.db`, Room-Version **9**, exportierte Schemata, bestehende Migrationen, SQLCipher-Konfiguration und Schlüsselverwaltung wurden nicht verändert. Kein destruktiver Migrationsfallback wurde eingeführt.
- **Alle neun historischen Schemaversionen 1–9 erfolgreich auf Android getestet.** Jede Testdatei wird aus dem jeweils versionierten Schema mit historischen Datensätzen aufgebaut, verschlüsselt, mit demselben Schlüssel über die Produktionsmigrationen geöffnet und ein zweites Mal geöffnet.
- Geprüft: Personen, Schulden, Teilzahlungen, IDs, Referenzen, Beträge, Status, Tags, Trenner und vorhandene Synchronisationsdaten. Fremdschlüssel- und Integritätsprüfung sind erfolgreich. Bei Version 9 werden sämtliche gespeicherten Tabellenzeilen vor und nach beiden Öffnungen verglichen.
- Alte vollständig bezahlte Einträge ohne separate Zahlungszeile bleiben auch nach einer Beschreibungsänderung bezahlt.
- Die Tests verwenden synthetische Dateien. Die konkrete private Datenbank des Nutzers wurde nicht geöffnet oder verändert. Eine Garantie für jede unbekannte oder beschädigte Datei lässt sich daraus nicht ableiten.

Nachweis: [Altdatenbank-Testlauf](legacy-databases.txt), `LegacyDatabaseCompatibilityTest.kt`.

## Behobene technische Fehler

- Wiederherstellung und Listenimport ersetzen Daten vollständig innerhalb einer Transaktion. Fehler rollen Änderungen zurück.
- Sammeltilgungen, Gegenbuchungen, Teilzahlungen, Bezahlt-Markierungen und Änderungen bereits angezahlter Schulden sind gegen Teilfehler und konkurrierende Buchungen abgesichert.
- Änderungen eines Schuldbetrags unter bereits bezahlte Beträge werden abgewiesen; Zahlungsstatus wird aus den vorhandenen Zahlungen bestimmt. Historische terminale Zustände bleiben erhalten.
- Synchronisations- und Aktualisierungssignale folgen erst auf einen erfolgreichen Commit. Ein fehlgeschlagenes Signal lässt eine bereits gebuchte Zahlung nicht als fehlgeschlagen erscheinen.
- Ein ungültiger Eintrag im Textimport dupliziert nicht mehr den vorherigen Eintrag.
- Geteilte verschlüsselte Backup-Dateien werden nicht sofort nach dem Öffnen des Teilen-Dialogs gelöscht. Alte Exportdateien werden bei späteren Exporten bereinigt; Exportdateinamen sind eindeutig.
- Backup-Exporte lesen einen konsistenten Datenstand. Neue Designeinstellungen sind abwärtskompatibel im Backup enthalten.
- Eine echte Hintergrundunterbrechung, auch ohne `onUserLeaveHint`, sperrt die Sitzung; Konfigurationswechsel bleiben ausgenommen.
- Signaturpasswörter stehen nicht mehr im Buildskript. Lokale Werte liegen in der ignorierten `signing.properties`; CI kann die `BUGLIST_*`-Umgebungsvariablen setzen.

## Design und visuelle Prüfung

Vier Designs: **Cyan, Orbit, Gold, Neon Pulse**. Auswahl unter **Einstellungen → Dein Look**. Die bestehende Installation behält Cyan, bis ein anderes Design gewählt wird. Animationen sind separat abschaltbar und berücksichtigen die Systemeinstellung.

Neon Pulse verwendet native gegenläufige Leuchtringe und einen Partikelimpuls. Das Energieportal lässt sich antippen; die Animation endet nach 2,8 Sekunden. Designgrundlagen und recherchierte Assetquellen: [DESIGN.md](../../../DESIGN.md).

Visuell geprüft auf dem isolierten Emulator **BugList_QA_API36**, Android 16/API 36:

- 1080×2400 bei 420 dpi, etwa 411×914 dp.
- 945×2100 bei 420 dpi, 360×800 dp.
- Normale und 150 % Schriftgröße; alle vier Farbvarianten im scrollbaren Auswahl-/Bilanztest.
- Reale Dashboard-, Einstellungs-, Personen- und Statistikansichten mit Datenbank und ViewModels. Formulare zum Hinzufügen einer Schuld und zur Tilgung geöffnet und geschlossen.
- Designwahl gespeichert und auf andere Ansichten angewendet. Kontrast der Text-, Akzent- und Geldfarben durch Unit-Tests geprüft.
- Bei der Bildprüfung gefundene schwarze Diagrammachsen auf dunklem Hintergrund korrigiert und erneut aufgenommen. Quadratischen Ripple am Neonportal durch das eigene animierte Feedback ersetzt.

Beispiele: [Neon-Dashboard](dashboard-neon.png), [Orbit-Dashboard](dashboard-orbit.png), [Einstellungen](settings-orbit.png), [Statistik](statistics-orbit.png), [Schuldformular](add-debt-orbit.png), [Tilgung](settlement-orbit.png), [kompakte Darstellung mit großer Schrift](compact-appearance-orbit-large-text.png).

## Ausgeführte Checks

| Prüfung | Ergebnis |
| --- | --- |
| Debug- und signierter R8-Release-Build | Erfolgreich |
| Unit-Tests | **138/138 bestanden** |
| Vollständige Android-Tests auf Emulator | **57/57 bestanden**, darin alle neun Altdatenbankfälle |
| Zusätzlicher kompakter UI-Testlauf | **2/2 bestanden** |
| Android Lint | **0 Fehler, 174 Warnungen**; überwiegend bestehende API-, Ressourcen- und Versionshinweise |
| APK-Signatur | Verifiziert |
| `git diff --check` | Erfolgreich |

Reproduzierbare Logs: [vollständige Android-Tests](instrumentation.txt), [kompakte UI](compact-ui.txt), [Altdatenbanken](legacy-databases.txt). Gradle-Aufgaben wurden über Gradle MCP ausgeführt, Geräteaktionen explizit auf den Testemulator adressiert. Das persönliche angeschlossene Telefon wurde nicht verändert.

## Verbleibende Grenzen und Befunde

- Reale Biometrie und ein vollständiger Live-Sync zwischen zwei physischen Geräten wurden nicht geprüft. Die vorhandenen Sync-Unit- und Integrationstests bestehen.
- Die externe Dateiauswahl und der komplette Teilen-/Import-Rückweg wurden nicht Ende zu Ende auf einem echten Gerät geprüft. Die strikte Hintergrundsperre beendet bei externen Wechseln die Activity; dieser Rückweg braucht einen eigenen Gerätetest.
- Der vorhandene Textimport rekonstruiert die Währung als EUR. Fremdwährungslisten sind dadurch nicht verlustfrei; eine neue Mehrwährungslogik wurde nicht eingeführt und bestehende Beträge wurden nicht umgedeutet.
- Keine pauschale Aussage, dass jede mögliche App-Konstellation optimal ist. Die oben genannten Checks beschreiben die tatsächlich geprüfte Abdeckung.
