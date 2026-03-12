# Musicon Android 개발 로드맵

**작성일**: 2026-01-28
**iOS 버전 기준**: v1.9.0
**Android 현재 버전**: Database v3

---

## 현재 상태 분석

### 이미 구현된 기능 ✅

| 기능 | iOS | Android | 비고 |
|------|-----|---------|------|
| 곡 CRUD | ✅ | ✅ | 완료 |
| 콘티 CRUD | ✅ | ✅ | 완료 |
| 섹션 관리 | ✅ | ✅ | 완료 |
| 섹션 템플릿 | ✅ | ✅ | 완료 |
| 커스텀 섹션 타입 | ✅ | ✅ | 완료 |
| 악보 이미지 관리 | ✅ | ✅ | 완료 |
| PDF 내보내기 | ✅ | ✅ | 기본 기능만 |
| 검색 | ✅ | ✅ | 완료 |

### 구현 필요 기능 ❌

| 기능 | iOS | Android | 우선순위 |
|------|-----|---------|----------|
| 유튜브 링크 | ✅ | ❌ | 🔴 높음 |
| 태그 시스템 | ✅ | ❌ | 🔴 높음 |
| 폴더 시스템 | ✅ | ❌ | 🔴 높음 |
| 즐겨찾기 | ✅ | ❌ | 🟡 중간 |
| 정렬 기능 | ✅ | ❌ | 🟡 중간 |
| 통계 대시보드 | ✅ | ❌ | 🟢 낮음 |
| 콘티 복제 | ✅ | ❌ | 🟢 낮음 |
| PDF 레이아웃 선택 | ✅ | ❌ | 🟢 낮음 |
| CloudKit 공유 | ✅ | N/A | ⚫ 제외 |

---

## 공유 기능 분석

### iOS 방식 (CloudKit)
- CloudKit Public Database에 JSON 저장
- URL 링크 생성 (`musicon://share/...`)
- 링크 클릭으로 자동 가져오기

### Android 대안 옵션

| 방식 | 백엔드 필요 | 난이도 | 사용자 경험 |
|------|------------|--------|------------|
| Firebase Firestore | ✅ (무료 티어) | 중간 | 좋음 |
| 자체 서버 | ✅ | 높음 | 좋음 |
| 파일 Export/Import | ❌ | 낮음 | 보통 |
| QR 코드 | ❌ | 중간 | 제한적 |

### 결론
**백엔드 없이 iOS와 동일한 URL 기반 공유는 불가능합니다.**

대안으로 **파일 Export/Import** 방식을 Phase 5에서 선택적으로 구현할 수 있습니다:
- JSON + 이미지를 ZIP으로 묶어 내보내기
- 카카오톡, 이메일 등으로 파일 공유
- 앱에서 ZIP 파일 열어서 가져오기

---

## 개발 로드맵

### Phase 1: 유튜브 링크 필드 추가
**예상 작업량**: 작음

#### 1.1 Domain Model 수정
```kotlin
// 파일: domain/model/Song.kt
data class Song(
    // ... 기존 필드
    val youtubeLink: String? = null,  // 추가
)

// 파일: domain/model/SetlistItem.kt
data class SetlistItem(
    // ... 기존 필드
    val youtubeLink: String? = null,  // 추가
)
```

#### 1.2 Entity 수정
```kotlin
// 파일: data/local/entity/SongEntity.kt
@Entity(tableName = "songs")
data class SongEntity(
    // ... 기존 필드
    val youtubeLink: String?,  // 추가
)

// 파일: data/local/entity/SetlistItemEntity.kt
// 동일하게 추가
```

#### 1.3 Room Migration 추가
```kotlin
// 파일: data/local/Migrations.kt
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("ALTER TABLE songs ADD COLUMN youtubeLink TEXT")
        database.execSQL("ALTER TABLE setlist_items ADD COLUMN youtubeLink TEXT")
    }
}
```

#### 1.4 UI 수정
- `AddEditSongScreen.kt`: 유튜브 링크 입력 필드 추가
- `SongDetailScreen.kt`: 유튜브 링크 표시 및 열기 버튼
- `EditSetlistItemScreen.kt`: 유튜브 링크 입력 필드 추가

