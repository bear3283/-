# Musicon Refactoring Roadmap

## Status: Part A Complete ✅ | Parts B-D In Progress

**Created:** 2025-12-03
**Last Updated:** 2025-12-03
**Project:** Musicon Android App
**Architecture:** Clean Architecture (Data/Domain/Presentation)

---

## Executive Summary

### Current State (After Part A)
- ✅ All 6 critical issues resolved
- ✅ Database integrity guaranteed (migrations + indices)
- ✅ Test infrastructure established (32+ tests)
- ✅ Performance optimizations implemented
- ✅ Legal compliance achieved (iText replacement)

### Remaining Work
- 🟡 5 High priority issues
- 🟢 4 Medium priority issues
- 🔵 4 Low priority issues

### Overall Health Score
**Before Part A:** 45/100 (Critical state)
**After Part A:** 72/100 (Stable, improvements needed)
**Target:** 90+/100 (Production-ready)

---

## Roadmap Phases

### ✅ Phase A: Critical Issues Resolution (COMPLETE)
**Duration:** 1-2 days
**Status:** ✅ COMPLETE
**Issues:** #1, #2, #3, #4, #5, #6

### 🔄 Phase B: High Priority Improvements (CURRENT)
**Duration:** 2-3 days
**Status:** ⏳ PLANNED
**Issues:** #7, #8, #9, #10, #11

### ⏳ Phase C: Medium Priority Refinements
**Duration:** 1-2 days
**Status:** ⏳ PLANNED
**Issues:** #12, #13, #14, #15

### ⏳ Phase D: Low Priority Enhancements
**Duration:** 1 day
**Status:** ⏳ PLANNED
**Issues:** #16, code style, documentation

---

## Detailed Issue Breakdown

### 🟡 High Priority Issues (Phase B)

#### Issue #7: Search Functionality Not Implemented
**Priority:** 🟡 HIGH
**Severity:** Medium
**Category:** Feature Gap
**Effort:** 3-4 hours

**Problem:**
- SongListScreen has search UI but no filtering logic
- SetlistListScreen has search UI but no filtering logic
- Search queries ignored - all items displayed regardless
- Poor user experience when library grows

**Current Code:**
```kotlin
// SongListScreen.kt
val filteredSongs = uiState.songs  // ❌ No filtering applied!

// SetlistListScreen.kt
val filteredSetlists = uiState.setlists  // ❌ No filtering applied!
```

**Solution:**
```kotlin
// Implement proper filtering
val filteredSongs = if (uiState.searchQuery.isBlank()) {
    uiState.songs
} else {
    uiState.songs.filter { song ->
        song.title.contains(uiState.searchQuery, ignoreCase = true) ||
        song.key?.contains(uiState.searchQuery, ignoreCase = true) == true ||
        song.notes?.contains(uiState.searchQuery, ignoreCase = true) == true
    }
}
```

**Files to Modify:**
- `app/src/main/java/com/musicon/ui/screens/song/SongListScreen.kt`
- `app/src/main/java/com/musicon/ui/screens/setlist/SetlistListScreen.kt`

**Testing:**
- Add unit tests for search filtering logic
- Test edge cases: empty query, no results, special characters
- UI tests for search interaction

**Acceptance Criteria:**
- [ ] Search filters songs by title, key, and notes
- [ ] Search filters setlists by name and description
- [ ] Search is case-insensitive
- [ ] Empty search shows all items
- [ ] No results shows appropriate message
- [ ] Tests cover filtering logic

---

#### Issue #8: Missing Foreign Key Constraints (VERIFICATION NEEDED)
**Priority:** 🟡 HIGH (Analysis showed constraints exist)
**Severity:** Low (False alarm)
**Category:** Database Integrity
**Effort:** 1 hour (verification only)

**Problem (Original Analysis):**
- Analysis initially reported missing foreign key constraints
- Review showed constraints ARE properly defined with CASCADE delete

**Current Status:**
```kotlin
// SongSectionEntity.kt - HAS foreign key constraint
@Entity(
    foreignKeys = [
        ForeignKey(
            entity = SongEntity::class,
            parentColumns = ["id"],
            childColumns = ["songId"],
            onDelete = ForeignKey.CASCADE  // ✅ EXISTS
        )
    ]
)
```

