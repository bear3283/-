# 🔍 미사용 파라미터 검증 결과

## 분석 일시
2025-11-05

## 검증 결과 요약

### ✅ 1. `onSongClick` (SetlistDetailScreen.kt:34)
**상태**: 진짜 사용되지 않음 ❌
**파라미터**: `onSongClick: (UUID) -> Unit`

**분석**:
- 파일 전체 검색 결과: 선언부에만 존재, 실제 호출 없음
- **이유**: SetlistDetailScreen에서 개별 곡 클릭 시 상세 화면으로 이동하는 기능이 구현되지 않음
- **영향**: 현재는 없음 (콘티 내 곡 목록만 표시)

**권장 조치**:
- **옵션 1**: 파라미터 제거 (현재 기능에 맞춤)
- **옵션 2**: 기능 구현 (곡 카드 클릭 시 `onSongClick` 호출)

**구현 예시** (옵션 2):
```kotlin
SetlistItemCard(
    item = item,
    onClick = {
        item.originalSong?.let { onSongClick(it.id) }
    }
)
```

---

### ✅ 2. `dateFormat` (SetlistDetailScreen.kt:40)
**상태**: 진짜 사용되지 않음 ❌
**변수**: `val dateFormat = SimpleDateFormat("yyyy년 MM월 dd일", Locale.KOREAN)`

**분석**:
- 선언만 되고 실제 사용처 없음
- **이유**: 날짜 포맷팅이 다른 방식으로 처리되거나 아직 구현 안 됨
- **영향**: 메모리 낭비 (미미)

**권장 조치**:
- **옵션 1**: 변수 제거
- **옵션 2**: 날짜 표시 기능 구현

**구현 예시** (옵션 2):
```kotlin
val dateFormat = SimpleDateFormat("yyyy년 MM월 dd일", Locale.KOREAN)

// UI에서 사용
Text(
    text = setlist.performanceDate?.let {
        dateFormat.format(it)
    } ?: "날짜 미정"
)
```

---

### ✅ 3. `setlistId` (SetlistViewModel.kt:213)
**상태**: 진짜 사용되지 않음 ❌
**파라미터**: `fun moveItem(setlistId: UUID, fromIndex: Int, toIndex: Int)`

**분석**:
- 함수 내부에서 `_detailUiState.value.setlist`를 직접 사용
- `setlistId` 파라미터는 사용하지 않고 현재 상태에서 가져옴

**코드 분석**:
```kotlin
fun moveItem(setlistId: UUID, fromIndex: Int, toIndex: Int) {
    viewModelScope.launch {
        val currentSetlist = _detailUiState.value.setlist ?: return@launch
        // ↑ setlistId 파라미터를 사용하지 않고 state에서 직접 가져옴

        // ... 나머지 로직
    }
}
```

**이유**:
- ViewModel이 이미 현재 setlist를 state로 관리 중
- 파라미터로 전달할 필요 없음

**권장 조치**:
- **옵션 1**: 파라미터 제거 (권장)
- **옵션 2**: 파라미터 사용하도록 로직 변경

---

## 📊 종합 결론

| 항목 | 위치 | 실제 미사용 | 권장 조치 |
|-----|------|-----------|----------|
| `onSongClick` | SetlistDetailScreen:34 | ✅ Yes | 제거 또는 기능 구현 |
| `dateFormat` | SetlistDetailScreen:40 | ✅ Yes | 제거 또는 날짜 표시 구현 |
| `setlistId` | SetlistViewModel:213 | ✅ Yes | 파라미터 제거 |

**전체 검증 결과**: 3개 모두 실제로 사용되지 않음

---

## 🔧 수정 제안

### 1. 간단한 수정 (미사용 제거)

#### SetlistDetailScreen.kt
```kotlin
// Before
fun SetlistDetailScreen(
    setlistId: UUID,
    onNavigateBack: () -> Unit,
    onEditClick: (UUID) -> Unit,
    onAddSongClick: (UUID) -> Unit,
    onSongClick: (UUID) -> Unit,  // ← 제거
    viewModel: SetlistViewModel = hiltViewModel()
)

// After
fun SetlistDetailScreen(
    setlistId: UUID,
    onNavigateBack: () -> Unit,
    onEditClick: (UUID) -> Unit,
    onAddSongClick: (UUID) -> Unit,
    // onSongClick 제거
    viewModel: SetlistViewModel = hiltViewModel()
)

// dateFormat 제거
// val dateFormat = SimpleDateFormat("yyyy년 MM월 dd일", Locale.KOREAN)
```

#### SetlistViewModel.kt
```kotlin
// Before
fun moveItem(setlistId: UUID, fromIndex: Int, toIndex: Int) {

// After
fun moveItem(fromIndex: Int, toIndex: Int) {
```

### 2. 기능 구현 (옵션)

만약 곡 클릭 기능이 필요하다면:

```kotlin
// SetlistDetailScreen.kt
LazyColumn {
    itemsIndexed(items) { index, item ->
        SetlistItemCard(
            item = item,
            onReorder = { /* ... */ },
            onDelete = { /* ... */ },
            onClick = {
                // 원곡이 있으면 상세 화면으로 이동
                item.originalSong?.let { song ->
                    onSongClick(song.id)
                }
            }
        )
    }
}
```

---

## 📝 MusiconNavHost.kt 수정 필요

`onSongClick` 제거 시 Navigation 호출부도 수정 필요:

**Before**:
```kotlin
composable(Screen.SetlistDetail.route) {
    SetlistDetailScreen(
        setlistId = setlistId,
        onNavigateBack = { navController.popBackStack() },
        onEditClick = { /* ... */ },
        onAddSongClick = { /* ... */ },
        onSongClick = { songId ->  // ← 제거
            navController.navigate(Screen.SongDetail.createRoute(songId.toString()))
        }
    )
}
```

**After**:
```kotlin
composable(Screen.SetlistDetail.route) {
    SetlistDetailScreen(
        setlistId = setlistId,
        onNavigateBack = { navController.popBackStack() },
        onEditClick = { /* ... */ },
        onAddSongClick = { /* ... */ }
        // onSongClick 제거
    )
}
```

---

## ⚠️ 영향도 분석

### 낮은 영향
- **dateFormat 제거**: 다른 코드에 영향 없음
- **setlistId 제거**: 함수 시그니처 변경만 필요

### 중간 영향
- **onSongClick 제거**:
  - SetlistDetailScreen 시그니처 변경
  - MusiconNavHost.kt 호출부 수정 필요
  - 컴파일 오류 발생 → 수정 필요

---

## ✅ 최종 권장사항

### 즉시 수정 (Warning 제거)
1. `dateFormat` 변수 제거
2. `SetlistViewModel.moveItem()` 에서 `setlistId` 파라미터 제거

### 선택적 수정 (기능 설계 결정 필요)
3. `onSongClick` 파라미터:
   - **제거**: 콘티 내에서 곡 상세 보기 기능이 불필요한 경우
   - **구현**: 콘티 내 곡 클릭 → 원곡 상세 화면으로 이동 기능이 필요한 경우

**추천**: 사용자 경험을 고려하여 `onSongClick` 기능 구현 권장
- 콘티 내 곡을 클릭하면 원곡 정보를 확인할 수 있으면 유용

---

**분석 완료일**: 2025-11-05
**검증 방법**: 파일 전체 grep 검색 + 코드 분석
**신뢰도**: ⭐⭐⭐⭐⭐ (100%)
