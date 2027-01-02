import DesignSystem
import SwiftUI

public struct CatalogScreen: View {
    @Environment(\.colorScheme) private var colorScheme
    @State private var pickedTheme: CatalogTheme?

    public init() {
        TvManiacTypographyScheme.configure()
    }

    public var body: some View {
        NavigationStack {
            CatalogList(selection: selection)
        }
        .appTheme(selection.wrappedValue.theme)
        .tint(selection.wrappedValue.theme.colors.onBackground)
        .preferredColorScheme(pickedTheme?.colorScheme)
    }

    private var selection: Binding<CatalogTheme> {
        Binding(
            get: { pickedTheme ?? (colorScheme == .dark ? .dark : .light) },
            set: { pickedTheme = $0 }
        )
    }
}

private struct CatalogList: View {
    @Environment(\.appTheme) private var theme
    @Binding var selection: CatalogTheme

    var body: some View {
        List(CatalogPage.allCases) { page in
            NavigationLink {
                CatalogPageView(page: page, selection: $selection)
            } label: {
                Text(page.rawValue)
                    .textStyle(theme.typography.bodyLarge)
                    .foregroundStyle(theme.colors.onSurface)
            }
            .listRowBackground(theme.colors.surface)
        }
        .scrollContentBackground(.hidden)
        .background(theme.colors.background)
        .navigationTitle("Catalog")
        .toolbar { ThemeMenu(selection: $selection) }
    }
}

private struct CatalogPageView: View {
    @Environment(\.appTheme) private var theme
    let page: CatalogPage
    @Binding var selection: CatalogTheme

    var body: some View {
        ScrollView {
            page.content
        }
        .background(theme.colors.background)
        .navigationTitle(page.rawValue)
        .toolbar { ThemeMenu(selection: $selection) }
    }
}

private struct ThemeMenu: View {
    @Binding var selection: CatalogTheme

    var body: some View {
        Menu {
            Picker("Theme", selection: $selection) {
                ForEach(CatalogTheme.allCases) { catalogTheme in
                    Text(catalogTheme.rawValue).tag(catalogTheme)
                }
            }
        } label: {
            Label("Theme", systemImage: "paintpalette")
        }
    }
}

#Preview {
    CatalogScreen()
}