---

### Phase 2: 조직 기능 (태그, 폴더, 즐겨찾기)

#### 2.1 태그 시스템

##### 2.1.1 Domain Model
```kotlin
// 파일: domain/model/Tag.kt (새 파일)
data class Tag(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val colorHex: String = "#D9A521",
    val createdAt: Date = Date()
)
```

##### 2.1.2 Entity 및 관계
```kotlin
// 파일: data/local/entity/TagEntity.kt (새 파일)
@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String,
    val createdAt: Long
)

// 파일: data/local/entity/SongTagCrossRef.kt (새 파일)
@Entity(
    tableName = "song_tag_cross_ref",
    primaryKeys = ["songId", "tagId"],
    foreignKeys = [
        ForeignKey(entity = SongEntity::class, ...),
        ForeignKey(entity = TagEntity::class, ...)
    ]
)
data class SongTagCrossRef(
    val songId: String,
    val tagId: String
)

// SetlistTagCrossRef도 동일하게
```

##### 2.1.3 DAO
```kotlin
// 파일: data/local/dao/TagDao.kt (새 파일)
@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name")
    fun getAllTags(): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: TagEntity)

    @Delete
    suspend fun deleteTag(tag: TagEntity)

    @Query("SELECT * FROM song_tag_cross_ref WHERE songId = :songId")
    fun getTagsForSong(songId: String): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTagToSong(crossRef: SongTagCrossRef)

    @Delete
    suspend fun removeTagFromSong(crossRef: SongTagCrossRef)
}
```

##### 2.1.4 Repository
```kotlin
// 파일: data/repository/TagRepository.kt (새 파일)
class TagRepository @Inject constructor(
    private val tagDao: TagDao
) {
    fun getAllTags(): Flow<List<Tag>>
    suspend fun saveTag(tag: Tag)
    suspend fun deleteTag(tag: Tag)
    suspend fun addTagToSong(songId: UUID, tagId: UUID)
    suspend fun removeTagFromSong(songId: UUID, tagId: UUID)
    fun getTagsForSong(songId: UUID): Flow<List<Tag>>
}
```

##### 2.1.5 UI Components
```kotlin
// 파일: ui/components/TagChip.kt (새 파일)
@Composable
fun TagChip(
    tag: Tag,
    onRemove: (() -> Unit)? = null
)

// 파일: ui/components/TagSelectionSheet.kt (새 파일)
@Composable
fun TagSelectionSheet(
    selectedTags: List<Tag>,
    availableTags: List<Tag>,
    onTagToggle: (Tag) -> Unit,
    onCreateTag: (String, String) -> Unit,
    onDismiss: () -> Unit
)

// 파일: ui/components/TagFilterView.kt (새 파일)
@Composable
fun TagFilterView(
    tags: List<Tag>,
    selectedTags: List<Tag>,
    filterMode: FilterMode, // AND/OR
    onTagToggle: (Tag) -> Unit,
    onFilterModeChange: (FilterMode) -> Unit
)
```

##### 2.1.6 Screens
```kotlin
// 파일: ui/screens/settings/TagManagementScreen.kt (새 파일)
@Composable
fun TagManagementScreen(
    onNavigateBack: () -> Unit,
    viewModel: TagManagementViewModel = hiltViewModel()
)
```

#### 2.2 폴더 시스템

##### 2.2.1 Domain Model
```kotlin
// 파일: domain/model/Folder.kt (새 파일)
data class Folder(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val iconName: String = "folder",
    val colorHex: String = "#D9A521",
    val parentId: UUID? = null,  // 2단계 계층 지원
    val sortOrder: Int = 0,
    val createdAt: Date = Date()
)
```

##### 2.2.2 Entity
```kotlin
// 파일: data/local/entity/FolderEntity.kt (새 파일)
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val iconName: String,
    val colorHex: String,
    val parentId: String?,
    val sortOrder: Int,
    val createdAt: Long
)
```

