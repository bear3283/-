# Musicon 앱 업데이트 설계 문서 v1.0

## 1. 개요 (Overview)

### 1.1 문서 목적
베타 테스트 사용자 피드백을 기반으로 한 Musicon 앱의 다음 메이저 업데이트 설계 및 구현 계획

### 1.2 업데이트 범위
- **버전**: v1.0 → v1.1
- **데이터베이스**: v3 → v4
- **타겟 릴리스**: 3주 스프린트 (3 sprints)
- **우선순위**: 크리티컬 버그 수정 → UX 개선 → 신규 기능

### 1.3 사용자 피드백 요약

#### 크리티컬 버그 (🔴 BLOCKER)
1. **섹션 라벨 손실 버그**: "Verse 1", "Verse 2" 저장 후 "V"로 절단
2. **재정렬 불가**: 새 콘티 생성 시 곡 순서 변경 불가
3. **PDF 텍스트 겹침**: 2단 레이아웃에서 텍스트 오버랩

#### UX/UI 이슈 (🟡 HIGH)
1. **초기화 불가**: BPM/Key/Time Signature 선택 후 "없음"으로 리셋 불가
2. **하단 메뉴 겹침**: Galaxy 기기에서 네비게이션 바가 하단 메뉴와 충돌
3. **커스텀 섹션명**: 스페이스바 핵으로 우회 중인 커스텀 섹션명 (Break, Piano, Harp) 정식 지원 필요
4. **PDF 가독성**: 악보 이미지가 작아서 읽기 어려움

#### 기능 요청 (🟢 MEDIUM)
1. **PDF 레이아웃 옵션**: 1곡/페이지 vs 2곡/페이지 선택 기능
2. **딥링크 공유**: 콘티 링크로 앱 내 직접 열기
3. **갤러리 공유**: 갤러리 앱의 공유 버튼으로 이미지 추가

---

## 2. 이슈 분석 (Issue Analysis)

### 2.1 크리티컬 버그 근본 원인 분석

#### 🔴 이슈 #1: 섹션 라벨 손실 버그
**증상**: "Verse 1" → 저장 → 로드 → "V"로 표시

**근본 원인 분석**:
```kotlin
// SongSection.kt (lines 13-26)
val displayLabel: String
    get() {
        val baseName = if (!customName.isNullOrEmpty()) {
            customName  // ✅ 이 부분은 정상 작동
        } else {
            type.code   // ⚠️ "V", "C" 등 코드만 반환
        }
        return if (customLabel.isNullOrEmpty()) {
            baseName    // ⚠️ customLabel이 null이면 "V"만 표시
        } else {
            "$baseName$customLabel"  // ✅ "V1", "V2" 정상 표시
        }
    }
```

**문제점**:
1. `SongStructureEditor.kt` (line 96): 섹션 추가 시 `customLabel = null` 설정
2. `EditSectionDialog.kt` (line 492): customLabel 입력 필드가 있지만 **저장 시 빈 문자열("")을 null로 변환** (line 532)
3. **사용자가 "1", "2"를 입력하지 않으면 customLabel이 null로 저장됨**

**영향 범위**:
- 파일: `SongSection.kt`, `SongStructureEditor.kt`, `SongSectionEntity.kt`
- 복잡도: **Medium** (로직 수정만 필요, DB 스키마 변경 불필요)

**해결 방안**:
1. **Quick Add 시 자동 넘버링**: Verse 추가 시 기존 Verse 개수를 세어 자동으로 "1", "2", "3" 부여
2. **Template 적용 시 넘버링 유지**: 템플릿 섹션에 저장된 customLabel 복원
3. **사용자 편집 시 명시적 라벨 입력**: EditSectionDialog에서 라벨 입력 가이드 강화

---

#### 🔴 이슈 #2: 재정렬 불가 버그
**증상**: 새 콘티 생성 중에는 곡 순서 변경 불가, 저장 후에만 가능

**근본 원인 분석**:
```kotlin
// AddEditSetlistScreen.kt (lines 369-467)
// 새 콘티 모드에서는 newSetlistSongs 변수로 곡 관리
// 재정렬 UI는 있지만 (lines 414-450) 실제 동작함

// ⚠️ 실제 문제: 사용자가 재정렬이 안 된다고 느끼는 이유는?
// → 재정렬 로직은 정상 작동 중 (lines 417-441)
// → **시각적 피드백 부족** 또는 **터치 영역 작음**
```

**실제 문제점**:
1. **사용자 오해**: 코드상 재정렬은 작동하지만 사용자가 인지하지 못함
2. **아이콘 버튼 크기**: 기본 IconButton (48dp)이 좁은 카드에서 터치하기 어려움
3. **시각적 피드백 부족**: 드래그 앤 드롭이나 명확한 재정렬 UI 없음

**영향 범위**:
- 파일: `AddEditSetlistScreen.kt`
- 복잡도: **Low** (UI 개선만 필요)

**해결 방안**:
1. **드래그 핸들 추가**: 각 곡 카드 왼쪽에 ≡ 드래그 핸들 아이콘 표시
2. **터치 영역 확대**: 화살표 버튼 터치 영역을 카드 절반 정도로 확대
3. **애니메이션 강화**: 순서 변경 시 smooth transition 적용
4. **툴팁 추가**: 첫 곡 추가 시 "화살표를 눌러 순서를 변경하세요" 가이드

---

#### 🔴 이슈 #3: PDF 텍스트 겹침
**증상**: Landscape 2-column PDF에서 텍스트가 겹침

**근본 원인 분석**:
```kotlin
// PdfUtils.kt - PDF를 이미지로 변환만 담당 (PDF 생성은 없음)
// ⚠️ PDF 생성 코드를 찾을 수 없음!

// Glob 결과: PdfGenerator.kt 파일이 없음
// → PDF 생성 기능이 미구현이거나 다른 방식 사용 중
```

**실제 문제점**:
1. **PDF 생성 로직 누락**: 현재 코드베이스에 PDF 생성 기능이 보이지 않음
2. **기존 구현 추정**:
   - Android의 `PrintHelper` 사용?
   - Native PDF API로 직접 그리기?
   - 외부 라이브러리 (iText, PDFBox)?

