# 🔧 Android Build 오류 해결 가이드

## 오류 내용
```
Unresolved reference: shouldShowNavigationRail
```

**파일**: `AdaptiveNavigation.kt:31`
**원인**: Gradle이 새로 추가된 `WindowSize.kt` 파일을 인식하지 못함

---

## ✅ 해결 방법

### 방법 1: Gradle Sync (권장)
1. **Android Studio** 메뉴에서:
   - `File` → `Sync Project with Gradle Files`
   - 또는 툴바의 🐘 Gradle 아이콘 클릭

2. **또는 단축키**:
   - macOS: `Cmd + Shift + O` 입력 후 "Sync Project" 검색
   - 또는: `Tools` → `Android` → `Sync Project with Gradle Files`

3. **동기화 완료 대기**:
   - 빌드 탭에서 "Gradle Sync finished" 메시지 확인

4. **다시 빌드**:
   - `Build` → `Rebuild Project`
   - 또는 단축키: `Cmd + Shift + B` (macOS)

---

### 방법 2: Clean & Rebuild
```bash
# Android Studio Terminal에서 실행
cd "/Users/bear/Library/Mobile Documents/com~apple~CloudDocs/AppleAcademy/Android/Musicon"

# Clean
./gradlew clean

# Rebuild
./gradlew build
```

---

### 방법 3: Invalidate Caches (강력한 방법)
1. **Android Studio** 메뉴:
   - `File` → `Invalidate Caches...`

2. **옵션 선택**:
   - ✅ "Invalidate and Restart" 클릭

3. **Android Studio 재시작 대기**

4. **Gradle Sync 자동 실행 확인**

---

## 🔍 문제 확인

### 파일 확인
```bash
# WindowSize.kt 파일이 정상적으로 생성되었는지 확인
ls -la "app/src/main/java/com/musicon/ui/theme/WindowSize.kt"
```

**예상 출력**:
```
-rw-r--r--  1 bear  staff  3147 Nov  5 14:52 WindowSize.kt
```

### 함수 확인
```bash
# shouldShowNavigationRail 함수가 있는지 확인
grep -n "shouldShowNavigationRail" "app/src/main/java/com/musicon/ui/theme/WindowSize.kt"
```

**예상 출력**:
```
133:fun WindowSize.shouldShowNavigationRail(): Boolean = this == WindowSize.EXPANDED
```

---

## 📱 빌드 후 테스트

### 1. 에뮬레이터에서 실행
```bash
# 앱 실행 (Android Studio에서)
Run → Run 'app' (Shift + F10)
```

### 2. Compact 테스트 (스마트폰)
- **디바이스**: Pixel 6
- **확인사항**:
  - ✅ Bottom Navigation 표시됨 (하단)
  - ✅ NavigationRail 표시 안 됨

### 3. Expanded 테스트 (태블릿)
- **디바이스**: Pixel Tablet 또는 Pixel Fold (펼침)
- **확인사항**:
  - ✅ NavigationRail 표시됨 (좌측)
  - ✅ Bottom Navigation 표시 안 됨

---

## 🚨 여전히 오류가 발생하는 경우

### 1. import 문 확인
`AdaptiveNavigation.kt` 파일 상단에 다음 import가 있는지 확인:
```kotlin
import com.musicon.ui.theme.WindowSize
import com.musicon.ui.theme.shouldShowNavigationRail  // ← 이것도 필요할 수 있음
```

### 2. Extension 함수 import 추가
만약 위 import로도 안 되면, `AdaptiveNavigation.kt`에 명시적으로 import 추가:
```kotlin
import com.musicon.ui.theme.shouldShowNavigationRail
import com.musicon.ui.theme.shouldShowMasterDetail
```

### 3. 패키지 확인
`WindowSize.kt` 파일 첫 줄이 다음과 같은지 확인:
```kotlin
package com.musicon.ui.theme
```

---

## 💡 예방 방법

### 앞으로 새 파일 추가 시:
1. 파일 생성 후 항상 **Gradle Sync** 실행
2. 빌드 전에 **파일 저장** 확인 (Cmd + S)
3. Extension 함수는 명시적 **import** 고려

---

## ✅ 성공 확인

빌드가 성공하면 다음과 같이 표시됩니다:
```
BUILD SUCCESSFUL in 11s
73 actionable tasks: 73 executed
```

**테스트 방법**:
1. 앱 실행
2. 태블릿 에뮬레이터로 전환 (Pixel Tablet)
3. **좌측에 NavigationRail** 표시 확인
4. 스마트폰 에뮬레이터로 전환 (Pixel 6)
5. **하단에 Bottom Navigation** 표시 확인

---

**작성일**: 2025-11-05
**해결 예상 시간**: 1-2분 (Gradle Sync)
**난이도**: ⭐ (매우 쉬움)
