# Vorläufige Abzeichenmotive

Die App verwendet vorläufig die zuletzt erstellte **Variante B** aus dem Chat „Abzeichen als SVG erstellen“.

Quelle: [Motivvergleich A / B](https://chatgpt.com/space/page_3144d28593688191bd1199e672c8fba3). Die 80 Motive wurden aus den dort gespeicherten SVG-Formen und Farbpaletten übernommen. Es wurden keine neuen Motive erfunden.

Unter `app/src/main/assets/badges/<Übungs-ID>/` liegen pro Übung acht eigenständige SVG-Dateien: `1_gray.svg` und `1_gold.svg` bis `4_gray.svg` und `4_gold.svg`. Die Stufen entsprechen 250, 1.000, 3.000 und 10.000 Aufrufen. Eigene Übungen verwenden den Ordner `custom`.

Zum späteren Austausch eines Motivs beide SVG-Dateien derselben Stufe ersetzen. Die Zuordnung hängt an Übungs-ID und Stufe, nicht am sichtbaren Namen. Die Dateien werden lokal mit Coil SVG gerendert; zum Anzeigen ist kein Netz nötig.

Übersicht und Sammlung zeigen das Motiv des zuletzt erreichten Titels; vor der ersten erreichten Stufe das graue Motiv der ersten Stufe. Die Detailansicht zeigt alle vier individuellen Motive. Gold bedeutet erreicht, Grau bedeutet noch nicht erreicht. Die Sterne in den SVGs kennzeichnen die jeweilige Stufe. Die Namenssichtbarkeit bleibt davon unabhängig: ab dem ersten gezählten Aufruf sind alle vier Titel sichtbar.

Der Gerätetest `allBadgeArtworkDecodesOffline` prüft alle 160 SVGs einschließlich der Zuordnung eigener Übungen.