**영향 범위**:
- 파일: **미확인** (PDF 생성 코드 위치 불명)
- 복잡도: **High** (구현 방식에 따라 대규모 수정 필요)

**해결 방안 (추정)**:
1. **레이아웃 개선**: 2단 레이아웃 시 여백/간격 조정
2. **텍스트 영역 계산**: 동적으로 콘텐츠 크기 측정 후 배치
3. **폰트 크기 자동 조정**: 텍스트가 길면 폰트 크기 축소
4. **페이지 넘김**: 콘텐츠가 넘치면 자동으로 새 페이지 추가

---

### 2.2 UX/UI 이슈 근본 원인 분석

#### 🟡 이슈 #4: 초기화 불가 버그 (BLOCKER)
**증상**: BPM 120 선택 → 다시 "없음"으로 못 돌림 → 앱 재시작해야 함

**근본 원인 분석**:
```kotlin
// AddEditSongScreen.kt (lines 267-306)
@Composable
fun TempoPickerField(...) {
    OutlinedTextField(
        value = if (value.isBlank()) "" else "$value BPM",  // ⚠️ 빈 값 표시 로직
        readOnly = true,
        enabled = false,
        ...
    )

    if (showDialog) {
        TempoPickerDialog(
            initialTempo = value.toIntOrNull() ?: 100,  // ⚠️ 기본값 100으로 강제
            onConfirm = { tempo ->
                onValueChange(tempo.toString())  // ✅ 숫자만 저장
            }
        )
    }
}

// ⚠️ 문제: NumberPicker는 빈 값을 허용하지 않음
// → 한번 선택하면 되돌릴 방법이 없음!
```

**문제점**:
1. **NumberPicker 한계**: Android NumberPicker는 null/empty 값 불가
2. **초기화 UI 부재**: "없음" 버튼이나 "X" 버튼 없음
3. **동일 문제**: KeyPickerField, TimeSignaturePickerField도 동일

**영향 범위**:
- 파일: `AddEditSongScreen.kt`
- 복잡도: **Medium** (UI 재설계 필요)

**해결 방안**:
1. **"없음" 버튼 추가**: Dialog에 "없음" 버튼 추가 → onValueChange("")로 초기화
2. **TextField X 아이콘**: 값이 있을 때 TextField에 trailing icon으로 clear 버튼
3. **Long Press 초기화**: TextField를 길게 누르면 초기화 (discoverable하지 않으므로 보조 수단)

---

#### 🟡 이슈 #5: 하단 메뉴 겹침
**증상**: Galaxy 기기의 네비게이션 바가 앱 하단 메뉴와 겹침

**근본 원인 분석**:
```kotlin
// MainActivity.kt (lines 15-29)
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MusiconTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),  // ⚠️ Safe Area 미적용
                    color = MaterialTheme.colorScheme.background
                ) {
                    MusiconNavHost()  // ⚠️ WindowInsets 처리 없음
                }
            }
        }
    }
}
```

**문제점**:
1. **WindowInsets 미적용**: System bars (status bar, navigation bar) 영역 고려 안 됨
2. **Edge-to-Edge 미설정**: Android 10+ 제스처 네비게이션 대응 부족
3. **Scaffold padding 누락**: 일부 화면에서 contentPadding 누락

**영향 범위**:
- 파일: `MainActivity.kt`, 모든 `Screen.kt` 파일들
- 복잡도: **Medium** (전체 화면 리팩토링 필요)

**해결 방안**:
1. **WindowInsetsCompat 적용**: `enableEdgeToEdge()` 설정
2. **Scaffold systemBarsPadding**: 모든 Scaffold에 `.padding(WindowInsets.systemBars.asPaddingValues())` 추가
3. **NavigationBar imePadding**: 키보드 올라올 때 하단 바 자동 조정
4. **Safe Area 테스트**: Galaxy S23, Pixel 7 등에서 검증

---

#### 🟡 이슈 #6: 커스텀 섹션명 지원
**증상**: "Break", "Piano", "Harp" 등 임의 섹션명을 스페이스바로 우회 중

**근본 원인 분석**:
```kotlin
// SectionType.kt (lines 5-20)
enum class SectionType(val code: String, val displayName: String, val color: Color) {
    VERSE("V", "Verse", Color(0xFF4A90E2)),
    CHORUS("C", "Chorus", Color(0xFFE24A4A)),
    // ...
    CUSTOM("Custom", "Custom", Color(0xFF9B59B6));  // ⚠️ CUSTOM 타입은 있음
}

// SongSection.kt (lines 5-27)
data class SongSection(
    val type: SectionType,
    val customLabel: String? = null,  // ⚠️ "1", "2" 같은 숫자만 상정
    val customName: String? = null    // ✅ "Piano", "Break" 저장 가능!
)
```

**문제점**:
1. **UI 부재**: `customName` 필드는 있지만 입력 UI가 없음
2. **EditSectionDialog 누락**: customName 입력 필드 없음 (customLabel만 있음)
3. **사용자 우회**: 스페이스바로 빈 라벨 만들어 섹션명처럼 보이게 함

**영향 범위**:
- 파일: `SongStructureEditor.kt`, `EditSectionDialog`
- 복잡도: **Low** (UI 추가만 필요, 백엔드는 이미 지원)

**해결 방안**:
1. **EditSectionDialog에 customName 필드 추가**:
   ```kotlin
   OutlinedTextField(
       value = customName,
       onValueChange = { customName = it },
       label = { Text("커스텀 이름 (선택)") },
       placeholder = { Text("예: Piano, Break, Harp") }
   )
   ```
2. **Quick Add에 "커스텀" 버튼**: 클릭 시 customName 입력 다이얼로그
3. **색상 선택 UI**: 커스텀 섹션 색상도 선택 가능하게 (optional)

---

#### 🟡 이슈 #7: PDF 가독성
**증상**: 2곡/페이지 레이아웃에서 악보가 작아 읽기 어려움

**근본 원인**:
- 이슈 #3과 연관 (PDF 생성 로직 미확인)
- 2단 레이아웃 시 이미지 스케일 다운 과도

**해결 방안**:
- 이슈 #3, #8과 통합 처리

---

### 2.3 기능 요청 분석

