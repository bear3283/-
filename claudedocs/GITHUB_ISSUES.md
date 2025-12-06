# 🐛 Musicon Android - GitHub Issues Template

**생성일**: 2025-12-03
**분석 기반**: Comprehensive Analysis Report

이 파일의 내용을 GitHub Issues로 복사해서 생성하세요.

---

## 🔴 CRITICAL Issues

### Issue #1: [CRITICAL] DatabaseModule creates duplicate database instance

**Labels**: `critical`, `bug`, `database`, `memory-leak`
**Priority**: P0 (Immediate)
**Effort**: 1 hour

**Description**:
DatabaseModule의 `populateDummyData()` 함수에서 새로운 데이터베이스 인스턴스를 생성하여 메모리 낭비와 데이터 불일치 위험이 있습니다.

**Current Code** (`DatabaseModule.kt:78-84`):
```kotlin
private suspend fun populateDummyData(context: Context) {
    val database = Room.databaseBuilder(  // ❌ Creates NEW instance!
        context,
        MusiconDatabase::class.java,
        "musicon_database"
    ).build()
    // ...
}
```

**Expected Behavior**:
이미 주입된 데이터베이스 인스턴스를 재사용해야 합니다.

**Proposed Fix**:
```kotlin
// Change function signature to inject database
private suspend fun populateDummyData(database: MusiconDatabase) {
    val songDao = database.songDao()
    val setlistDao = database.setlistDao()
    // Use injected instance
}

// Update the callback
.addCallback(object : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            val database = Room.databaseBuilder(
                context,
                MusiconDatabase::class.java,
                "musicon_database"
            ).build()
            populateDummyData(database)  // Pass instance
            database.close()
        }
    }
})
```

**Impact**:
- Memory leak risk
- Potential data inconsistency
- Performance degradation

**Acceptance Criteria**:
- [ ] Only one database instance used throughout the module
- [ ] Memory profiler shows no duplicate instances
- [ ] All dummy data populates correctly

---

### Issue #2: [CRITICAL] Destructive migration causes data loss

**Labels**: `critical`, `bug`, `database`, `data-loss`
**Priority**: P0 (Immediate)
**Effort**: 2-3 hours

**Description**:
`.fallbackToDestructiveMigration()` 사용으로 인해 앱 업데이트 시 모든 사용자 데이터가 삭제됩니다.

**Current Code** (`DatabaseModule.kt:39`):
```kotlin
return Room.databaseBuilder(context, MusiconDatabase::class.java, "musicon_database")
    .fallbackToDestructiveMigration()  // ❌ DELETES ALL DATA!
    .build()
```

**Expected Behavior**:
데이터베이스 스키마 변경 시 데이터를 보존하며 마이그레이션해야 합니다.

**Proposed Fix**:

1. Enable schema export in `MusiconDatabase.kt`:
```kotlin
@Database(
    entities = [...],
    version = 2,
    exportSchema = true  // ✅ Enable
)
```

2. Remove destructive migration and add proper migrations:
```kotlin
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        // Add migration logic here
    }
}

return Room.databaseBuilder(...)
    .addMigrations(MIGRATION_1_2)  // ✅ Add migrations
    .build()
```

3. Create `app/schemas/` directory for schema versions

**Impact**:
- **CRITICAL**: Users lose all data on app updates
- Poor user experience
- Negative reviews likely

**Acceptance Criteria**:
- [ ] Migrations defined for all schema changes
- [ ] exportSchema enabled
- [ ] Migration tests pass
- [ ] Data preserved across version updates

---

### Issue #3: [CRITICAL] SongRepository combines duplicate flow

**Labels**: `critical`, `bug`, `performance`, `repository`
**Priority**: P0 (Immediate)
**Effort**: 30 minutes

**Description**:
`getAllSongs()` 메서드가 같은 Flow를 두 번 조회하여 성능을 낭비하고 있습니다.

**Current Code** (`SongRepository.kt:19-20`):
```kotlin
fun getAllSongs(): Flow<List<Song>> {
    return songDao.getAllSongs().combine(
        songDao.getAllSongs()  // ❌ Duplicate query!
    ) { songs, _ ->
        songs.map { songEntity ->
            val sections = songDao.getSectionsBySongId(songEntity.id)
            val images = songDao.getImagesBySongId(songEntity.id)
            songEntity.toDomain(sections = sections, images = images.map { it.imageData })
        }
    }
}
```

**Expected Behavior**:
Flow를 한 번만 조회하고 적절하게 변환해야 합니다.