**Action Required:**
- ✅ Verify all entity foreign keys
- ✅ Document that constraints exist
- ✅ Add tests to verify CASCADE behavior
- ❌ No code changes needed

**Files to Verify:**
- All entity files with relationships (already have constraints)

**Testing:**
- Add integration tests to verify CASCADE deletes work
- Test: Delete song → sections deleted
- Test: Delete setlist → items deleted
- Test: Delete setlist item → sections deleted

**Acceptance Criteria:**
- [ ] All foreign key constraints documented
- [ ] CASCADE delete behavior tested
- [ ] No orphaned records possible

---

#### Issue #9: Unnecessary Permissions
**Priority:** 🟡 HIGH
**Severity:** Medium
**Category:** Security & Privacy
**Effort:** 30 minutes

**Problem:**
```xml
<!-- AndroidManifest.xml -->
<uses-permission android:name="android.permission.INTERNET" />          <!-- ❌ Not used -->
<uses-permission android:name="android.permission.CAMERA" />            <!-- ❌ Not used -->
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" /> <!-- ❌ Not used -->
```

**Current Usage:**
- App is fully offline (Room database only)
- No network requests
- No camera usage
- No analytics or crash reporting

**Solution:**
Remove all three permissions from AndroidManifest.xml

**Files to Modify:**
- `app/src/main/AndroidManifest.xml`

**Testing:**
- Verify app installs without permissions
- Test all features work offline
- Check permission requests in runtime

**Acceptance Criteria:**
- [ ] INTERNET permission removed
- [ ] CAMERA permission removed
- [ ] ACCESS_NETWORK_STATE permission removed
- [ ] App functions normally
- [ ] No permission dialogs shown

---

#### Issue #10: Using android.util.Log Instead of Timber
**Priority:** 🟡 HIGH
**Severity:** Low
**Category:** Code Quality
**Effort:** 2-3 hours

**Problem:**
- 15+ instances of `android.util.Log` usage
- No centralized logging configuration
- Logs may leak sensitive data in production
- No automatic release build log stripping

**Current Code:**
```kotlin
// PdfGenerator.kt
android.util.Log.d("PdfGenerator", "Song ${index + 1}: title='${item.title}'")
android.util.Log.e("PdfGenerator", "Failed to draw title: ${e.message}", e)
```

**Solution:**
1. Add Timber dependency:
```kotlin
// build.gradle.kts
implementation("com.jakewharton.timber:timber:5.0.1")
```

2. Initialize in Application class:
```kotlin
// MusiconApplication.kt
class MusiconApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
    }
}
```

3. Replace Log calls:
```kotlin
// BEFORE
android.util.Log.d("PdfGenerator", "Message")

// AFTER
Timber.d("Message")  // Tag automatic from class name
```

**Files to Modify:**
- `app/build.gradle.kts` - Add Timber dependency
- `app/src/main/java/com/musicon/MusiconApplication.kt` - Initialize Timber
- `app/src/main/java/com/musicon/util/PdfGenerator.kt` - Replace Log calls
- Any other files using android.util.Log

**Migration Script:**
```bash
# Find all Log usages
grep -r "android.util.Log" app/src/main/java --include="*.kt"

# Replace pattern:
# android.util.Log.d(TAG, "message") → Timber.d("message")
# android.util.Log.e(TAG, "message", e) → Timber.e(e, "message")
```

**Testing:**
- Verify logs appear in debug builds
- Verify logs removed in release builds
- Test crash reporting still works

**Acceptance Criteria:**
- [ ] Timber dependency added
- [ ] Timber initialized in Application
- [ ] All android.util.Log replaced with Timber
- [ ] Logs only appear in debug builds
- [ ] No sensitive data in logs

---

#### Issue #11: Namespace Mismatch
**Priority:** 🟡 HIGH
**Severity:** Low
**Category:** Configuration
**Effort:** 15 minutes

**Problem:**
```kotlin
// build.gradle.kts (app level)
namespace = "com.musicon"  // ✅ Correct

// But possibly some configs use:
// com.contigom  // ❌ Wrong
```

**Investigation Needed:**
- Check all build.gradle.kts files
- Check AndroidManifest.xml package
- Check import statements
- Check R file references

**Solution:**
Ensure all references use `com.musicon`:
- ApplicationId: `com.musicon`
- Namespace: `com.musicon`
- Package in AndroidManifest: `com.musicon`

