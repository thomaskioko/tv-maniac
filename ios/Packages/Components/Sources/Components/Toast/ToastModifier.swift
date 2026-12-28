import DesignSystem
import SwiftUI

public struct ToastModifier: ViewModifier {
    @Binding var toast: Toast?
    let tag: String?
    @Environment(\.hapticFeedbackEnabled) private var hapticFeedbackEnabled
    @State private var workItem: DispatchWorkItem?
    @State private var dragOffsetX: CGFloat = 0
    @State private var dragOffsetY: CGFloat = 0

    public func body(content: Content) -> some View {
        content
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .overlay(
                ZStack {
                    mainToastView()
                }
                .animation(.spring(), value: toast)
            )
            .onChange(of: toast, initial: true) { _, _ in
                showToast()
            }
    }

    @ViewBuilder func mainToastView() -> some View {
        if let toast {
            VStack {
                ToastView(
                    type: toast.type,
                    title: toast.title,
                    message: toast.message,
                    onCancelTapped: {
                        dismissToast()
                    }
                )
                .testTag(tag)
                .offset(x: dragOffsetX, y: dragOffsetY)
                .opacity(1.0 - max(abs(dragOffsetX) / 300.0, abs(dragOffsetY) / 240.0))
                .highPriorityGesture(
                    DragGesture()
                        .onChanged { value in
                            dragOffsetX = value.translation.width
                            dragOffsetY = min(0, value.translation.height)
                        }
                        .onEnded { value in
                            let predicted = value.predictedEndTranslation
                            let isFlingUp = predicted.height < -300
                            let isFlingHorizontal = abs(predicted.width) > 300

                            if value.translation.height < -50 || isFlingUp {
                                dismissToast()
                            } else if abs(value.translation.width) > 50 || isFlingHorizontal {
                                dismissToast()
                            } else {
                                withAnimation(.spring()) {
                                    dragOffsetX = 0
                                    dragOffsetY = 0
                                }
                            }
                        }
                )

                Spacer()
            }
            .transition(.move(edge: .top).combined(with: .opacity))
        }
    }

    private func showToast() {
        workItem?.cancel()
        workItem = nil

        guard let toast else {
            return
        }

        dragOffsetX = 0
        dragOffsetY = 0
        Haptics.impact(isEnabled: hapticFeedbackEnabled, style: .light)

        let isRunningUITests = ProcessInfo.processInfo.environment["TVMANIAC_STUB_SCENARIO"] != nil
        if let duration = toast.duration, duration > 0, !isRunningUITests {
            let task = DispatchWorkItem {
                guard self.toast == toast else { return }
                dismissToast()
            }

            workItem = task
            DispatchQueue.main.asyncAfter(deadline: .now() + duration, execute: task)
        }
    }

    private func dismissToast() {
        toast?.onDismiss?()
        withAnimation {
            toast = nil
        }

        workItem?.cancel()
        workItem = nil
    }
}

public extension View {
    func toastView(toast: Binding<Toast?>, tag: String? = nil) -> some View {
        modifier(ToastModifier(toast: toast, tag: tag))
    }

    func sheetToastView(toast: Binding<Toast?>) -> some View {
        overlay { Color.clear.allowsHitTesting(false).toastView(toast: toast) }
    }
}
