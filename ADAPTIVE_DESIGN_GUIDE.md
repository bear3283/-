# 🎨 적응형 디자인 가이드 (Adaptive Design Guide)

> Musicon 앱의 태블릿 및 다양한 화면 크기 지원 전략

---

## 📱 개요

Musicon 앱을 **모든 디바이스**에서 최적의 경험을 제공하도록 적응형 디자인을 구현합니다.

### 지원 디바이스
- **Android**: 스마트폰 (Compact) ~ 태블릿 (Expanded)
- **iOS**: iPhone (Compact) ~ iPad (Regular/Expanded)

### 핵심 원칙
1. **반응형 레이아웃**: 화면 크기에 따라 자동 조정
2. **적응형 네비게이션**: 작은 화면은 Bottom Nav, 큰 화면은 NavigationRail/Sidebar
3. **다중 패널**: 태블릿에서는 Master-Detail 동시 표시
4. **최적화된 간격**: 화면 크기별 적절한 Padding/Spacing

---

## 🎯 화면 크기 분류

### Android (WindowSizeClass)
```kotlin
enum class WindowSize {
    COMPACT,    // < 600dp (스마트폰 세로)
    MEDIUM,     // 600-840dp (스마트폰 가로, 작은 태블릿)
    EXPANDED    // > 840dp (태블릿, 폴더블 펼침)
}
```

### iOS (Size Class)
```swift
// Horizontal Size Class
.compact    // iPhone 세로, iPhone 가로 (일부)
.regular    // iPad 모든 방향, iPhone 가로 (Plus/Max)

// Vertical Size Class
.compact    // iPhone 가로
.regular    // iPhone 세로, iPad 모든 방향
```

---

## 🏗️ 레이아웃 전략

### 1. Navigation Pattern

#### 📱 Compact (스마트폰)
```
┌─────────────────┐
│                 │
│   Content       │
│                 │
│                 │
├─────────────────┤
│ ◉ Songs  ◎ Sets│  ← Bottom Navigation
└─────────────────┘
```

#### 📱 Medium (작은 태블릿)
```
┌─────────────────┐
│                 │
│   Content       │
│                 │
│                 │
├─────────────────┤
│ ◉ Songs  ◎ Sets│  ← Bottom Navigation (유지)
└─────────────────┘
```

#### 📱 Expanded (태블릿)
```
┌───┬─────────────┐
│ ◉ │             │
│   │   Content   │  ← NavigationRail/Sidebar
│ ◎ │             │
│   │             │
└───┴─────────────┘
```

### 2. List-Detail Pattern

#### 📱 Compact (스마트폰)
**Navigation Stack**
```
List Screen → Detail Screen
(전체 화면)    (전체 화면)
```

#### 📱 Expanded (태블릿)
**Split View (Master-Detail)**
```
┌──────────┬───────────────┐
│          │               │
│  List    │    Detail     │
│  (30%)   │    (70%)      │
│          │               │
└──────────┴───────────────┘
```

### 3. Grid Layout

#### 📱 Compact
```kotlin
// 1 Column
LazyVerticalGrid(
    columns = GridCells.Fixed(1)
)
```

#### 📱 Medium
```kotlin
// 2 Columns
LazyVerticalGrid(
    columns = GridCells.Fixed(2)
)
```

#### 📱 Expanded
```kotlin
// 3-4 Columns
LazyVerticalGrid(
    columns = GridCells.Adaptive(minSize = 300.dp)
)
```

---

## 🛠️ 구현 방법

### Android (Jetpack Compose)

#### 1. WindowSizeClass 유틸리티
```kotlin
// ui/theme/WindowSize.kt
@Composable
fun calculateWindowSizeClass(): WindowSize {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    return when {
        screenWidth < 600.dp -> WindowSize.COMPACT
        screenWidth < 840.dp -> WindowSize.MEDIUM
        else -> WindowSize.EXPANDED
    }
}
```

#### 2. 적응형 Navigation
```kotlin
// ui/navigation/AdaptiveNavigation.kt
@Composable
fun AdaptiveNavigation(
    windowSize: WindowSize,
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    when (windowSize) {
        WindowSize.COMPACT, WindowSize.MEDIUM -> {
            // Bottom Navigation
            BottomNavigation { ... }
        }
        WindowSize.EXPANDED -> {
            // Navigation Rail (좌측 사이드바)
            NavigationRail { ... }
        }
    }
}
```

#### 3. 적응형 Layout
```kotlin
// ui/screens/song/SongListScreen.kt
@Composable
fun SongListScreen(
    windowSize: WindowSize,
    songs: List<Song>,
    onSongClick: (Song) -> Unit,
    selectedSong: Song?
) {
    when (windowSize) {
        WindowSize.COMPACT -> {
            // 전체 화면 리스트
            SongListOnly(songs, onSongClick)
        }
        WindowSize.EXPANDED -> {
            // Master-Detail
            Row {
                // Master (30%)
                Box(Modifier.weight(0.3f)) {
                    SongListOnly(songs, onSongClick)
                }
                // Detail (70%)
                Box(Modifier.weight(0.7f)) {
                    selectedSong?.let { SongDetail(it) }
                }
            }
        }
        else -> {
            // Medium: 리스트만 (선택 시 전체화면 Detail)
            SongListOnly(songs, onSongClick)
        }
    }
}
```