**Files to Check:**
- `build.gradle.kts` (root and app)
- `app/src/main/AndroidManifest.xml`
- All Kotlin files import statements

**Testing:**
- Clean and rebuild project
- Verify app installs correctly
- Check no duplicate resources

**Acceptance Criteria:**
- [ ] All namespace references are `com.musicon`
- [ ] No `com.contigom` references remain
- [ ] App builds and runs correctly

---

### 🟢 Medium Priority Issues (Phase C)

#### Issue #12: Hardcoded Strings Not in Resources
**Priority:** 🟢 MEDIUM
**Severity:** Low
**Category:** Maintainability & i18n
**Effort:** 4-5 hours

**Problem:**
- Many UI strings hardcoded in Kotlin files
- Prevents internationalization
- Makes text changes require code modifications
- Inconsistent text across app

**Examples:**
```kotlin
// Hardcoded in code
Text("세트리스트")  // Should be string resource
Button(onClick = {}) { Text("저장") }  // Should be string resource
```

**Solution:**
1. Extract strings to resources:
```xml
<!-- strings.xml -->
<string name="setlist_title">세트리스트</string>
<string name="button_save">저장</string>
<string name="button_cancel">취소</string>
```

2. Use in code:
```kotlin
Text(stringResource(R.string.setlist_title))
Button(onClick = {}) { Text(stringResource(R.string.button_save)) }
```

**Strategy:**
- Start with most visible UI strings
- Group related strings (buttons, labels, messages, errors)
- Create logical string naming convention
- Consider future localization needs

**Files to Modify:**
- `app/src/main/res/values/strings.xml` - Add string resources
- All screen files with hardcoded strings

**Acceptance Criteria:**
- [ ] No hardcoded Korean strings in code
- [ ] All UI text in string resources
- [ ] Consistent naming convention
- [ ] Ready for future localization

---

#### Issue #13: No Error Boundary in Compose UI
**Priority:** 🟢 MEDIUM
**Severity:** Medium
**Category:** User Experience
**Effort:** 3-4 hours

**Problem:**
- Unhandled exceptions crash app
- No graceful error recovery
- Poor user experience on errors

**Solution:**
Create error boundary pattern:

```kotlin
@Composable
fun ErrorBoundary(
    onError: (Throwable) -> Unit = {},
    content: @Composable () -> Unit
) {
    var error by remember { mutableStateOf<Throwable?>(null) }

    if (error != null) {
        ErrorScreen(
            error = error!!,
            onRetry = { error = null }
        )
    } else {
        DisposableEffect(Unit) {
            val handler = CoroutineExceptionHandler { _, throwable ->
                error = throwable
                onError(throwable)
            }
            // Set up error handling
            onDispose { }
        }
        content()
    }
}
```

**Files to Create:**
- `app/src/main/java/com/musicon/ui/components/ErrorBoundary.kt`
- `app/src/main/java/com/musicon/ui/screens/ErrorScreen.kt`

**Files to Modify:**
- Wrap main screens with ErrorBoundary

**Acceptance Criteria:**
- [ ] Error boundary component created
- [ ] Errors caught and displayed gracefully
- [ ] User can retry after error
- [ ] Errors logged for debugging

---

#### Issue #14: Missing Input Validation
**Priority:** 🟢 MEDIUM
**Severity:** Medium
**Category:** Data Integrity
**Effort:** 3-4 hours

**Problem:**
- No validation for song title (can be empty)
- No validation for tempo (can be negative)
- No validation for time signature format
- No validation for setlist name

**Current Code:**
```kotlin
// No validation before save
viewModel.saveSong(
    Song(
        title = "",  // ❌ Empty allowed
        tempo = -10,  // ❌ Negative allowed
        key = "XYZ"  // ❌ Invalid key allowed
    )
)
```

**Solution:**
Add validation in ViewModel:

```kotlin
fun validateSong(song: Song): ValidationResult {
    return when {
        song.title.isBlank() ->
            ValidationResult.Error("Title cannot be empty")
        song.tempo != null && song.tempo <= 0 ->
            ValidationResult.Error("Tempo must be positive")
        song.key != null && !isValidKey(song.key) ->
            ValidationResult.Error("Invalid key")
        else -> ValidationResult.Success
    }
}
```