##### 2.2.3 Song/Setlist에 folderId 추가
```kotlin
// SongEntity, SetlistEntity에 추가
val folderId: String? = null
```

##### 2.2.4 DAO, Repository, UI
- TagDao와 유사한 패턴으로 구현

#### 2.3 즐겨찾기

##### 2.3.1 필드 추가
```kotlin
// SongEntity, SetlistEntity에 추가
val isFavorite: Boolean = false
```

##### 2.3.2 Migration
```kotlin
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Tags 테이블
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS tags (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                colorHex TEXT NOT NULL,
                createdAt INTEGER NOT NULL
            )
        """)

        // Song-Tag 관계
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS song_tag_cross_ref (
                songId TEXT NOT NULL,
                tagId TEXT NOT NULL,
                PRIMARY KEY(songId, tagId)
            )
        """)

        // Folders 테이블
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS folders (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                iconName TEXT NOT NULL,
                colorHex TEXT NOT NULL,
                parentId TEXT,
                sortOrder INTEGER NOT NULL,
                createdAt INTEGER NOT NULL
            )
        """)

        // Songs에 folderId, isFavorite 추가
        database.execSQL("ALTER TABLE songs ADD COLUMN folderId TEXT")
        database.execSQL("ALTER TABLE songs ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")

        // Setlists에도 동일
        database.execSQL("ALTER TABLE setlists ADD COLUMN folderId TEXT")
        database.execSQL("ALTER TABLE setlists ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
    }
}
```

##### 2.3.3 스와이프 동작
```kotlin
// SongListScreen, SetlistListScreen에 SwipeToDismiss 추가
SwipeToDismissBox(
    state = dismissState,
    backgroundContent = {
        // 즐겨찾기 아이콘 표시
    }
)
```

---

### Phase 3: 정렬 및 필터링

#### 3.1 정렬 옵션 Enum
```kotlin
// 파일: domain/model/SortOption.kt (새 파일)
enum class SongSortOption {
    NEWEST,      // 최신순
    OLDEST,      // 오래된순
    TITLE_ASC,   // 제목 오름차순
    TITLE_DESC,  // 제목 내림차순
    TEMPO_ASC,   // 템포 오름차순
    TEMPO_DESC   // 템포 내림차순
}

enum class SetlistSortOption {
    NEWEST,
    OLDEST,
    TITLE_ASC,
    TITLE_DESC,
    PERFORMANCE_DATE
}
```

#### 3.2 ViewModel 수정
```kotlin
// SongViewModel에 추가
private val _sortOption = MutableStateFlow(SongSortOption.NEWEST)
private val _filterState = MutableStateFlow(FilterState())

data class FilterState(
    val selectedTags: List<Tag> = emptyList(),
    val tagFilterMode: FilterMode = FilterMode.OR,
    val selectedFolder: Folder? = null,
    val showFavoritesOnly: Boolean = false
)
```

#### 3.3 필터/정렬 UI
```kotlin
// 파일: ui/components/SortFilterBar.kt (새 파일)
@Composable
fun SortFilterBar(
    currentSort: SongSortOption,
    onSortChange: (SongSortOption) -> Unit,
    filterState: FilterState,
    onFilterClick: () -> Unit,
    activeFilterCount: Int
)
```

---

### Phase 4: 통계 대시보드

#### 4.1 통계 모델
```kotlin
// 파일: domain/model/Statistics.kt (새 파일)
data class LibraryStatistics(
    val totalSongs: Int,
    val totalSetlists: Int,
    val totalTags: Int,
    val favoriteSongs: Int,
    val tempoRange: IntRange?,
    val keyDistribution: Map<String, Int>,
    val timeSignatureDistribution: Map<String, Int>,
    val topTags: List<Pair<Tag, Int>>,
    val recentSongs: List<Song>,
    val recentSetlists: List<Setlist>
)
```

#### 4.2 통계 화면
```kotlin
// 파일: ui/screens/settings/StatisticsScreen.kt (새 파일)
@Composable
fun StatisticsScreen(
    onNavigateBack: () -> Unit,
    viewModel: StatisticsViewModel = hiltViewModel()
)
```