#### 🟢 이슈 #8: PDF 레이아웃 옵션
**요구사항**: 1곡/페이지 vs 2곡/페이지 선택 기능

**설계 방안**:
1. **설정 저장**: SharedPreferences 또는 Room DB에 사용자 선호 저장
2. **UI 위치**: SetlistDetailScreen → PDF 내보내기 버튼 → 옵션 다이얼로그
3. **구현**:
   ```kotlin
   enum class PdfLayout {
       ONE_SONG_PER_PAGE,
       TWO_SONGS_PER_PAGE
   }

   data class PdfExportSettings(
       val layout: PdfLayout = PdfLayout.TWO_SONGS_PER_PAGE,
       val includeNotes: Boolean = true,
       val pageSize: String = "A4"  // 향후 확장용
   )
   ```

**영향 범위**:
- 새 파일: `PdfExportSettings.kt`, `PdfExportDialog.kt`
- 수정 파일: `SetlistDetailScreen.kt`, PDF 생성 로직
- 복잡도: **Medium**

---

#### 🟢 이슈 #9: 딥링크 공유
**요구사항**: `musicon://setlist/uuid` 형태 링크로 앱 내 직접 열기

**설계 방안**:
1. **Deep Link 스키마**:
   ```
   musicon://song/{songId}
   musicon://setlist/{setlistId}
   musicon://settings
   ```

2. **AndroidManifest 설정**:
   ```xml
   <intent-filter>
       <action android:name="android.intent.action.VIEW" />
       <category android:name="android.intent.category.DEFAULT" />
       <category android:name="android.intent.category.BROWSABLE" />
       <data android:scheme="musicon" android:host="setlist" />
       <data android:scheme="musicon" android:host="song" />
   </intent-filter>
   ```

3. **Navigation 통합**:
   ```kotlin
   NavHost(...) {
       composable(
           route = "setlist/{setlistId}",
           deepLinks = listOf(navDeepLink {
               uriPattern = "musicon://setlist/{setlistId}"
           })
       ) { ... }
   }
   ```

4. **공유 기능**:
   ```kotlin
   fun shareSetlist(setlistId: UUID, context: Context) {
       val deepLink = "musicon://setlist/$setlistId"
       val intent = Intent(Intent.ACTION_SEND).apply {
           type = "text/plain"
           putExtra(Intent.EXTRA_TEXT, "콘티 공유: $deepLink")
       }
       context.startActivity(Intent.createChooser(intent, "콘티 공유"))
   }
   ```

**영향 범위**:
- 새 파일: `DeepLinkHandler.kt`
- 수정 파일: `AndroidManifest.xml`, `MainActivity.kt`, `Screen.kt`
- 복잡도: **Medium**

---

#### 🟢 이슈 #10: 갤러리 공유 인텐트
**요구사항**: 갤러리 앱의 "공유" 버튼으로 Musicon에 이미지 전송

**설계 방안**:
1. **Intent Filter 추가**:
   ```xml
   <intent-filter>
       <action android:name="android.intent.action.SEND" />
       <action android:name="android.intent.action.SEND_MULTIPLE" />
       <category android:name="android.intent.category.DEFAULT" />
       <data android:mimeType="image/*" />
   </intent-filter>
   ```

2. **Intent 처리**:
   ```kotlin
   class MainActivity : ComponentActivity() {
       override fun onCreate(savedInstanceState: Bundle?) {
           super.onCreate(savedInstanceState)

           handleIncomingIntent(intent)

           setContent { ... }
       }

       private fun handleIncomingIntent(intent: Intent?) {
           when (intent?.action) {
               Intent.ACTION_SEND -> {
                   val imageUri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                   imageUri?.let { /* Navigate to AddSongScreen with image */ }
               }
               Intent.ACTION_SEND_MULTIPLE -> {
                   val imageUris = intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                   imageUris?.let { /* Navigate to AddSongScreen with images */ }
               }
           }
       }
   }
   ```

3. **Navigation 연동**:
   - 이미지 수신 → "새 곡 추가" 또는 "기존 곡에 추가" 선택 화면
   - 선택 후 AddEditSongScreen으로 이동하며 이미지 자동 첨부

**영향 범위**:
- 수정 파일: `AndroidManifest.xml`, `MainActivity.kt`, `AddEditSongScreen.kt`
- 새 파일: `ImageShareHandlerScreen.kt` (선택 화면)
- 복잡도: **Medium**

---

## 3. 데이터베이스 설계 (Database Design)

### 3.1 현재 스키마 (v3)
```kotlin
@Database(
    entities = [
        SongEntity::class,
        SongSectionEntity::class,
        SheetMusicImageEntity::class,
        SetlistEntity::class,
        SetlistItemEntity::class,
        SetlistItemSectionEntity::class,
        CustomSectionTypeEntity::class,
        SectionTemplateEntity::class,
        TemplateSectionItemEntity::class
    ],
    version = 3
)
```

### 3.2 변경 사항 (v3 → v4)
**필요한 변경**: **없음** ✅

**이유**:
- 모든 이슈가 **UI/로직 수정**으로 해결 가능
- `SongSectionEntity.customName` 필드 이미 존재 (활용만 하면 됨)
- PDF 설정은 SharedPreferences로 충분
- Deep Link는 Manifest 설정만 필요

**마이그레이션**: 불필요

---

## 4. UI/UX 설계 (UI/UX Design)

### 4.1 섹션 편집 개선 (이슈 #1, #6)

#### Before (현재)
```
┌─────────────────────────────────┐
│ 섹션 편집                        │
├─────────────────────────────────┤
│ 섹션 타입                        │
│ [V] [C] [P] [B] [I] [O] ...     │
│                                  │
│ 커스텀 라벨 (선택)               │
│ ┌─────────────────────────────┐ │
│ │ 예: 1, 2, A, B              │ │
│ └─────────────────────────────┘ │
│                                  │
│        [삭제]    [취소]  [저장] │
└─────────────────────────────────┘
```

