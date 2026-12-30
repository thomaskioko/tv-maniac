//
//  SplashView.swift
//  tv-maniac
//
//  Created by Thomas Kioko on 12/8/24.
//  Copyright © 2024 orgName. All rights reserved.
//

import Components
import DesignSystem
import SwiftUI

public struct SplashView: View {
    @Environment(\.appTheme) private var theme
    @State private var isActive = false
    @State private var isLogoTimeOver = false
    @State private var logoScale: CGFloat = 0.6
    @State private var logoOpacity: Double = 0
    private let isFetching: Bool
    private let content: AnyView

    public init(isFetching: Bool, @ViewBuilder content: @escaping () -> some View) {
        self.isFetching = isFetching
        self.content = AnyView(content())
    }

    public var body: some View {
        if isActive {
            content
                .transition(.opacity)
        } else {
            ZStack {
                TvManiacAppIcon.image()
                    .resizable()
                    .scaledToFit()
                    .frame(width: 180, height: 180)
                    .clipShape(Circle())
                    .scaleEffect(logoScale)
                    .opacity(logoOpacity)
            }
            .appScreen()
            .onAppear {
                withAnimation(.easeOut(duration: 0.4)) {
                    logoScale = 1.0
                    logoOpacity = 1.0
                }
                DispatchQueue.main.asyncAfter(deadline: .now() + 0.6) {
                    isLogoTimeOver = true
                }
            }
            .onChange(of: isLogoTimeOver && !isFetching) { _, isReady in
                guard isReady else { return }
                withAnimation(.easeInOut(duration: 0.2)) {
                    isActive = true
                }
            }
        }
    }
}