**Proposed Fix**:
```kotlin
fun getAllSongs(): Flow<List<Song>> {
    return songDao.getAllSongs()
        .map { songs ->
            songs.map { songEntity ->
                val sections = songDao.getSectionsBySongId(songEntity.id)
                val images = songDao.getImagesBySongId(songEntity.id)
                songEntity.toDomain(
                    sections = sections,
                    images = images.map { it.imageData }
                )
            }
        }
}
```

**Impact**:
- Unnecessary database queries
- Performance waste
- Battery drain

**Acceptance Criteria**:
- [ ] Only one database query per getAllSongs call
- [ ] All songs still load correctly with sections and images
- [ ] Performance profiler shows improvement

---

### Issue #4: [CRITICAL] Zero test coverage

**Labels**: `critical`, `testing`, `quality`
**Priority**: P0 (Before production)
**Effort**: 1-2 days (initial setup)

**Description**:
프로젝트에 테스트 코드가 전혀 없습니다. `test/` 및 `androidTest/` 디렉토리가 비어있습니다.

**Current State**:
- 0% code coverage
- No unit tests
- No instrumented tests
- No integration tests
- Testing dependencies present but unused

**Expected Behavior**:
최소 70% 코드 커버리지와 핵심 기능에 대한 테스트가 필요합니다.

**Proposed Implementation**:

**Phase 1**: Repository Tests (Priority)
```kotlin
// SongRepositoryTest.kt
@RunWith(MockKRunner::class)
class SongRepositoryTest {
    @MockK
    private lateinit var songDao: SongDao

    private lateinit var repository: SongRepository

    @Before
    fun setup() {
        MockKAnnotations.init(this)
        repository = SongRepository(songDao)
    }

    @Test
    fun `getAllSongs returns mapped domain models`() = runTest {
        // Given
        val entities = listOf(/* test data */)
        every { songDao.getAllSongs() } returns flowOf(entities)

        // When
        val result = repository.getAllSongs().first()

        // Then
        assertEquals(expected, result)
    }
}
```

**Phase 2**: ViewModel Tests
**Phase 3**: UseCase Tests
**Phase 4**: UI Tests

**Acceptance Criteria**:
- [ ] Repository tests (70% coverage)
- [ ] ViewModel tests (60% coverage)
- [ ] UseCase tests (80% coverage)
- [ ] Database tests (migration verification)
- [ ] CI/CD integration

---

### Issue #5: [CRITICAL] No database indices defined

**Labels**: `critical`, `performance`, `database`
**Priority**: P0 (Immediate)
**Effort**: 2 hours

**Description**:
데이터베이스 엔티티에 인덱스가 전혀 없어 모든 쿼리가 O(n) 테이블 스캔을 수행합니다.

**Current State**:
- Zero `@Index` annotations
- Queries like `getSectionsBySongId()` scan entire table
- Performance degrades linearly with data growth

**Expected Behavior**:
자주 쿼리되는 컬럼에 인덱스를 추가해야 합니다.

**Proposed Fix**:

```kotlin
// SongSectionEntity.kt
@Entity(
    tableName = "song_sections",
    indices = [
        Index(value = ["songId"]),  // ✅ Add index
        Index(value = ["songId", "order"])  // ✅ Composite index
    ]
)
data class SongSectionEntity(...)

// SheetMusicImageEntity.kt
@Entity(
    tableName = "sheet_music_images",
    indices = [
        Index(value = ["songId"]),
        Index(value = ["songId", "order"])
    ]
)
data class SheetMusicImageEntity(...)

// SetlistItemEntity.kt
@Entity(
    tableName = "setlist_items",
    indices = [
        Index(value = ["setlistId"]),
        Index(value = ["setlistId", "order"])
    ]
)
data class SetlistItemEntity(...)

// SetlistItemSectionEntity.kt
@Entity(
    tableName = "setlist_item_sections",
    indices = [
        Index(value = ["setlistItemId"]),
        Index(value = ["setlistItemId", "order"])
    ]
)
data class SetlistItemSectionEntity(...)
```

**Impact**:
- Slow queries (O(n) → O(log n))
- Battery drain from excessive CPU usage
- Poor UX with loading delays
- Scales badly with data growth

**Acceptance Criteria**:
- [ ] Indices added to all foreign key columns
- [ ] Composite indices for common query patterns
- [ ] Database version incremented
- [ ] Migration created
- [ ] Performance tests show improvement

---

### Issue #6: [CRITICAL] iText PDF library license risk

