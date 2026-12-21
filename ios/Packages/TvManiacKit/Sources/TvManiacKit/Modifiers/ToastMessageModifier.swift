import Components
import SwiftUI
import TvManiac

public extension View {
    func showToast(
        _ toast: Binding<Toast?>,
        for message: ViewUiMessage?,
        type: ToastStyle = .error,
        title: String = String(.label_error),
        onDismiss: @escaping (Int64) -> Void
    ) -> some View {
        onChange(of: message, initial: true) { _, newValue in
            guard let newValue else {
                if toast.wrappedValue?.messageId != nil {
                    toast.wrappedValue = nil
                }
                return
            }
            toast.wrappedValue = Toast(
                type: type,
                title: title,
                message: newValue.message,
                messageId: newValue.id,
                onDismiss: { onDismiss(newValue.id) }
            )
        }
    }
}