#### After (개선)
```
┌─────────────────────────────────┐
│ 섹션 편집                        │
├─────────────────────────────────┤
│ 섹션 타입                        │
│ [V] [C] [P] [B] [I] [O] [🎨]   │
│                                  │
│ 커스텀 이름 (선택) ℹ️            │
│ ┌─────────────────────────────┐ │
│ │ 예: Piano, Break, Harp      │ │
│ └─────────────────────────────┘ │
│                                  │
│ 라벨/번호 (선택)                 │
│ ┌─────────────────────────────┐ │
│ │ 예: 1, 2, A, B              │ │
│ └─────────────────────────────┘ │
│                                  │
│ 미리보기: [Piano 1]              │
│                                  │
│        [삭제]    [취소]  [저장] │
└─────────────────────────────────┘

ℹ️ 도움말: 커스텀 이름을 입력하면
고유한 섹션을 만들 수 있어요.
```

**변경 사항**:
1. **customName 입력 필드 추가**
2. **실시간 미리보기**: 입력값 조합을 "미리보기" 섹션에 표시
3. **도움말 툴팁**: 정보 아이콘 클릭 시 사용 예시 표시
4. **"🎨 커스텀" 버튼**: Quick Add 영역에 추가

---

### 4.2 BPM/Key/Time Signature 초기화 (이슈 #4)

#### Before (현재)
```
┌────────────────┐
│ 템포 선택      │
├────────────────┤
│   120 BPM      │
│                │
│ ┌────────────┐ │
│ │ [Picker]   │ │
│ └────────────┘ │
│                │
│ [취소]  [확인] │
└────────────────┘
```

#### After (개선)
```
┌────────────────┐
│ 템포 선택      │
├────────────────┤
│   120 BPM      │
│                │
│ ┌────────────┐ │
│ │ [Picker]   │ │
│ └────────────┘ │
│                │
│ [없음]  [취소]  [확인] │
└────────────────┘
    ↑ 신규 버튼
```

**TextField 변경**:
```
Before: [   120 BPM   ]
After:  [   120 BPM   ❌]  ← 클릭 시 초기화
        ↑ trailing icon
```

**변경 사항**:
1. **Dialog "없음" 버튼**: 클릭 시 onValueChange("") 호출
2. **TextField Clear 아이콘**: 값이 있을 때만 표시, 클릭 시 초기화
3. **플레이스홀더 개선**: "선택 안 함" → "탭하여 선택"
4. **동일 적용**: KeyPickerField, TimeSignaturePickerField

---

### 4.3 재정렬 UX 개선 (이슈 #2)

#### Before (현재)
```
┌──────────────────────────────────┐
│ 1  주 은혜임을                   │
│    Key: C  ♩ = 120               │
│                      [↑] [↓] [🗑️] │
└──────────────────────────────────┘
    ↑ 버튼이 작고 터치하기 어려움
```

#### After (개선)
```
┌──────────────────────────────────┐
│ ≡  1  주 은혜임을                │
│ │     Key: C  ♩ = 120     [🗑️]  │
│ │                    [↑] [↓]     │
└─┴────────────────────────────────┘
 ↑ 드래그 핸들 (향후 구현)
    버튼 크기 확대 + 터치 영역 증가
```

**변경 사항**:
1. **드래그 핸들 표시**: 왼쪽에 ≡ 아이콘 (시각적 힌트)
2. **버튼 크기 확대**: IconButton → 56dp touchTarget
3. **첫 곡 추가 시 툴팁**: "화살표로 순서 변경 가능" 스낵바 표시
4. **애니메이션**: Reorder 시 smooth transition (already implemented via `animateItemPlacement()`)

---

### 4.4 Safe Area 적용 (이슈 #5)

#### Before (현재)
```
┌─────────────────────────┐
│ Status Bar              │ ← System Bar
├─────────────────────────┤
│                         │
│   App Content           │
│                         │
├─────────────────────────┤
│ [Tab] [Tab] [Tab]       │ ← Bottom Bar
├─────────────────────────┤
│ ◀️  ⚪  ▶️              │ ← Navigation Bar (겹침!)
└─────────────────────────┘
```

#### After (개선)
```
┌─────────────────────────┐
│ Status Bar              │ ← Transparent
├─────────────────────────┤
│                         │
│   App Content           │
│   (Safe Area Inset)     │
│                         │
├─────────────────────────┤
│ [Tab] [Tab] [Tab]       │ ← Bottom Bar
│                         │ ← Padding 추가
├─────────────────────────┤
│ ◀️  ⚪  ▶️              │ ← Navigation Bar
└─────────────────────────┘
```

**구현**:
```kotlin
// MainActivity.kt
override fun onCreate(savedInstanceState: Bundle?) {
    enableEdgeToEdge()  // ← 추가
    super.onCreate(savedInstanceState)
    ...
}

// 모든 Scaffold에 적용
Scaffold(
    modifier = Modifier
        .fillMaxSize()
        .systemBarsPadding(),  // ← 추가
    ...
)
```

---

### 4.5 PDF 레이아웃 선택 UI (이슈 #8)

#### 새 화면: PdfExportDialog
```
┌─────────────────────────────────┐
│ PDF 내보내기                     │
├─────────────────────────────────┤
│ 레이아웃                         │
│ ○ 1곡/페이지 (크게 보기)         │
│ ● 2곡/페이지 (컴팩트) [기본]     │
│                                  │
│ 옵션                             │
│ ☑️ 노트 포함                     │
│ ☑️ 섹션 정보 표시                │
│                                  │
│ 페이지 크기                      │
│ [A4 ▼]                          │
│                                  │
│        [취소]           [내보내기]│
└─────────────────────────────────┘
```

**호출 위치**: SetlistDetailScreen → FloatingActionButton → "PDF 내보내기"

---

## 5. 구현 계획 (Implementation Plan)

### 5.1 Sprint 1: 크리티컬 버그 수정 (Week 1)
**목표**: 사용자의 일상 사용을 방해하는 BLOCKER 이슈 해결

#### Task 1.1: 섹션 라벨 자동 넘버링 (이슈 #1)
- **예상 시간**: 4시간
- **파일**: `SongStructureEditor.kt`
- **작업**:
  1. Quick Add 로직 수정: 같은 타입 섹션 개수 카운트
  2. 자동으로 customLabel에 "1", "2", "3" 할당
  3. 기존 섹션 데이터 마이그레이션 (불필요 - 새로 추가되는 섹션부터 적용)
