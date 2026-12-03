import Foundation
import os
import Sentry

final class SentryEventFilter {
    private struct State {
        var pendingCrashId: SentryId?
        var didStoreCrash = false
    }

    private let state = OSAllocatedUnfairLock(initialState: State())
    private let storeCrash: (Event) -> Void

    init(storeCrash: @escaping (Event) -> Void) {
        self.storeCrash = storeCrash
    }

    func expectCrash(_ event: Event) {
        state.withLock {
            $0.pendingCrashId = event.eventId
            $0.didStoreCrash = false
        }
    }

    func takeStoredCrash() -> Bool {
        state.withLock {
            let didStoreCrash = $0.didStoreCrash
            $0 = State()
            return didStoreCrash
        }
    }

    func beforeSend(_ event: Event) -> Event? {
        if SentryEvents.isKotlinTerminationReport(event) {
            return nil
        }
        let isPendingCrash = state.withLock { $0.pendingCrashId == event.eventId }
        guard isPendingCrash else {
            return event
        }
        storeCrash(event)
        state.withLock {
            $0.pendingCrashId = nil
            $0.didStoreCrash = true
        }
        return nil
    }
}
