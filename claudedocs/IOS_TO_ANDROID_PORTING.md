# iOS → Android 포팅 분석 (팀 기능 제외)

작성: 2026-07-04. 대상: iOS Musicon(SwiftUI/SwiftData) → Android Musicon(Compose/클린아키텍처).
팀 탭(찬양팀 협업)은 범위에서 제외.

---

## 1. PDF 내보내기 — iOS와 동일하게 (구현 완료, 빌드 검증 필요)

### 문제(수정 전)
`PdfDocumentGenerator.drawSlot`이 **아래→위(bottom-up) 좌표**로 그려서 iOS와 레이아웃이 뒤집혀 있었음:
- Android(수정 전): 악보(위) → 순서 평문 → 제목 → 날짜(맨 아래)
- iOS(목표): 헤더(상단) → 번호.제목(코드/템포/박자) → **순서 색상 뱃지** → 악보 → 메모

핵심 차이 4가지:
1. **좌표 방향** — bottom-up → **top-down**
2. **순서 표시** — `"Verse > Pre-Chorus > Chorus"` 평문 → **섹션 타입 색상의 둥근 뱃지 + `→` 화살표**
3. **연속 동일 섹션 묶음** — 없음 → **`×N`** (예: `V ×4`)
4. **정보 포맷** — `(D / 64 bpm / 4/4)` → `(코드: D | 템포: 64 BPM | 박자: 4/4)`
5. **헤더 위치** — 하단 중앙 → **좌상단**

### 수정 내용 (`app/.../util/PdfDocumentGenerator.kt` 전체 재작성)
- `drawSlot`을 top-down으로 재작성 (currentY를 위→아래로 증가).
- `drawStructureBadges()` 추가 — `순서: ` 라벨 + `RectF` 둥근 뱃지(섹션 색상) + `→`, width 초과 시 줄바꿈.
- `buildStructureBadges()` 추가 — 연속 동일 라벨을 `×N`으로 묶음(iOS `groupedConsecutive` 대응).
- 뱃지 색상 = `SectionType.color`(또는 `SectionCustomization.color`)를 `.toArgb()`로 변환 → **Android 앱 UI와 색상 일관**.
- 정보 포맷을 `코드:/템포: BPM/박자:`로 변경. 헤더를 좌상단으로 이동.

### 남은 것 (Android에 선행 기능이 없어 미반영)
iOS PDF는 악보 위에 **섹션 핀·코드 핀·필기(annotation)** 를 렌더링하지만, Android엔 아직 이 기능들이 없음(아래 2절). 해당 기능 포팅 후 PDF에도 오버레이 추가 가능. (스크린샷 비교 대상엔 핀/필기가 없었으므로 현재 레이아웃 일치는 달성.)

### 검증
- 정적 검증 통과(모델 참조 존재). **Android Studio에서 빌드 + 실제 PDF 내보내 iOS와 육안 비교 필요** (이 CLI 환경엔 JDK가 없어 Gradle 미실행).

---

## 2. 기능 격차 (iOS 있음 / Android 없음·부분)

파일 수 기준 교차 스캔(2026-07-04):

| 기능 | iOS | Android | 상태 | 우선순위 |
|------|-----|---------|------|----------|
| 곡/콘티/설정/태그/폴더/정렬/필터 | ✅ | ✅ | 대체로 패리티 | — |
| 통계(Statistics) | ✅ | ✅ | 있음 | — |
| PDF 내보내기 | ✅ | ✅(레이아웃 이번 통일) | 색상 뱃지까지 완료 | ✅ 완료 |
| **코드 핀(ChordPin)** | 17f | **0f** | **없음** | 🔴 높음 |
| **필기/주석(annotation)** | 31f | **0f** | **없음** | 🔴 높음 |
| **섹션 핀(SectionPin)** | 9f | 최소 | **사실상 없음** | 🟡 중간 |
| 외부 공유(공개 링크) | 63f | 4f | 부분(인텐트 정도) | 🟡 중간 |
| 온보딩(Onboarding) | 5f | **0f** | 없음 | 🟢 낮음 |
| 공연 모드(Performance) | 19f | 7f | 부분 | 🟡 확인 필요 |
| 도움말(Help/시뮬레이션) | 다수 | 없음 | 없음 | 🟢 낮음 |

### 포팅 시 필요한 것 (핀·필기 = PDF 완전 일치의 전제)
1. **모델 추가**: `SectionPin`(imageIndex, normalizedX/Y, label, colorHex, scale), `ChordPin`(+ chords 리스트), 악보별 `annotation`(경로/스트로크 데이터).
   - iOS는 SwiftData 필드로 보관. Android는 Room 엔티티/컬럼(JSON) 추가 필요.
2. **UI**: 악보 상세에서 핀 추가/이동(정규화 좌표), 코드 핀(코드 다이어그램 연동 — Android엔 이미 Piano/Guitar 다이어그램 있음), 필기(Compose Canvas + 포인터 입력).
3. **PDF**: 위 데이터가 생기면 `drawSlot` 이미지 위에 핀/필기 오버레이 그리기(iOS `SetlistPDFRenderer`의 핀/annotation 블록 이식).

### 권장 진행 순서
1. ✅ PDF 레이아웃 일치(완료) → Android Studio 빌드·육안 검증
2. 🔴 코드 핀 + 필기(악보 위 주석) — 사용자 가치 큼, PDF 완전 일치의 전제
3. 🟡 섹션 핀, 외부 공유 다듬기
4. 🟢 온보딩·도움말

---

## 참고: iOS 렌더러 원본
`ios/Musicon/Components/Shared/SetlistPDFRenderer.swift` — 슬롯/뱃지/핀/필기 렌더링 기준 구현.
섹션 색상(iOS RGB)과 Android(`SectionType.color`)는 색조가 다름 — 현재는 **Android 색을 유지**(앱 UI 일관). iOS 색조까지 100% 맞추려면 별도 결정 필요.