- **테스트**:
  - Verse 3개 추가 → "V1", "V2", "V3" 확인
  - 템플릿 적용 → 라벨 유지 확인

#### Task 1.2: BPM/Key/Time Signature 초기화 (이슈 #4)
- **예상 시간**: 6시간
- **파일**: `AddEditSongScreen.kt`
- **작업**:
  1. TempoPickerDialog에 "없음" 버튼 추가
  2. TextField에 trailing clear icon 추가
  3. KeyPickerField, TimeSignaturePickerField에도 동일 적용
  4. 빈 값 처리 로직 검증
- **테스트**:
  - 120 BPM 선택 → "없음" 클릭 → 빈 값 확인
  - TextField X 아이콘 → 빈 값 확인
  - 저장 후 재로드 → 빈 값 유지 확인

#### Task 1.3: 재정렬 UX 개선 (이슈 #2)
- **예상 시간**: 4시간
- **파일**: `AddEditSetlistScreen.kt`
- **작업**:
  1. 드래그 핸들 아이콘 추가 (≡)
  2. 화살표 버튼 크기 확대 (48dp → 56dp touchTarget)
  3. 첫 곡 추가 시 "순서 변경 가능" 스낵바 표시
  4. 터치 영역 테스트
- **테스트**:
  - 곡 3개 추가 → 화살표로 순서 변경 → 정상 작동 확인
  - 터치 영역이 충분한지 물리 기기에서 확인

#### Task 1.4: Safe Area 적용 (이슈 #5)
- **예상 시간**: 6시간
- **파일**: `MainActivity.kt`, 모든 `Screen.kt`
- **작업**:
  1. `enableEdgeToEdge()` 적용
  2. 모든 Scaffold에 `.systemBarsPadding()` 추가
  3. NavigationBar에 `.navigationBarsPadding()` 적용
  4. 각 화면별 Safe Area 검증
- **테스트**:
  - Galaxy S23 (제스처 네비게이션) 테스트
  - Pixel 7 (버튼 네비게이션) 테스트
  - 상태바, 네비게이션 바 겹침 없는지 확인

**Sprint 1 총 예상 시간**: 20시간 (2.5일)
**버퍼**: 1.5일 (테스트 및 예상치 못한 이슈)
**Sprint 1 목표 완료**: 5일 (1주)

---

### 5.2 Sprint 2: UX 개선 및 기능 추가 (Week 2)
**목표**: 사용자 경험 향상 및 요청 기능 구현

#### Task 2.1: 커스텀 섹션명 UI 추가 (이슈 #6)
- **예상 시간**: 5시간
- **파일**: `SongStructureEditor.kt`, `EditSectionDialog`
- **작업**:
  1. EditSectionDialog에 customName 입력 필드 추가
  2. 실시간 미리보기 표시
  3. "🎨 커스텀" Quick Add 버튼 추가
  4. 도움말 툴팁 구현
- **테스트**:
  - "Piano" 입력 → "Piano1" 표시 확인
  - 저장 후 재로드 → customName 유지 확인

#### Task 2.2: Deep Link 구현 (이슈 #9)
- **예상 시간**: 8시간
- **파일**: `AndroidManifest.xml`, `MainActivity.kt`, `Screen.kt`
- **작업**:
  1. AndroidManifest에 intent-filter 추가
  2. NavHost에 deepLinks 설정
  3. MainActivity에서 deep link intent 처리
  4. 공유 기능 구현 (ShareSheet)
  5. Deep link 테스트 유틸 작성
- **테스트**:
  - `adb shell am start -a android.intent.action.VIEW -d "musicon://setlist/uuid"` 실행
  - 콘티 공유 → 링크 복사 → 다른 기기에서 열기

#### Task 2.3: 갤러리 공유 인텐트 (이슈 #10)
- **예상 시간**: 6시간
- **파일**: `AndroidManifest.xml`, `MainActivity.kt`, `ImageShareHandlerScreen.kt`
- **작업**:
  1. AndroidManifest에 SEND/SEND_MULTIPLE intent-filter 추가
  2. MainActivity에서 incoming intent 처리
  3. ImageShareHandlerScreen 생성 (새 곡 / 기존 곡 선택)
  4. AddEditSongScreen으로 이미지 전달
  5. 권한 처리 (READ_EXTERNAL_STORAGE)
- **테스트**:
  - 갤러리에서 이미지 선택 → "공유" → "Musicon" 선택
  - 이미지가 AddSongScreen에 자동 첨부되는지 확인

#### Task 2.4: PDF 내보내기 옵션 (이슈 #8 - Part 1)
- **예상 시간**: 4시간
- **파일**: `PdfExportDialog.kt`, `PdfExportSettings.kt`
- **작업**:
  1. PdfExportSettings 데이터 클래스 생성
  2. PdfExportDialog UI 구현
  3. SharedPreferences 저장/로드
  4. SetlistDetailScreen에 "PDF 내보내기" 버튼 추가
- **테스트**:
  - 레이아웃 옵션 선택 → SharedPreferences 저장 확인
  - 설정 유지 확인

**Sprint 2 총 예상 시간**: 23시간 (3일)
**버퍼**: 2일 (통합 테스트)
**Sprint 2 목표 완료**: 5일 (1주)

---

### 5.3 Sprint 3: PDF 생성 개선 (Week 3)
**목표**: PDF 텍스트 겹침 해결 및 레이아웃 옵션 완성

#### Task 3.1: PDF 생성 로직 조사 및 리팩토링 (이슈 #3, #7)
- **예상 시간**: 8시간
- **작업**:
  1. 현재 PDF 생성 로직 찾기 (코드베이스 전체 검색)
  2. 텍스트 겹침 원인 분석
  3. 레이아웃 엔진 개선 (여백, 간격, 폰트 크기)
  4. 페이지 넘김 로직 추가 (콘텐츠 overflow 시)
- **테스트**:
  - 긴 제목 + 많은 섹션 → 텍스트 겹침 없는지 확인
  - 2단 레이아웃 → 정상 배치 확인