#### 4. 적응형 Spacing
```kotlin
// ui/theme/Spacing.kt
@Composable
fun adaptiveSpacing(windowSize: WindowSize): Spacing {
    return when (windowSize) {
        WindowSize.COMPACT -> Spacing(
            xs = 4.dp, sm = 8.dp, md = 12.dp, lg = 16.dp
        )
        WindowSize.MEDIUM -> Spacing(
            xs = 6.dp, sm = 12.dp, md = 16.dp, lg = 20.dp
        )
        WindowSize.EXPANDED -> Spacing(
            xs = 8.dp, sm = 16.dp, md = 20.dp, lg = 24.dp
        )
    }
}
```

### iOS (SwiftUI)

#### 1. Size Class 감지
```swift
// Utilities/DeviceType.swift (기존 확장)
@Environment(\.horizontalSizeClass) var horizontalSizeClass
@Environment(\.verticalSizeClass) var verticalSizeClass

var isCompact: Bool {
    horizontalSizeClass == .compact
}

var isRegular: Bool {
    horizontalSizeClass == .regular
}
```

#### 2. 적응형 Navigation
```swift
// Views/RootView.swift (기존 수정)
struct RootView: View {
    @Environment(\.horizontalSizeClass) var horizontalSizeClass

    var body: some View {
        if horizontalSizeClass == .compact {
            // Bottom TabView (iPhone)
            TabView { ... }
        } else {
            // NavigationSplitView (iPad)
            NavigationSplitView {
                // Sidebar
                List { ... }
            } detail: {
                // Content
            }
        }
    }
}
```

#### 3. Master-Detail Pattern
```swift
// Views/Songs/SongListView.swift (개선)
struct SongListView: View {
    @Environment(\.horizontalSizeClass) var horizontalSizeClass
    @State private var selectedSong: Song?

    var body: some View {
        if horizontalSizeClass == .regular {
            // iPad: Master-Detail
            NavigationSplitView {
                // Master
                songList
            } detail: {
                // Detail
                if let song = selectedSong {
                    SongDetailView(song: song)
                }
            }
        } else {
            // iPhone: Navigation Stack
            NavigationStack {
                songList
            }
        }
    }
}
```

#### 4. Grid Columns
```swift
// Components/Songs/SongGrid.swift
struct SongGrid: View {
    @Environment(\.horizontalSizeClass) var horizontalSizeClass
    let songs: [Song]

    var columns: [GridItem] {
        if horizontalSizeClass == .regular {
            // iPad: 3 columns
            Array(repeating: GridItem(.flexible()), count: 3)
        } else {
            // iPhone: 1-2 columns
            Array(repeating: GridItem(.flexible()), count: 1)
        }
    }

    var body: some View {
        LazyVGrid(columns: columns) {
            ForEach(songs) { song in
                SongCard(song: song)
            }
        }
    }
}
```

---

## 📐 화면별 적용 전략

### 1. 곡 목록 (SongListScreen)

| 화면 크기 | 레이아웃 | 컬럼 수 | Navigation |
|----------|---------|--------|-----------|
| Compact | 리스트 | 1 | Bottom Nav |
| Medium | 리스트/그리드 | 2 | Bottom Nav |
| Expanded | Master-Detail | 3 (리스트) | Rail/Sidebar |

**구현 우선순위**:
1. ✅ Compact (현재 구현됨)
2. 🔄 Medium (그리드 추가)
3. 🚀 Expanded (Master-Detail + Rail)

### 2. 곡 상세 (SongDetailScreen)

| 화면 크기 | 레이아웃 | 특징 |
|----------|---------|------|
| Compact | 전체화면 | 시트/전체화면 모달 |
| Medium | 전체화면 | 더 넓은 간격 |
| Expanded | 우측 패널 | Master와 동시 표시 |

### 3. 세트리스트 (SetlistScreen)

| 화면 크기 | 레이아웃 | 특징 |
|----------|---------|------|
| Compact | 리스트 → 상세 | Stack Navigation |
| Medium | 리스트 → 상세 | 더 넓은 카드 |
| Expanded | Master-Detail | 좌측 리스트 + 우측 상세 |

### 4. 악보 뷰어 (SheetMusicView)

| 화면 크기 | 레이아웃 | 특징 |
|----------|---------|------|
| Compact | 전체화면 | 세로 스크롤 |
| Medium | 전체화면 | 1.5x 크기 |
| Expanded | 전체화면 | 2x 크기, 좌우 여백 |

---

## 🎨 디자인 토큰 (Design Tokens)