#### 4.3 차트 라이브러리
```kotlin
// build.gradle.kts에 추가
implementation("com.patrykandpatrick.vico:compose-m3:1.13.1")
```

---

### Phase 5: 기타 기능

#### 5.1 콘티 복제
```kotlin
// SetlistRepository에 추가
suspend fun duplicateSetlist(setlist: Setlist): Setlist {
    val newSetlist = setlist.copy(
        id = UUID.randomUUID(),
        title = "${setlist.title} 복사본",
        items = setlist.items.map { it.copy(id = UUID.randomUUID()) }
    )
    saveSetlist(newSetlist)
    return newSetlist
}
```

#### 5.2 PDF 레이아웃 선택
```kotlin
// 파일: domain/model/PdfLayout.kt (새 파일)
enum class PdfLayout {
    PORTRAIT_1_COLUMN,
    LANDSCAPE_2_COLUMN
}

// PdfUtils.kt 수정
fun generatePdf(setlist: Setlist, layout: PdfLayout): File
```

#### 5.3 (선택) 파일 Export/Import
```kotlin
// 파일: data/export/MusiconExporter.kt (새 파일)
class MusiconExporter {
    fun exportSongToFile(song: Song): File  // JSON + 이미지 ZIP
    fun exportSetlistToFile(setlist: Setlist): File
}

// 파일: data/export/MusiconImporter.kt (새 파일)
class MusiconImporter {
    fun importFromFile(file: File): ImportResult
}
```

---

## 개발 순서 및 예상 작업량

| Phase | 기능 | 예상 작업량 | 의존성 |
|-------|------|------------|--------|
| 1 | 유튜브 링크 | 1-2일 | 없음 |
| 2.1 | 태그 시스템 | 3-4일 | Phase 1 |
| 2.2 | 폴더 시스템 | 2-3일 | Phase 2.1 |
| 2.3 | 즐겨찾기 | 1일 | Phase 2.1 |
| 3 | 정렬/필터링 | 2-3일 | Phase 2 |
| 4 | 통계 대시보드 | 2-3일 | Phase 2, 3 |
| 5.1 | 콘티 복제 | 0.5일 | 없음 |
| 5.2 | PDF 레이아웃 | 1일 | 없음 |
| 5.3 | 파일 Export/Import | 2-3일 | 없음 (선택) |

**총 예상**: 약 2-3주

---

## Claude Code 개발 가이드

### 프로젝트 열기
```bash
cd "/Users/bear/Library/Mobile Documents/com~apple~CloudDocs/AppleAcademy/Android/Musicon"
```

### 파일 구조
```
app/src/main/java/com/musicon/
├── data/
│   ├── local/
│   │   ├── dao/          # Room DAO
│   │   ├── entity/       # Room Entity
│   │   ├── Migrations.kt
│   │   └── MusiconDatabase.kt
│   ├── repository/       # Repository 구현
│   └── export/           # (Phase 5) Export/Import
├── domain/
│   ├── model/            # Domain 모델
│   └── usecase/          # UseCase
├── ui/
│   ├── components/       # 재사용 컴포넌트
│   ├── navigation/       # Navigation
│   ├── screens/          # 화면별 폴더
│   └── theme/            # 테마
├── di/                   # Hilt 모듈
└── util/                 # 유틸리티
```

### 개발 시작 명령
```
Phase 1부터 시작하겠습니다. Song과 SetlistItem에 youtubeLink 필드를 추가하고,
Room Migration을 작성하고, UI에 유튜브 링크 입력 필드를 추가해주세요.
```

---

## 참고: iOS 코드 위치

필요시 iOS 구현을 참조할 수 있습니다:

```
/Users/bear/Library/Mobile Documents/com~apple~CloudDocs/AppleAcademy/Xcode/Musicon/Musicon/
├── Models/           # 도메인 모델
├── Views/            # 화면
├── Components/       # UI 컴포넌트
├── Services/         # 서비스 (CloudKit 등)
└── Utilities/        # 유틸리티
```

---

**작성자**: Claude Opus 4.5
**다음 단계**: Phase 1 개발 시작