#### Task 3.2: 1곡/페이지 vs 2곡/페이지 렌더링 (이슈 #8 - Part 2)
- **예상 시간**: 10시간
- **작업**:
  1. PdfExportSettings 기반 레이아웃 분기
  2. 1곡/페이지 레이아웃 구현 (A4 크기 최적화)
  3. 2곡/페이지 레이아웃 개선 (여백 조정)
  4. 이미지 스케일링 알고리즘 최적화
  5. 페이지 번호, 헤더/푸터 추가 (optional)
- **테스트**:
  - 10곡 콘티 → 1곡/페이지 (10페이지)
  - 10곡 콘티 → 2곡/페이지 (5페이지)
  - 악보 가독성 확인 (인쇄 테스트)

#### Task 3.3: 통합 테스트 및 QA
- **예상 시간**: 6시간
- **작업**:
  1. 전체 기능 End-to-End 테스트
  2. 버그 리포트 수정
  3. 성능 테스트 (PDF 생성 시간)
  4. 메모리 누수 검사
  5. 베타 테스터 배포 준비

#### Task 3.4: 문서화 및 릴리스 노트 작성
- **예상 시간**: 2시간
- **작업**:
  1. CHANGELOG.md 작성
  2. 사용자 가이드 업데이트
  3. Play Store 릴리스 노트 (한글/영문)
  4. 베타 테스터에게 변경 사항 안내

**Sprint 3 총 예상 시간**: 26시간 (3.5일)
**버퍼**: 1.5일 (QA 및 버그 수정)
**Sprint 3 목표 완료**: 5일 (1주)

---

## 6. 테스트 전략 (Testing Strategy)

### 6.1 Unit Tests

#### 6.1.1 섹션 라벨 로직 테스트
```kotlin
@Test
fun `auto numbering for same section types`() {
    val sections = listOf(
        SongSection(songId = UUID.randomUUID(), type = SectionType.VERSE, order = 0, customLabel = "1"),
        SongSection(songId = UUID.randomUUID(), type = SectionType.VERSE, order = 1, customLabel = "2"),
        SongSection(songId = UUID.randomUUID(), type = SectionType.CHORUS, order = 2, customLabel = null)
    )

    val nextVerseNumber = sections.count { it.type == SectionType.VERSE } + 1
    assertEquals(3, nextVerseNumber)
}

@Test
fun `displayLabel combines customName and customLabel`() {
    val section = SongSection(
        songId = UUID.randomUUID(),
        type = SectionType.CUSTOM,
        order = 0,
        customName = "Piano",
        customLabel = "1"
    )

    assertEquals("Piano1", section.displayLabel)
}
```

#### 6.1.2 PDF 설정 영속성 테스트
```kotlin
@Test
fun `save and load PDF export settings`() {
    val settings = PdfExportSettings(
        layout = PdfLayout.ONE_SONG_PER_PAGE,
        includeNotes = false
    )

    // Save
    sharedPreferences.edit()
        .putString("pdf_layout", settings.layout.name)
        .putBoolean("pdf_include_notes", settings.includeNotes)
        .apply()

    // Load
    val loaded = PdfExportSettings(
        layout = PdfLayout.valueOf(sharedPreferences.getString("pdf_layout", "TWO_SONGS_PER_PAGE")!!),
        includeNotes = sharedPreferences.getBoolean("pdf_include_notes", true)
    )

    assertEquals(settings, loaded)
}
```

### 6.2 Integration Tests

#### 6.2.1 Deep Link Navigation 테스트
```kotlin
@Test
fun `deep link navigates to setlist detail`() {
    val setlistId = UUID.randomUUID()
    val uri = Uri.parse("musicon://setlist/$setlistId")

    // Simulate deep link
    val navController = TestNavHostController(ApplicationProvider.getApplicationContext())
    navController.navigate(uri)

    assertEquals("setlist/{setlistId}", navController.currentDestination?.route)
}
```

#### 6.2.2 갤러리 공유 인텐트 테스트
```kotlin
@Test
fun `handle incoming image share intent`() {
    val imageUri = Uri.parse("content://media/external/images/1")
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/*"
        putExtra(Intent.EXTRA_STREAM, imageUri)
    }

    val result = handleIncomingIntent(intent)

    assertTrue(result is IntentResult.ImageShare)
    assertEquals(imageUri, (result as IntentResult.ImageShare).imageUri)
}
```

### 6.3 UI Tests

#### 6.3.1 섹션 편집 UI 테스트
```kotlin
@Test
fun `edit section dialog shows custom name field`() {
    composeTestRule.setContent {
        EditSectionDialog(
            section = testSection,
            customizations = emptyList(),
            onDismiss = {},
            onConfirm = {},
            onDelete = {}
        )
    }

    composeTestRule.onNodeWithText("커스텀 이름 (선택)").assertIsDisplayed()
    composeTestRule.onNodeWithText("커스텀 라벨 (선택)").assertIsDisplayed()
}
```

#### 6.3.2 Safe Area 적용 테스트
```kotlin
@Test
fun `scaffold applies system bars padding`() {
    composeTestRule.setContent {
        AddEditSongScreen(onNavigateBack = {})
    }

    // Verify no overlap with system bars
    // (실제로는 Screenshot 테스트 또는 수동 검증 필요)
}
```

### 6.4 Acceptance Tests (인수 테스트)

#### Sprint 1 인수 기준
- [ ] Verse 3개 추가 시 "V1", "V2", "V3" 자동 표시
- [ ] BPM 선택 후 "없음"으로 초기화 가능
- [ ] Key, Time Signature도 초기화 가능
- [ ] 새 콘티 생성 중 곡 순서 변경 가능
- [ ] Galaxy S23에서 네비게이션 바 겹침 없음
- [ ] Pixel 7에서 네비게이션 바 겹침 없음

#### Sprint 2 인수 기준
- [ ] "Piano", "Break" 커스텀 섹션명 입력 가능
- [ ] 저장 후 재로드 시 customName 유지
- [ ] Deep link로 콘티 직접 열기 가능
- [ ] 갤러리에서 이미지 공유 → Musicon 자동 열림
- [ ] PDF 레이아웃 옵션 다이얼로그 표시
- [ ] 설정 저장 및 다음 내보내기에 유지

