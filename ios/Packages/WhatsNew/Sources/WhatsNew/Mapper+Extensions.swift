import TvManiac
import WhatsNewUI

extension WhatsNewState {
    func toSwift() -> WhatsNewScreen.State {
        WhatsNewScreen.State(
            title: title,
            version: version,
            highlights: Array(highlights).enumerated().map { index, highlight in
                WhatsNewScreen.Highlight(id: index, title: highlight.title, subtitle: highlight.subtitle)
            },
            continueLabel: continueLabel,
            settingsHint: settingsHint,
            closeLabel: closeLabel
        )
    }
}
