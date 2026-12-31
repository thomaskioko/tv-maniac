import ChangeLogUI

enum ChangeLogFixtures {
    static let oneVersion = state(releases: [latest])

    static let threeVersions = state(releases: [
        latest,
        .init(id: 1, version: "0.1.2", date: "Nov 14, 2026", changes: [
            .init(
                id: 0,
                kind: .improved,
                kindLabel: "Improved",
                title: "Faster lists",
                subtitle: "Your lists open sooner and keep their place."
            ),
        ]),
        .init(id: 2, version: "0.1.1", date: "Oct 2, 2026", changes: [
            .init(
                id: 0,
                kind: .fixed,
                kindLabel: "Fixed",
                title: "Account switch",
                subtitle: "Switching accounts no longer gets stuck."
            ),
        ]),
    ])

    static let german = ChangeLogScreen.State(
        title: "Änderungsprotokoll",
        backLabel: "Zurück",
        releases: [
            .init(id: 0, version: "0.2.0", date: "30.12.2026", latestLabel: "Aktuell", changes: [
                .init(
                    id: 0,
                    kind: .new,
                    kindLabel: "Neu",
                    title: "Benachrichtigungseinstellungen",
                    subtitle: "Wähle für jede Serie, wann du eine Erinnerung an die nächste Folge bekommst."
                ),
                .init(
                    id: 1,
                    kind: .improved,
                    kindLabel: "Verbessert",
                    title: "Schnellere Listen",
                    subtitle: "Deine Listen öffnen sich früher und behalten ihre Position."
                ),
            ]),
            .init(id: 1, version: "0.1.2", date: "14.11.2026", changes: [
                .init(
                    id: 0,
                    kind: .fixed,
                    kindLabel: "Behoben",
                    title: "Kontowechsel",
                    subtitle: "Der Wechsel zwischen Konten bleibt nicht mehr hängen."
                ),
            ]),
        ]
    )

    static let french = ChangeLogScreen.State(
        title: "Journal des modifications",
        backLabel: "Retour",
        releases: [
            .init(id: 0, version: "0.2.0", date: "30/12/2026", latestLabel: "Dernière version", changes: [
                .init(id: 0, kind: .new, kindLabel: "Nouveau", title: "Acteurs", subtitle: "Voir leurs séries."),
            ]),
            .init(id: 1, version: "0.1.2", date: "14/11/2026", changes: [
                .init(id: 0, kind: .fixed, kindLabel: "Corrigé", title: "Comptes", subtitle: "Plus de blocage."),
            ]),
        ]
    )

    private static let latest = ChangeLogScreen.Release(
        id: 0,
        version: "0.2.0",
        date: "Dec 30, 2026",
        latestLabel: "Latest",
        changes: [
            .init(id: 0, kind: .new, kindLabel: "New", title: "Meet the cast", subtitle: "Tap a person to see their other shows."),
            .init(
                id: 1,
                kind: .fixed,
                kindLabel: "Fixed",
                title: "Home widget",
                subtitle: "The widget shows your next episode again."
            ),
        ]
    )

    private static func state(releases: [ChangeLogScreen.Release]) -> ChangeLogScreen.State {
        ChangeLogScreen.State(title: "Change log", backLabel: "Back", releases: releases)
    }
}