**Labels**: `critical`, `legal`, `license`, `dependencies`
**Priority**: P0 (Before commercialization)
**Effort**: 4-8 hours

**Description**:
iText 7 라이브러리는 AGPL 라이선스를 사용하여 상업적 사용 시 전체 앱을 오픈소스로 공개하거나 상용 라이선스를 구매해야 합니다.

**Current Dependency** (`build.gradle.kts:99`):
```kotlin
implementation("com.itextpdf:itext7-core:7.2.5")  // AGPL license!
```

**License Requirements (AGPL)**:
- Must open-source entire application
- OR purchase commercial license (~$3000/year)
- Cannot distribute proprietary app using AGPL library

**Decision Required**:

**Option A**: Purchase Commercial License
- Cost: ~$3000/year
- Keep current implementation
- Contact: iText Sales

**Option B**: Replace with Apache-licensed alternative
- Use Android's built-in `PdfDocument` API
- Use Apache PDFBox-Android
- Requires code refactoring

**Proposed Alternative (PdfDocument API)**:
```kotlin
// Replace iText with Android PdfDocument
import android.graphics.pdf.PdfDocument

fun generatePdf(setlist: Setlist): File {
    val document = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = document.startPage(pageInfo)

    // Draw content on page.canvas
    val canvas = page.canvas
    // ... drawing logic

    document.finishPage(page)

    val file = File(context.filesDir, "setlist.pdf")
    document.writeTo(FileOutputStream(file))
    document.close()

    return file
}
```

**Impact**:
- **CRITICAL LEGAL RISK** for commercial distribution
- Potential copyright violation
- App Store rejection risk

**Acceptance Criteria**:
- [ ] Legal decision made (commercial license OR replacement)
- [ ] If replacing: PdfDocument implementation complete
- [ ] All PDF generation features work
- [ ] No AGPL dependencies remain

---

## 🟡 HIGH Priority Issues

### Issue #7: [HIGH] Search functionality not implemented

**Labels**: `high`, `bug`, `feature`, `UX`
**Priority**: P1
**Effort**: 2 hours

**Description**:
검색 UI는 존재하지만 실제 필터링 로직이 없어 검색이 작동하지 않습니다.

**Current Code** (`SongViewModel.kt:121-122`):
```kotlin
fun updateSearchQuery(query: String) {
    _listUiState.update { it.copy(searchQuery = query) }
    // ❌ No filtering logic!
}
```

**Proposed Fix**:
```kotlin
fun updateSearchQuery(query: String) {
    _listUiState.update { it.copy(searchQuery = query) }
}

// In UI layer
val filteredSongs = remember(uiState.songs, uiState.searchQuery) {
    if (uiState.searchQuery.isBlank()) {
        uiState.songs
    } else {
        uiState.songs.filter { song ->
            song.title.contains(uiState.searchQuery, ignoreCase = true) ||
            song.key?.contains(uiState.searchQuery, ignoreCase = true) == true ||
            song.notes?.contains(uiState.searchQuery, ignoreCase = true) == true
        }
    }
}
```

**Acceptance Criteria**:
- [ ] Search filters by title, key, and notes
- [ ] Search is case-insensitive
- [ ] Results update in real-time as user types
- [ ] Empty query shows all songs

---

### Issue #8: [HIGH] No foreign key constraints

**Labels**: `high`, `database`, `data-integrity`
**Priority**: P1
**Effort**: 3 hours

**Description**:
데이터베이스 엔티티에 외래키 제약조건이 없어 데이터 무결성이 보장되지 않습니다.

**Proposed Fix**:
```kotlin
@Entity(
    tableName = "song_sections",
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["songId"])]
)
data class SongSectionEntity(...)
```

Apply to:
- SongSectionEntity → SongEntity
- SheetMusicImageEntity → SongEntity
- SetlistItemEntity → SetlistEntity
- SetlistItemSectionEntity → SetlistItemEntity

**Acceptance Criteria**:
- [ ] All foreign keys defined
- [ ] CASCADE delete behavior configured
- [ ] Orphaned records prevented
- [ ] Migration created and tested

---

### Issue #9: [HIGH] Unnecessary permissions requested

**Labels**: `high`, `security`, `privacy`
**Priority**: P1
**Effort**: 30 minutes

**Description**:
AndroidManifest에 사용하지 않는 권한이 요청되어 있습니다.

