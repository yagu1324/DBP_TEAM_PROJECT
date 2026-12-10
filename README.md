# DBP_TEAM_PROJECT

## 8조 주차장 관리 및 혼잡도 분석 웹 시스템

이용자는 지역별로 빈자리가 있는 주차장을 찾고, 관리자는 차량 입출차와 주차장 이용 현황을 확인한다. Java 17, Gradle, Spring Boot MVC, Thymeleaf, Oracle을 사용한다.

**첫 통합 목표**는 부산진구(`R01`)를 선택했을 때 Oracle에서 읽은 주차장 세 곳이 웹 화면에 표시되는 것이다. 기본 더미 데이터를 기준으로 동의대 제1주차장은 4/5대, 서면 공영주차장은 3/10대, 부전시장 주차장은 4/4대다. 분자는 현재 차량 수, 분모는 총면수다. 만차인 부전시장 주차장도 현황에는 표시하고 추천에서는 제외한다.

## 통합 현황 · 2026년 12월 9일

팀 SQL은 테이블·트리거(01), 더미 데이터(03), 프로시저(05) 순서로 준비한다. 부산진구 결과 대조에는 04, 프로시저 수동 실행에는 07을 사용한다. Spring Boot 기본 프로젝트와 화면 3개가 main에 올라와 있다. 조회·추천 화면은 지역 코드와 충전 조건을 받아 아래 서비스를 호출하고 결과를 같은 표에 표시한다.

## 역할과 첫 작업

| 담당 | 첫 작업 | 팀에 전달할 결과 |
|---|---|---|
| 김현민 · Oracle DB | 빈 테스트 스키마에서 01로 객체를 생성하고 02로 트리거를 검증한다. 02의 마지막 롤백을 확인한 뒤 03을 적재한다. | R01 조회 결과와 트리거 테스트 결과. 이후 추천·정합성·통계 프로시저의 매개변수 순서와 반환 열 이름 |
| 김민석 · 웹 | 지역 선택과 조회 결과 표를 Thymeleaf로 만들고 Controller에서 조회 Service를 호출한다. | 첫 조회 화면. 이후 추천, 입출차 관리, 관리자 통계·경고 화면과 성공·실패 안내 |
| 김주신 · DB 연동 및 통합 | Spring Boot에 Oracle 연결을 설정하고 공통 Repository 인터페이스와 기본 JDBC 조회를 구현한다. | 웹에서 호출할 Service 메서드와 결과 DTO. 이후 입출차 트랜잭션, 프로시저 호출, JdbcTemplate·JPA 교체 시연 |

02와 03은 같은 지역·주차장 키를 사용한다. 트리거 시나리오를 다시 검증할 때는 더미 데이터가 없는 테스트 스키마를 사용한다.

## 화면과 업무 규칙

| 화면 | 사용자가 할 일 | 화면에 보여줄 결과 |
|---|---|---|
| 주차장 현황·추천 | 지역 선택 후 조회. 추천할 때 충전 필요 여부 선택 | 총면수·현재 대수·남은 면수·혼잡도·충전 가능 여부. 추천은 빈자리 있는 곳 최대 5개 |
| 입출차 관리 | 차량번호·차종·주차장으로 입차 등록. 주차 중인 차량을 선택해 출차 처리 | 처리 후 현재 대수와 남은 자리. 출차 시 체류시간과 요금. 만차·중복 요청 시 실패 이유 |
| 관리자 통계·알림 | 기간별 이용 통계 조회, 차량 수 정합성 점검, 혼잡 경고 이력 확인 | 주차장별 입차 건수와 평균 체류시간, 저장 차량 수와 미출차 건수의 차이, 최신순 경고 목록 |

