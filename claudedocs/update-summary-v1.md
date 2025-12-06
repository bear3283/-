# Musicon v1.1 업데이트 요약

## 빠른 개요

**목표**: 베타 사용자 피드백 기반 크리티컬 버그 수정 및 UX 개선
**일정**: 3주 (3 스프린트)
**DB 변경**: 없음 (기존 스키마 활용)

---

## 해결할 이슈 (10개)

### 🔴 Critical (4개)
1. **섹션 라벨 손실**: "Verse 1" → 저장 → "V"로 절단
2. **재정렬 불가**: 새 콘티에서 곡 순서 못 바꿈
3. **PDF 텍스트 겹침**: 2단 레이아웃 깨짐
4. **초기화 불가 (BLOCKER)**: BPM 선택 후 "없음"으로 못 돌림

### 🟡 High (3개)
5. **하단 메뉴 겹침**: Galaxy 네비게이션 바 충돌
6. **커스텀 섹션명**: Piano/Break 등 임의 섹션명 정식 지원
7. **PDF 가독성**: 악보 이미지 작아서 읽기 어려움

### 🟢 Medium (3개)
8. **PDF 레이아웃 옵션**: 1곡/페이지 vs 2곡/페이지
9. **딥링크 공유**: 링크로 콘티 바로 열기
10. **갤러리 공유**: 갤러리 앱에서 이미지 직접 추가

---

## 3주 스프린트 계획

### Week 1: 크리티컬 버그 수정
- ✅ 섹션 라벨 자동 넘버링
- ✅ BPM/Key/Time Signature 초기화 버튼
- ✅ 재정렬 UX 개선 (드래그 핸들 + 큰 버튼)
- ✅ Safe Area 적용 (네비게이션 바 겹침 해결)

**결과**: 일상 사용 가능한 안정 버전

### Week 2: UX 개선 + 신규 기능
- ✅ 커스텀 섹션명 UI
- ✅ Deep Link 구현
- ✅ 갤러리 공유 인텐트
- ✅ PDF 레이아웃 옵션 다이얼로그

**결과**: 요청 기능 구현 완료

### Week 3: PDF 완성
- ✅ PDF 텍스트 겹침 수정
- ✅ 1곡/2곡 페이지 렌더링
- ✅ QA 및 베타 배포

**결과**: 릴리스 준비 완료

---

## 주요 설계 결정

### 1. DB 마이그레이션 불필요
- `customName` 필드 이미 존재 → UI만 추가
- 모든 이슈가 로직/UI 수정으로 해결

### 2. 자동 넘버링 로직
```kotlin
// Verse 추가 시 기존 Verse 개수 세어 자동으로 "1", "2", "3" 부여
val nextNumber = sections.count { it.type == SectionType.VERSE } + 1
newSection.customLabel = nextNumber.toString()
```

### 3. 초기화 UI 패턴
```
Dialog: [없음] [취소] [확인]
TextField: [120 BPM ❌] ← trailing clear icon
```

### 4. Safe Area 적용
```kotlin
enableEdgeToEdge()
Scaffold(modifier = Modifier.systemBarsPadding())
```

---

## 위험 요소

### 🔴 Critical: PDF 생성 로직 위치 불명
- **현상**: 코드베이스에서 PDF 생성 코드를 찾지 못함
- **대응**: Week 0에 전체 검색 수행 → 없으면 새로 작성
- **Plan B**: Sprint 3 완료 불가 시 v1.2로 연기

### 🟡 High: Sprint 3 초과 근무 가능성
- **대응**: Sprint 2 여유 시간에 선착수
- **버퍼**: 각 스프린트 1.5-2일 버퍼 포함

---

## 성공 지표

### 정량적
- 크래시율 < 0.5%
- ANR < 0.1%
- PDF 생성 < 5초 (10곡)
- 베타 만족도 > 4.5/5.0

### 정성적
- "섹션 라벨 사라짐" 리포트 0건
- "BPM 초기화 안 됨" 리포트 0건
- "순서 변경 안 됨" 리포트 0건
- "PDF 겹침" 리포트 0건

---

## Next Steps (Week 0)

### 사전 준비 (총 4시간)
1. **PDF 로직 찾기** (2h)
   ```bash
   grep -r "PdfDocument\|PrintHelper" app/src/
   git log --all --grep="pdf" --oneline
   ```
2. **Feature branch 생성** (30m)
3. **베타 테스터 안내** (30m)
4. **개발 환경 설정** (1h)

### Week 1 Day 1
- Sprint 1 킥오프
- Task 1.1 시작: 섹션 라벨 자동 넘버링

---

## 파일 위치

**상세 문서**: `claudedocs/update-design-document-v1.md`
**이 요약**: `claudedocs/update-summary-v1.md`

---

**작성**: 2025-12-06
**버전**: v1.0
**승인 대기**: Product Owner

