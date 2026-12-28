<!-- AI-assisted change: Persistent handoff documentation for the global vocable search feature. -->
# Übergabedokumentation: Globale Vokabelsuche

## Ziel

Zusätzlich zur bestehenden Suche in der Vokabelliste soll eine eigenständige, globale Suche über alle Vokabeln aller Lektionen entstehen. Die bestehende Einheiten- und Einheitensuche darf dabei in Verhalten und Bedienung nicht verändert werden.

## Entscheidungen

- Eigenes, unterscheidbares Symbol in der Vokabelliste; die vorhandene Suche bleibt unverändert.
- Eigener Suchbildschirm (`VocableSearchActivity`), damit der Zustand der Vokabelliste beim Öffnen und Zurückkehren erhalten bleibt.
- Suchfelder (erste Bedeutung, zweite Bedeutung, Hinweis, Lektion) werden im Suchbildschirm per Auswahlkasten festgelegt.
- Treffer zeigen immer beide Bedeutungen und die zugehörige Lektion und unterstützen Bearbeiten/Verschieben, Info, Löschen per Wischen mit Rückgängig sowie Sortieren.
- Die Umsetzung erfolgt additiv: neue Klassen, Ressourcen und Menüeinträge; bestehende Filter- und Adapterlogik wird nicht umgebaut.

## Aktueller Stand

- Datenmodell und Suchlogik sind ergänzt:
  - `VocableSearchOptions` beschreibt die aktivierten Suchfelder.
  - `VocableSearchResult` koppelt eine gefundene Vokabel an ihre Lektion.
  - `VocableManager.searchVocables(...)` durchsucht alle Vokabeln im Speicher. Alle Suchbegriffe müssen vorkommen (UND); jeder Begriff darf in einem der aktivierten Felder stehen. Groß-/Kleinschreibung wird mit `Locale.ROOT` ignoriert.
- Der eigenständige Suchbildschirm ist ergänzt:
  - `VocableSearchActivity` mit Suchfeld, vier auswählbaren Suchfeldern (erste Bedeutung, zweite Bedeutung, Hinweis, Lektion), Trefferzähler und Leerzuständen.
  - `VocableSearchAdapter` zeigt Treffer samt Lektion, sortiert nach Titel oder Änderungszeit und unterstützt Antippen zum Bearbeiten/Verschieben, Info, Wischen zum Löschen sowie Rückgängig.
  - Die Suche wird während der Eingabe mit 150 ms Verzögerung ausgeführt. Suchbegriff, Feldauswahl und Sortierung überstehen Konfigurationswechsel; offene Dialoge werden nach Rotation wieder verbunden.
  - Das Symbol `ic_action_global_search` liegt in allen fünf Dichten vor und unterscheidet sich durch die Listenlinien in der Lupe von der normalen Suche.
  - Manifest, englische und deutsche Texte sowie die Layouts und das Sortiermenü sind ergänzt.
- Die Verknüpfung in der Vokabelliste (eigenes Symbol) folgt im nächsten Schritt.

## Verifikation

- Die Suchlogik wurde mit einem isolierten Java-Test (Stubs für Android-Klassen, außerhalb des Repositories) kompiliert und mit Fällen für Groß-/Kleinschreibung, Feldauswahl, UND-Verknüpfung, Hinweis und Lektion geprüft: bestanden.
- Alle geänderten/neuen XML-Dateien wurden mit einem XML-Parser validiert: bestanden.
- Ein vollständiger Android-Build ist in dieser Umgebung nicht möglich: Es ist kein Android-SDK-Plattformpaket installiert und das Projekt verwendet Gradle 2.9 / Android-Gradle-Plugin 1.5.0 mit nicht mehr verfügbaren Repositories. Ein Geräte-/Emulatortest steht daher noch aus.

## Nächste Schritte

1. Globales Suchsymbol in der Vokabelliste ergänzen und den Suchbildschirm öffnen.
2. Abschließende Diff-, Ressourcen- und Dokumentationsprüfung.