- **추천**은 혼잡도 오름차순, 남은 면수 내림차순, 주차장 식별자 오름차순으로 정렬한다. 충전이 필요하면 상태가 ‘사용가능’인 충전기가 한 대 이상인 곳만 포함한다.
- **입출차**는 한 차량에 미출차 기록을 한 건만 허용한다. 신규 차량 등록과 입차를 한 트랜잭션으로 묶어 만차 등으로 입차에 실패하면 함께 되돌린다.
- **요금과 차량 수**는 Oracle 트리거가 처리하고 Java는 결과를 다시 읽는다. 체류시간을 분 단위로 올림해 주차장별 요금을 적용한다. 기본 설정은 30분까지 1,000원, 초과 10분당 500원이다.
- **혼잡 경고**는 혼잡도가 80% 미만에서 80% 이상이 될 때 한 건을 기록한다. 기준 미만으로 내려간 뒤 재진입하면 다시 기록한다.
- **기간 통계**는 시작일과 종료일을 포함한다. 해당 기간에 입차한 모든 건을 세고, 그중 출차가 완료된 건으로 평균 체류시간을 구한다.

## 수업 내용을 코드에 적용하는 방법

아래 메서드명은 팀이 연결할 위치를 보여주는 설계안이다. Controller가 화면 입력을 받고, Service가 업무 단위를 처리하며, Repository가 Oracle에 접근한다.

| 기능 | Controller → Service | Repository와 Oracle |
|---|---|---|
| 지역 조회 | `ParkingWebController.parkingPage (mode=status)` → `ParkingService.findByRegion` | `ParkingQueryRepository.findByRegion`이 지역 코드를 받아 주차장 목록을 반환 |
| 추천 | `ParkingWebController.parkingPage (mode=recommend)` → `ParkingProcedureService.recommend` | `ParkingProcedureRepository.recommend` → JDBC `CallableStatement` → `P_RECOMMEND_PARKING` |
| 입차 | `ParkingWebController.processEntry` → `VehicleService.enter` | 신규 차량이면 등록 후 이용기록 추가. 차량 수 증가와 80% 경고는 트리거가 처리 |
| 출차 | `ParkingWebController.processExit` → `VehicleService.exit` | 활성 기록의 출차 시각 갱신. 트리거가 기록한 체류시간·요금과 갱신된 차량 수 조회 |
| 기간 통계 | `ParkingWebController.adminPage` → `ParkingProcedureService.usageStats` | `P_PARKING_USAGE_STATS` 호출 |
| 정합성 점검 | `ParkingWebController.adminPage` → `ParkingProcedureService.checkCounts` | `P_CHECK_PARKING_DATA` 호출. 불일치가 없으면 화면에 정상 표시 |
| 경고 이력 | `ParkingWebController.adminPage` → `ParkingAlertService.history` | `ParkingAlertRepository.findLatestFirst`가 혼잡알림과 주차장을 연결해 최신순 조회 |

**Repository 다형성**은 첫 지역 조회로 시연한다. 같은 인터페이스를 JDBC, JdbcTemplate, JPA로 각각 구현하고 Spring 설정에서 구현체를 하나씩 선택한다. 기본값은 `jdbc`이고 `parking.query.repository`를 `jdbc-template` 또는 `jpa`로 설정하면 같은 `ParkingService.findByRegion`이 선택한 구현을 사용한다. 입·출차에서는 같은 JDBC 연결에서 자동 커밋을 끄고 차량 등록, 이용기록 변경, 결과 재조회가 모두 성공하면 커밋한다. 오류가 나면 롤백한다.

## 통합 순서와 시연 기준

1. **지역 조회** — 브라우저에서 R01을 선택해 세 주차장의 이름과 대수가 SQL Developer 결과와 일치하는지 확인한다.
2. **입출차** — 기본요금 주차장에서 45분 출차 시 2,000원인지, 만차 입차와 중복 출차가 거절되는지 확인한다. 40면 주차장에 32번째 차량이 들어갈 때 경고 1건, 33번째에도 총 1건인지 검증한다.
3. **추천·관리 기능** — 추천에서 만차 주차장과 충전 조건에 맞지 않는 주차장이 제외되는지 확인한다. 통계·정합성·경고 이력을 Oracle 결과와 대조한다.
4. **다형성·보고서** — Repository 구현을 교체해 같은 화면 결과를 확인하고, 기능별 실제 호출 메서드와 DB·웹 실행 결과를 보고서에 담는다.

각자 담당 브랜치에서 작업하고 PR에 구현한 기능과 확인한 결과를 남긴다.