### Spacing (Android)
```kotlin
// ui/theme/Spacing.kt
data class Spacing(
    val xs: Dp,
    val sm: Dp,
    val md: Dp,
    val lg: Dp,
    val xl: Dp,
    val xxl: Dp
)

object SpacingTokens {
    val compact = Spacing(
        xs = 4.dp, sm = 8.dp, md = 12.dp,
        lg = 16.dp, xl = 20.dp, xxl = 32.dp
    )

    val medium = Spacing(
        xs = 6.dp, sm = 12.dp, md = 16.dp,
        lg = 20.dp, xl = 24.dp, xxl = 40.dp
    )

    val expanded = Spacing(
        xs = 8.dp, sm = 16.dp, md = 20.dp,
        lg = 24.dp, xl = 32.dp, xxl = 48.dp
    )
}
```

### Typography Scale
```kotlin
// ui/theme/Type.kt
fun typographyForWindowSize(windowSize: WindowSize) = Typography(
    displayLarge = when (windowSize) {
        WindowSize.COMPACT -> TextStyle(fontSize = 32.sp)
        WindowSize.MEDIUM -> TextStyle(fontSize = 36.sp)
        WindowSize.EXPANDED -> TextStyle(fontSize = 40.sp)
    },
    // ... 나머지 텍스트 스타일
)
```

---

## 🚀 구현 로드맵

### Phase 1: 기초 인프라 (1일)
- [x] WindowSizeClass 유틸리티 (Android)
- [x] DeviceType 유틸리티 (iOS - 기존)
- [ ] Adaptive Spacing 시스템
- [ ] Adaptive Typography

### Phase 2: Navigation (2일)
- [ ] Android: NavigationRail 구현
- [ ] iOS: NavigationSplitView 구현
- [ ] 화면 크기별 Navigation 전환 로직
- [ ] Deep Link 호환성 확보

### Phase 3: Master-Detail (2-3일)
- [ ] Android: Pane Scaffold (곡 목록)
- [ ] iOS: NavigationSplitView (곡 목록)
- [ ] Android: Pane Scaffold (세트리스트)
- [ ] iOS: NavigationSplitView (세트리스트)
- [ ] 선택 상태 관리

### Phase 4: Grid Layout (1일)
- [ ] Android: LazyVerticalGrid (곡)
- [ ] iOS: LazyVGrid (곡)
- [ ] 적응형 컬럼 수 계산
- [ ] 카드 크기 최적화

### Phase 5: Detail Screen Optimization (1일)
- [ ] 태블릿용 넓은 레이아웃
- [ ] 악보 이미지 더 크게 표시
- [ ] 섹션 편집 UI 개선
- [ ] 간격 및 타이포그래피 조정

### Phase 6: 테스트 및 최적화 (1일)
- [ ] 다양한 디바이스 테스트
- [ ] 회전 지원 확인
- [ ] 성능 최적화
- [ ] 접근성 검증

**총 예상 기간**: 8-9일

---

## 📱 디바이스 테스트 매트릭스

### Android
| 디바이스 | 크기 | 해상도 | 테스트 항목 |
|---------|------|--------|-----------|
| Pixel 6 | Compact | 411x915 dp | Bottom Nav, 리스트 |
| Pixel 7 Pro | Compact | 412x892 dp | Bottom Nav, 리스트 |
| Galaxy Tab S8 | Expanded | 753x1138 dp | Rail, Master-Detail |
| Pixel Fold (펼침) | Expanded | 841x1800 dp | Rail, Master-Detail |

### iOS
| 디바이스 | Size Class | 테스트 항목 |
|---------|-----------|-----------|
| iPhone 14 | Compact/Regular | TabView, 리스트 |
| iPhone 14 Pro Max | Compact/Regular | TabView, 리스트 |
| iPad Air (11") | Regular/Regular | SplitView, Master-Detail |
| iPad Pro (12.9") | Regular/Regular | SplitView, Master-Detail |

---

## 🎯 우선순위

### P0 (필수)
1. WindowSizeClass/SizeClass 유틸리티
2. 태블릿용 NavigationRail/Sidebar
3. Master-Detail 패턴 (곡 목록)

### P1 (중요)
4. Master-Detail 패턴 (세트리스트)
5. Grid Layout
6. Adaptive Spacing

### P2 (선택)
7. Adaptive Typography
8. 폴더블 최적화
9. 가로 모드 특별 처리

---

## 📚 참고 자료

### Android
- [Material Design: Large Screens](https://m3.material.io/foundations/layout/applying-layout/large-screens)
- [Jetpack Compose: WindowSizeClass](https://developer.android.com/guide/topics/large-screens/support-different-screen-sizes)
- [Adaptive Layouts](https://developer.android.com/jetpack/compose/layouts/adaptive)

### iOS
- [Human Interface Guidelines: Layout](https://developer.apple.com/design/human-interface-guidelines/layout)
- [Size Classes](https://developer.apple.com/design/human-interface-guidelines/layout#iOS-iPadOS-size-classes)
- [NavigationSplitView](https://developer.apple.com/documentation/swiftui/navigationsplitview)

---

**작성일**: 2025-11-05
**버전**: 1.0
**상태**: 계획 단계 🚀