**Files to Create:**
- `app/src/main/java/com/musicon/domain/validation/ValidationResult.kt`
- `app/src/main/java/com/musicon/domain/validation/SongValidator.kt`
- `app/src/main/java/com/musicon/domain/validation/SetlistValidator.kt`

**Files to Modify:**
- ViewModels to use validators before save
- UI to show validation errors

**Testing:**
- Unit tests for all validation rules
- UI tests for validation error display

**Acceptance Criteria:**
- [ ] Song title cannot be empty
- [ ] Tempo must be positive if provided
- [ ] Key must be valid musical key
- [ ] Time signature must be valid format
- [ ] Setlist name cannot be empty
- [ ] Validation errors shown to user

---

#### Issue #15: Inconsistent Error Handling Patterns
**Priority:** 🟢 MEDIUM
**Severity:** Low
**Category:** Code Quality
**Effort:** 2-3 hours

**Problem:**
- Mix of try-catch, Result, and nullable returns
- No consistent error propagation strategy
- Some errors silently swallowed

**Examples:**
```kotlin
// Pattern 1: try-catch
try { saveSong() } catch (e: Exception) { log(e) }

// Pattern 2: nullable return
fun getSong(): Song? = try { ... } catch { null }

// Pattern 3: Result
fun loadData(): Result<Data> = runCatching { ... }
```

**Solution:**
Standardize on Result pattern:

```kotlin
// Repository layer
suspend fun saveSong(song: Song): Result<Unit> = runCatching {
    songDao.insert(song)
}

// Use case layer
suspend fun SaveSongUseCase.invoke(song: Song): Result<Unit> {
    return repository.saveSong(song)
}

// ViewModel layer
viewModelScope.launch {
    when (val result = saveSongUseCase(song)) {
        is Result.Success -> /* success UI */
        is Result.Failure -> /* error UI */
    }
}
```

**Files to Modify:**
- All repositories (convert to Result pattern)
- All use cases (propagate Result)
- All ViewModels (handle Result)

**Acceptance Criteria:**
- [ ] Consistent Result usage in repositories
- [ ] Use cases propagate errors correctly
- [ ] ViewModels handle all error cases
- [ ] No silently swallowed errors

---

### 🔵 Low Priority Issues (Phase D)

#### Issue #16: Missing Accessibility Content Descriptions
**Priority:** 🔵 LOW
**Severity:** Low
**Category:** Accessibility
**Effort:** 2-3 hours

**Problem:**
```kotlin
Icon(
    imageVector = Icons.Default.Add,
    contentDescription = null  // ❌ Not accessible
)
```

**Solution:**
```kotlin
Icon(
    imageVector = Icons.Default.Add,
    contentDescription = stringResource(R.string.add_song)
)
```

**Files to Modify:**
- All screen files with Icon, IconButton, Image
- Add content description string resources

**Acceptance Criteria:**
- [ ] All icons have content descriptions
- [ ] All images have descriptions
- [ ] All buttons have semantic labels
- [ ] TalkBack navigation works

---

## Implementation Strategy

### Phase B Execution Plan (High Priority)

