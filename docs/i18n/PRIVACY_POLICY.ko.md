# 개인정보 처리방침 — CoatCrew

**시행일:** 2026년 12월 28일  
**배급사:** Northfield Software LTD (`89 Queens Head Road, Birmingham, UK`)  
**문의:** `maanindersinghsidhu@gmail.com`

## 1. 로컬 우선 및 오프라인 동작
CoatCrew는 도장 견적, 치수, 바탕면 설정 및 맞춤 SKU 프리셋을 Room 및 Jetpack DataStore를 통해 기기 내에 안전하게 저장합니다. 핵심 물량 계산기, CSV 조색 목록 내보내기 및 작업 타이머 사용에는 계정이나 인터넷 연결이 필요하지 않습니다.

## 2. 선택적 클라우드 동기화 및 AI 기능 (Pro)
- **선택적 Google 로그인 및 클라우드 동기화:** 설정에서 Google 로그인을 선택하면 견적 데이터는 테넌트가 격리된 Cloud Firestore 데이터베이스(`fleet-04-maani` 프로젝트의 `coat-crew`) 내 사용자 전용 경로에만 저장됩니다.
- **AI 사진 전처리 분석기:** 권한이 필요 없는 Android 사진 선택기로 사진을 고르면 축소된 이미지만 Firebase AI Logic(`gemini-2.5-flash`)으로 안전하게 전송되어 도장 및 전처리 추정치만 반환합니다. CoatCrew는 백그라운드에서 사진 보관함에 접근하지 않습니다.
- **Google Play 결제:** 구독 및 평생 이용권 결제는 Google Play에서 직접 처리되며, CoatCrew는 결제 카드 정보를 수집하거나 저장하지 않습니다.

## 3. 권한 및 데이터 삭제
CoatCrew는 위험한 런타임 권한(위치, 연락처, 카메라 권한 등)을 요청하지 않습니다. 저장된 견적에서 언제든지 로컬 데이터를 삭제하거나 설정에서 로그아웃할 수 있으며, 클라우드 데이터 삭제는 `maanindersinghsidhu@gmail.com`으로 요청하실 수 있습니다.
