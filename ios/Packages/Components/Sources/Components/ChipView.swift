//
//  ChipView.swift
//  tv-maniac
//
//  Created by Thomas Kioko on 20.12.23.
//  Copyright © 2023 orgName. All rights reserved.
//

import DesignSystem
import SwiftUI

public struct ChipView: View {
    @Environment(\.appTheme) private var theme
    private let label: String
    private let isSelected: Bool
    private let action: (() -> Void)?

    public init(
        label: String,
        isSelected: Bool = false,
        action: (() -> Void)? = nil
    ) {
        self.label = label
        self.isSelected = isSelected
        self.action = action
    }

    public var body: some View {
        Button(action: action ?? {}) {
            Text(label)
                .textStyle(theme.typography.bodyMedium)
                .foregroundStyle(theme.colors.onPill ?? theme.colors.secondary)
                .padding(.horizontal, theme.spacing.small)
                .padding(.vertical, theme.spacing.xSmall)
                .background(theme.colors.pill ?? theme.colors.secondary.opacity(isSelected ? 0.24 : 0.08))
                .cornerRadius(theme.shapes.small)
                .overlay(
                    RoundedRectangle(cornerRadius: theme.shapes.small)
                        .strokeBorder(isSelected ? theme.colors.onPill ?? .clear : .clear)
                )
        }
        .allowsHitTesting(action != nil)
        .accessibilityRemoveTraits(action == nil ? .isButton : [])
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

#Preview {
    HStack {
        ChipView(label: "Drama")
        ChipView(label: "Action")
        ChipView(label: "Horror")
    }
}