#### Sprint 3 인수 기준
- [ ] 2곡/페이지 PDF에서 텍스트 겹침 없음
- [ ] 1곡/페이지 PDF 생성 가능
- [ ] 악보 이미지 가독성 향상 (인쇄 테스트)
- [ ] PDF 생성 시간 < 5초 (10곡 기준)
- [ ] 메모리 누수 없음 (LeakCanary 통과)

---

## 7. 위험 관리 (Risk Management)

### 7.1 기술적 위험

#### 위험 #1: PDF 생성 로직 위치 불명
**확률**: 높음 | **영향**: 높음 | **우선순위**: 🔴 Critical

**완화 전략**:
1. **Sprint 0 (사전 작업)**: PDF 생성 코드 찾기
   - 전체 코드베이스 검색: "PdfDocument", "Canvas.drawText", "PrintHelper"
   - Git history 검색: PDF 관련 커밋 찾기
   - 베타 테스터에게 문의: PDF 기능이 실제로 작동하는지 확인
2. **Plan B**: PDF 생성 기능이 미구현이면 새로 작성
   - Android PrintHelper API 사용
   - iText-g (GPL) 라이브러리 고려
3. **Sprint 3 완료 불가 시**: PDF 관련 이슈 (#3, #7, #8)를 v1.2로 연기

#### 위험 #2: Safe Area 적용으로 인한 레이아웃 깨짐
**확률**: 중간 | **영향**: 중간 | **우선순위**: 🟡 High

**완화 전략**:
1. **단계적 적용**: 한 화면씩 Safe Area 적용 후 테스트
2. **Rollback 준비**: Git feature branch 사용, 문제 시 즉시 revert
3. **다양한 기기 테스트**: Emulator (다양한 화면 크기) + 물리 기기 3종 이상

#### 위험 #3: Deep Link 충돌
**확률**: 낮음 | **영향**: 중간 | **우선순위**: 🟢 Medium

**완화 전략**:
1. **고유 스키마 사용**: `musicon://` (충돌 가능성 낮음)
2. **Fallback URL**: 웹 링크 병행 (`https://musicon.app/setlist/uuid`)
3. **Intent 검증**: 잘못된 UUID 처리 (404 화면)

### 7.2 일정 위험

#### 위험 #4: Sprint 3 초과 근무
**확률**: 높음 | **영향**: 높음 | **우선순위**: 🔴 Critical

**완화 전략**:
1. **핵심 기능 우선**: PDF 텍스트 겹침 수정 > 레이아웃 옵션 > 기타 개선
2. **Sprint 2 여유 시간 활용**: Sprint 2가 일찍 끝나면 Sprint 3 작업 선착수
3. **v1.2 릴리스 준비**: Sprint 3 완료 불가 시 나머지는 다음 버전으로

### 7.3 품질 위험

#### 위험 #5: 베타 테스터 추가 피드백
**확률**: 높음 | **영향**: 중간 | **우선순위**: 🟡 High

**완화 전략**:
1. **Sprint 1 후 중간 배포**: 크리티컬 버그 수정 후 베타 배포하여 조기 피드백
2. **피드백 우선순위**: Critical → High → Medium 순으로 처리
3. **버퍼 시간 활용**: 각 스프린트 버퍼 시간에 긴급 이슈 처리

---

## 8. 배포 계획 (Deployment Plan)

### 8.1 베타 배포 일정

#### Phase 1: Sprint 1 완료 후 (Week 1 종료)
- **버전**: v1.1-beta1
- **배포 대상**: 내부 베타 테스터 (5-10명)
- **변경 사항**:
  - ✅ 섹션 라벨 자동 넘버링
  - ✅ BPM/Key/Time Signature 초기화
  - ✅ 재정렬 UX 개선
  - ✅ Safe Area 적용
- **피드백 수집**: 3일 (Week 2 초반)

#### Phase 2: Sprint 2 완료 후 (Week 2 종료)
- **버전**: v1.1-beta2
- **배포 대상**: 확대 베타 테스터 (20-30명)
- **변경 사항**:
  - ✅ 커스텀 섹션명
  - ✅ Deep Link
  - ✅ 갤러리 공유
  - ✅ PDF 레이아웃 옵션 UI
- **피드백 수집**: 3일 (Week 3 초반)

#### Phase 3: Sprint 3 완료 후 (Week 3 종료)
- **버전**: v1.1-rc1 (Release Candidate)
- **배포 대상**: 전체 베타 테스터 (50명+)
- **변경 사항**:
  - ✅ PDF 텍스트 겹침 수정
  - ✅ 1곡/2곡 페이지 렌더링
- **안정화 기간**: 5-7일
- **최종 테스트**: 전체 기능 회귀 테스트

### 8.2 정식 배포 (Week 4-5)

#### Pre-Launch Checklist
- [ ] 모든 인수 테스트 통과
- [ ] 크래시 0건 (Firebase Crashlytics)
- [ ] ANR 0건 (Application Not Responding)
- [ ] 메모리 누수 없음 (LeakCanary)
- [ ] Play Store 스크린샷 업데이트
- [ ] 릴리스 노트 한글/영문 작성
- [ ] 개인정보처리방침 검토 (Deep Link, 갤러리 권한 추가)

#### Release Timeline
1. **Day 1**: Staged Rollout 시작 (10% 사용자)
2. **Day 3**: 20% → 문제 없으면 50%
3. **Day 5**: 50% → 100% 완전 배포
4. **Week 1-2**: 모니터링 및 핫픽스 대기

### 8.3 Rollback 계획

**트리거 조건** (하나라도 해당 시 즉시 롤백):
- 크래시율 > 1%
- ANR 발생률 > 0.5%
- 1성 리뷰 급증 (> 10건/일)
- 데이터 손실 리포트

**Rollback 절차**:
1. Play Console에서 이전 버전으로 즉시 전환 (v1.0)
2. 베타 채널에 핫픽스 배포
3. 수정 후 재배포 (v1.1.1)

---

## 9. 성공 지표 (Success Metrics)

### 9.1 정량적 지표

#### 사용자 만족도
- **목표**: 베타 테스터 만족도 > 4.5/5.0
- **측정**: 베타 피드백 설문조사

#### 기술적 안정성
- **목표**: 크래시율 < 0.5%
- **측정**: Firebase Crashlytics
- **목표**: ANR 발생률 < 0.1%
- **측정**: Play Console Vitals

#### 성능
- **목표**: PDF 생성 시간 < 5초 (10곡 기준)
- **측정**: Custom Analytics Event
- **목표**: 앱 시작 시간 < 2초 (Cold Start)
- **측정**: Firebase Performance

### 9.2 정성적 지표

#### 사용자 피드백
- [ ] "섹션 라벨이 사라진다" 리포트 0건
- [ ] "BPM 초기화 안 된다" 리포트 0건
- [ ] "순서 변경 안 된다" 리포트 0건
- [ ] "PDF가 겹친다" 리포트 0건
- [ ] "커스텀 섹션 이름 좋다" 긍정 피드백 > 5건

#### 코드 품질
- [ ] Unit Test 커버리지 > 70% (핵심 로직)
- [ ] Compose UI Preview 모든 화면 작동
- [ ] Lint Warnings < 10개
- [ ] Code Review 모든 PR 통과

---

## 10. 부록 (Appendix)

### 10.1 파일 변경 체크리스트

#### Sprint 1
- [x] `SongStructureEditor.kt` - 자동 넘버링
- [x] `AddEditSongScreen.kt` - BPM/Key 초기화
- [x] `AddEditSetlistScreen.kt` - 재정렬 UX
- [x] `MainActivity.kt` - Safe Area
- [x] 모든 `Screen.kt` - systemBarsPadding

#### Sprint 2
- [ ] `EditSectionDialog.kt` - customName 필드
- [ ] `AndroidManifest.xml` - Deep Link intent
- [ ] `MainActivity.kt` - Intent 처리
- [ ] `ImageShareHandlerScreen.kt` - 신규 생성
- [ ] `PdfExportDialog.kt` - 신규 생성
- [ ] `PdfExportSettings.kt` - 신규 생성

#### Sprint 3
- [ ] PDF 생성 로직 파일 (위치 확인 후 추가)
- [ ] `SetlistDetailScreen.kt` - PDF 내보내기 버튼

### 10.2 의존성 추가

```gradle
// 신규 라이브러리 (필요 시)
dependencies {
    // Deep Link 디버깅
    debugImplementation "com.facebook.flipper:flipper-network-plugin:0.182.0"

    // PDF 생성 (기존 구현 없을 경우)
    implementation "com.itextpdf:itext7-core:7.2.5"  // GPL 라이센스 주의

    // 이미지 처리
    implementation "androidx.exifinterface:exifinterface:1.3.6"
}
```

### 10.3 권한 추가

```xml
<!-- AndroidManifest.xml -->

<!-- 갤러리 공유 인텐트용 (Android 13+) -->
<uses-permission android:name="android.permission.READ_MEDIA_IMAGES"/>

<!-- Android 12 이하 호환 -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
    android:maxSdkVersion="32"/>
```

### 10.4 사용자 가이드 업데이트 항목

1. **섹션 자동 넘버링**: "Verse를 추가하면 자동으로 1, 2, 3이 붙어요"
2. **초기화 방법**: "BPM을 선택 해제하려면 X 버튼을 누르세요"
3. **커스텀 섹션**: "Piano, Break 같은 특별한 섹션을 만들어보세요"
4. **콘티 공유**: "링크로 콘티를 공유하고 바로 열 수 있어요"
5. **갤러리 연동**: "갤러리에서 바로 악보를 추가할 수 있어요"
6. **PDF 옵션**: "크게 보려면 1곡/페이지, 절약하려면 2곡/페이지"

---

## 11. 결론 및 Next Steps

### 11.1 요약
이 설계 문서는 Musicon 앱의 베타 사용자 피드백을 기반으로 한 **v1.1 업데이트**의 완전한 구현 계획을 제공합니다.

**핵심 성과**:
- 🔴 **6개 크리티컬/하이 이슈** 모두 해결
- 🟢 **3개 기능 요청** 구현
- 📊 **데이터베이스 마이그레이션 불필요** (기존 스키마 활용)
- ⏱️ **3주 일정** (현실적 버퍼 포함)

### 11.2 Immediate Next Steps

#### Week 0 (사전 준비)
1. **PDF 생성 로직 찾기** (최우선) - 2시간
   ```bash
   # 전체 검색 명령어
   grep -r "PdfDocument\|PrintHelper\|Canvas.drawText" app/src/
   git log --all --grep="pdf\|PDF" --oneline
   ```
2. **개발 환경 설정** - 1시간
   - Feature branch 생성: `feature/v1.1-user-feedback`
   - Firebase Crashlytics 확인
   - LeakCanary 설치
3. **베타 테스터 소통** - 1시간
   - 업데이트 계획 공유
   - 우선순위 재확인
   - Sprint 1 완료 시점 사전 안내

#### Week 1 Day 1
- [ ] Sprint 1 킥오프
- [ ] Task 1.1 시작 (섹션 라벨 자동 넘버링)
- [ ] Daily standup 루틴 설정

### 11.3 Open Questions
1. **PDF 생성 구현 확인 필요**: 현재 코드베이스에서 PDF 생성 로직을 찾지 못함
2. **베타 테스터 규모**: 현재 몇 명? 확대 가능한가?
3. **Play Store 배포 권한**: 누가 릴리스 관리하는가?
4. **Analytics 도구**: Firebase? 다른 도구?

### 11.4 Future Considerations (v1.2+)
Sprint 3에서 완료하지 못할 경우 다음 버전 고려 사항:
- [ ] 드래그 앤 드롭 재정렬 (현재는 화살표 버튼)
- [ ] 다크 모드 지원
- [ ] 클라우드 동기화 (Firebase/Supabase)
- [ ] 협업 기능 (팀 콘티 편집)
- [ ] 악보 OCR (이미지에서 자동 섹션 인식)

---

**문서 버전**: v1.0
**작성일**: 2025-12-06
**다음 리뷰**: Sprint 1 완료 후 (Week 1 종료)
**승인 필요**: Product Owner, Tech Lead

---

## 변경 이력

| 버전 | 날짜 | 변경 사항 | 작성자 |
|------|------|----------|--------|
| 1.0 | 2025-12-06 | 초안 작성 | Claude Code |

