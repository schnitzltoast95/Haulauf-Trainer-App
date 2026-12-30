# Statistik und Abzeichen

## Verhalten

Die Statistikübersicht zeigt in dieser Reihenfolge die Wochenchallenge, den Trainingsüberblick und die drei am weitesten entwickelten Abzeichen. Der Trainingsüberblick enthält Übungsaufrufe, beendete Trainings, Häue insgesamt und Häue im laufenden Jahr.

Gezählt werden abgeschlossene Reaktionsfenster, auch aus abgebrochenen Trainings. Die App erkennt keine tatsächlichen Bewegungen. Die Daten werden lokal gespeichert; vor Einführung der Statistik absolvierte Trainings werden nicht nachträglich rekonstruiert.

## Abzeichen

- Vier Stufen pro Übung: 250, 1.000, 3.000 und 10.000 Aufrufe insgesamt. Verknüpfte Varianten zählen auch für ihre Grundübung.
- Rangfolge der drei Highlights: erreichte Stufen absteigend, dann Anzahl geteilt durch das nächste Stufenziel. Name und ID lösen Gleichstände deterministisch auf.
- Highlights stehen bei normaler Schrift nebeneinander. Bei großer Schrift oder wenig Breite werden zwei Spalten verwendet; die Seite bleibt scrollbar.
- Ein Highlight zeigt Wappen, Titel, Übungsname, gegebenenfalls erreichte Stufen sowie Fortschrittsbalken und „X von Y“.
- Einziger Zugang zur vollständigen Sammlung ist der zugängliche Pfeil neben „Deine Abzeichen“. Die Sammlung ist nach Übungenkategorien gegliedert. Antippen eines Abzeichens öffnet die vier Stufen in einer Detailansicht.
- Übungen ohne Abzeichenfortschritt zeigen in allen Ansichten „???“. Ab dem ersten gezählten Aufruf sind alle vier Titel der Übung sichtbar, da dieselben Aufrufe auf alle vier Zielstufen zählen. Sichtbare Titel sind weiterhin erst beim jeweiligen Stufenziel erreicht. Übungsnamen und Anforderungen bleiben immer lesbar. Dies gilt in beiden Sprachen und für eigene Übungen.
- Die deutschen Titel beziehen sich auf Bewegung und Funktion der Techniken. Sie sind moderne Wortspiele, keine historischen Rangbezeichnungen. Alle Titel und ihre Herleitung stehen in [Abzeichentitel und Trainingsumfang](badge-names-and-thresholds.md).

## Gestaltung

Die Oberfläche verwendet das bestehende Schwarz/Gold, Material-Typografie, 16-dp-Ecken und die gemeinsamen Aktionsbuttons aus [Button-System](button-system.md). Die individuellen SVG-Schilde aus [Motivserie B](badge-artwork.md) zeigen ein bis vier Sterne entsprechend ihrer Stufe. Erreichte Stufen erscheinen goldfarben, die übrigen grau.

Fortschrittsbalken auf Übersicht und Sammlung verwenden denselben Stil wie die Wochenchallenge, ohne separaten Endpunkt. „In Arbeit“ und der zusätzliche Sammlungsknopf entfallen.

## Prüfung

Der bisherige Oberflächenstand wurde in einer separaten Test-App auf Nothing A001 / Android 16 geprüft. Die drei Bildschirmtests decken Sammlung, Detailansicht, erreichte Titel, verborgene Titel und englische Beschriftungen ab. Die fünf Abzeichen-Unit-Tests prüfen Rangfolge, Varianten, Stufengrenzen und die Entdeckung der Titel. Frühere Layoutstände wurden zusätzlich mit Schriftfaktor 1,3 geprüft; der damalige finale Stand mit normaler Schrift. Tablet-Darstellung wurde nicht auf einem Gerät geprüft.

Die Übernahme der bestätigten Namen, die Sichtbarkeit aller Titel ab dem ersten Aufruf und die SVG-Motive wurden erneut geprüft: 17 Unit-Tests und alle vier Abzeichen-Gerätetests auf Nothing A001 / Android 16 bestanden. Der zusätzliche Test lädt alle 160 SVGs offline. Screenshots zeigen die goldenen Oberhau- und grauen Schielhau-Motive. App- und Instrumentierungsbuild sowie Android Lint liefen erfolgreich. Die automatisierten Gerätetests verwenden die getrennte Test-App mit eigenen Testdaten.

Die separate Test-App kombiniert Statistik und Aussprachekorrektur. Ihre Paketkennung, Testdaten und Bezeichnung sind nicht Bestandteil der Produktänderung. Die ursprüngliche App-Installation wurde beim Gerätetest nicht ersetzt.
