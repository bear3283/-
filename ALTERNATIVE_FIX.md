# 🔧 대체 해결 방법 - Extension 함수 문제

## 문제
Extension 함수 `WindowSize.shouldShowNavigationRail()`이 import로도 인식되지 않는 경우

## ✅ 해결 방법 1: Kotlin 파일 재컴파일

### Android Studio에서:
1. **WindowSize.kt 파일 열기**
2. **Build** 메뉴 → **Recompile 'WindowSize.kt'**
3. **Gradle Sync** 다시 실행
4. **Clean & Rebuild Project**

## ✅ 해결 방법 2: Extension 함수를 일반 함수로 변경

만약 위 방법으로도 안 되면, Extension 함수 대신 일반 함수를 사용합니다.

### WindowSize.kt 수정

**변경 전 (Extension 함수)**:
```kotlin
fun WindowSize.shouldShowNavigationRail(): Boolean = this == WindowSize.EXPANDED
```

**변경 후 (일반 함수)**:
```kotlin
fun shouldShowNavigationRail(windowSize: WindowSize): Boolean =
    windowSize == WindowSize.EXPANDED
```

### AdaptiveNavigation.kt 수정

**변경 전**:
```kotlin
if (windowSize.shouldShowNavigationRail()) {
```

**변경 후**:
```kotlin
if (shouldShowNavigationRail(windowSize)) {
```

## ✅ 해결 방법 3: Companion Object 사용

WindowSize enum에 companion object 추가:

```kotlin
enum class WindowSize {
    COMPACT,
    MEDIUM,
    EXPANDED;

    companion object {
        fun WindowSize.shouldShowNavigationRail(): Boolean =
            this == EXPANDED
    }
}
```

## ✅ 해결 방법 4: 인라인 조건문 사용

Extension 함수를 아예 사용하지 않고 직접 비교:

**AdaptiveNavigation.kt**:
```kotlin
if (windowSize == WindowSize.EXPANDED) {
    // NavigationRail
    NavigationRailLayout(...)
} else {
    // BottomNavigation
    BottomNavigationLayout(...)
}
```

이 방법이 가장 간단하고 확실합니다!

---

**권장 순서**:
1. Import 추가 (이미 완료) → 빌드
2. Recompile WindowSize.kt → 빌드
3. 인라인 조건문으로 변경 (가장 확실)