**Week 1:**
- Day 1: Implement search filtering (#7)
- Day 2: Migrate to Timber logging (#10)
- Day 3: Remove unnecessary permissions (#9) + verify foreign keys (#8)
- Day 4: Fix namespace mismatch (#11)
- Day 5: Testing and validation

**Approach:**
- One issue per day for focused work
- Write tests before implementation
- Document each change
- Code review before merge

### Phase C Execution Plan (Medium Priority)

**Week 2:**
- Day 1-2: Extract hardcoded strings (#12)
- Day 3: Implement error boundary (#13)
- Day 4: Add input validation (#14)
- Day 5: Standardize error handling (#15)

### Phase D Execution Plan (Low Priority)

**Week 3:**
- Day 1-2: Add accessibility descriptions (#16)
- Day 3: Code style cleanup
- Day 4: Documentation updates
- Day 5: Final review and polish

---

## Testing Strategy

### Test Coverage Goals
- **Current:** ~40% (tested components)
- **Phase B Target:** 60%
- **Phase C Target:** 75%
- **Phase D Target:** 85%+

### Test Types
1. **Unit Tests:** Repository, Use Case, ViewModel
2. **Integration Tests:** Database operations, data flow
3. **UI Tests:** Screen interactions, navigation
4. **Accessibility Tests:** TalkBack, content descriptions

### CI/CD Integration
- Run tests on every commit
- Block merge if tests fail
- Coverage reports generated
- Performance benchmarks tracked

---

## Quality Gates

### Phase B Completion Criteria
- [ ] All high priority issues resolved
- [ ] Test coverage ≥ 60%
- [ ] No critical or high severity bugs
- [ ] Code review approved
- [ ] Documentation updated

### Phase C Completion Criteria
- [ ] All medium priority issues resolved
- [ ] Test coverage ≥ 75%
- [ ] String resources extracted
- [ ] Input validation implemented
- [ ] Error handling standardized

### Phase D Completion Criteria
- [ ] All low priority issues resolved
- [ ] Test coverage ≥ 85%
- [ ] Accessibility audit passed
- [ ] Code style consistent
- [ ] Documentation complete

---

## Risk Management

### Technical Risks

**Risk 1: Breaking Changes During Refactoring**
- **Likelihood:** Medium
- **Impact:** High
- **Mitigation:**
  - Comprehensive test suite
  - Feature flags for gradual rollout
  - Version control with easy rollback

**Risk 2: Performance Regression**
- **Likelihood:** Low
- **Impact:** Medium
- **Mitigation:**
  - Performance benchmarks before/after
  - Profiling during development
  - Composite indices already added

**Risk 3: Scope Creep**
- **Likelihood:** High
- **Impact:** Medium
- **Mitigation:**
  - Strict issue prioritization
  - Time-boxed phases
  - Regular progress reviews

### Resource Risks

**Risk 4: Time Constraints**
- **Likelihood:** Medium
- **Impact:** Medium
- **Mitigation:**
  - Phases can be executed independently
  - Critical issues already resolved
  - Can pause between phases

---

## Success Metrics

### Code Quality
- **Test Coverage:** 40% → 85%
- **Code Duplication:** < 5%
- **Cyclomatic Complexity:** < 10 per method
- **Technical Debt:** Minimal

### Performance
- **App Launch:** < 2 seconds
- **Screen Navigation:** < 100ms
- **Database Queries:** < 50ms (indexed)
- **PDF Generation:** < 3 seconds

### User Experience
- **Crash Rate:** < 0.1%
- **Error Recovery:** 100% graceful
- **Accessibility:** WCAG 2.1 AA compliant
- **Offline Functionality:** 100%

---

## Dependencies and Blockers

### External Dependencies
- Timber: 5.0.1 (stable)
- Room: 2.6.1 (already integrated)
- Compose: Current version (stable)

### No Blockers
- All critical issues resolved
- Test infrastructure established
- Migration system in place

---

## Timeline Summary

| Phase | Duration | Start | End | Status |
|-------|----------|-------|-----|--------|
| **A: Critical** | 2 days | Day 1 | Day 2 | ✅ COMPLETE |
| **B: High Priority** | 3 days | Day 3 | Day 5 | ⏳ PLANNED |
| **C: Medium Priority** | 3 days | Day 6 | Day 8 | ⏳ PLANNED |
| **D: Low Priority** | 2 days | Day 9 | Day 10 | ⏳ PLANNED |
| **Total** | 10 days | - | - | 20% Complete |

**Actual Calendar Time:** 2-3 weeks (allowing for reviews, testing, documentation)

---

## Appendix

### Related Documents
- `COMPREHENSIVE_ANALYSIS_REPORT.md` - Initial analysis
- `PART_A_COMPLETION_SUMMARY.md` - Critical issues resolution
- `TEST_INFRASTRUCTURE_SUMMARY.md` - Testing strategy
- `ITEXT_MIGRATION_GUIDE.md` - PDF generation migration

### Tool Configuration
- **Detekt:** Code quality analysis
- **ktlint:** Code style enforcement
- **JaCoCo:** Test coverage reporting
- **Gradle:** Build automation

### Contact & Support
- **Project Lead:** TBD
- **Technical Lead:** TBD
- **Code Reviews:** Required for all phases
- **Escalation Path:** TBD

---

**Document Version:** 1.0
**Last Updated:** 2025-12-03
**Status:** ✅ Part A Complete, Part B Ready
**Next Review:** After Phase B completion