**Current Permissions** (`AndroidManifest.xml`):
```xml
<uses-permission android:name="android.permission.INTERNET" />           <!-- ❌ Not used -->
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" /> <!-- ❌ Not used -->
<uses-permission android:name="android.permission.CAMERA" />              <!-- ❌ Not used -->
```

**Investigation Needed**:
1. Search codebase for network usage
2. Search for camera usage
3. Verify app is truly offline-first

**Proposed Fix**:
Remove unused permissions or document their usage.

**Acceptance Criteria**:
- [ ] Only necessary permissions remain
- [ ] Each permission usage documented
- [ ] Privacy policy updated if needed

---

### Issue #10: [HIGH] Replace android.util.Log with Timber

**Labels**: `high`, `logging`, `code-quality`
**Priority**: P1
**Effort**: 2 hours

**Description**:
프로덕션 빌드에서 로그를 비활성화할 수 없습니다.

**Current Usage**:
- 10+ direct `android.util.Log` calls in DatabaseModule

**Proposed Fix**:

1. Add Timber dependency:
```kotlin
implementation("com.jakewharton.timber:timber:5.0.1")
```

2. Initialize in Application:
```kotlin
class MusiconApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
    }
}
```

3. Replace all Log calls:
```kotlin
// Before
android.util.Log.d("MusiconDatabase", "Database created")

// After
Timber.d("Database created")
```

**Acceptance Criteria**:
- [ ] Timber dependency added
- [ ] All android.util.Log calls replaced
- [ ] Logs only appear in debug builds
- [ ] No crashes in release build

---

### Issue #11: [HIGH] Namespace and applicationId mismatch

**Labels**: `high`, `configuration`
**Priority**: P1
**Effort**: 30 minutes

**Description**:
네임스페이스와 애플리케이션 ID가 불일치합니다.

**Current Config** (`build.gradle.kts`):
```kotlin
namespace = "com.musicon"        // line 9
applicationId = "com.contigom"   // line 13  ❌ Mismatch!
```

**Decision Required**:
- Use `com.musicon` for both? OR
- Use `com.contigom` for both?

**Proposed Fix**:
```kotlin
namespace = "com.musicon"
applicationId = "com.musicon"  // ✅ Match namespace
```

**Acceptance Criteria**:
- [ ] Namespace and applicationId aligned
- [ ] App builds and runs correctly
- [ ] No package import issues

---

## 🟠 MEDIUM Priority Issues

### Issue #12: [MEDIUM] No backup strategy

**Labels**: `medium`, `security`, `data-protection`
**Priority**: P2
**Effort**: 2-3 hours

**Current Config**:
```xml
android:allowBackup="true"  <!-- No BackupAgent defined -->
```

**Proposed Options**:
1. Implement BackupAgent for encrypted backups
2. Disable backup if not needed: `android:allowBackup="false"`

---

### Issue #13: [MEDIUM] No ProGuard optimization

**Labels**: `medium`, `optimization`, `security`
**Priority**: P2
**Effort**: 2-3 hours

Add optimized ProGuard rules for release builds.

---

### Issue #14: [MEDIUM] Documentation out of sync

**Labels**: `medium`, `documentation`
**Priority**: P2
**Effort**: 30 minutes

README says PDF export is "구현 예정" but it's already implemented in `PdfGenerator.kt`.

---

### Issue #15: [MEDIUM] No error tracking

**Labels**: `medium`, `monitoring`, `production`
**Priority**: P2
**Effort**: 2-3 hours

Add Firebase Crashlytics or Sentry for production error tracking.

---

### Issue #16: [MEDIUM] No performance monitoring

**Labels**: `medium`, `monitoring`, `performance`
**Priority**: P2
**Effort**: 2-3 hours

Add Firebase Performance Monitoring.

---

## 📋 Issue Creation Checklist

When creating these issues on GitHub:

- [ ] Copy issue title and description
- [ ] Add appropriate labels
- [ ] Set priority (P0/P1/P2)
- [ ] Add to project board
- [ ] Assign to milestone (Week 1, Week 2, etc.)
- [ ] Link related issues
- [ ] Add acceptance criteria as task list

---

## 🏷️ Label Definitions

- `critical`: Must fix before production
- `high`: Fix within 1-2 weeks
- `medium`: Improve when possible
- `low`: Nice to have
- `bug`: Functional issue
- `feature`: New functionality
- `performance`: Performance improvement
- `security`: Security concern
- `testing`: Test-related
- `documentation`: Documentation update
- `database`: Database-related
- `UI/UX`: User interface/experience

---

*Generated from Comprehensive Analysis Report*
*Analysis Date: 2025-12-03*
