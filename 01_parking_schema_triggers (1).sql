/* =====================================================================
   주차장 관리 및 혼잡도 분석 웹 시스템  -  Oracle 테이블 + 트리거
   기준 문서 : 8조 1차 설계 보고서 (2.2 키/관계, 2.3 릴레이션 스키마, 2.4 트리거)
   실행 방법 : SQL Developer 에서 전체 선택 후 "스크립트 실행(F5)"
   요구 사항 : Oracle 12.2 이상 (IDENTITY 컬럼, 30바이트를 넘는 한글 식별자)
   ===================================================================== */

/* ---------------------------------------------------------------------
   [재실행용] 기존 객체 삭제 - 필요할 때만 주석을 풀어서 실행하세요.
   ---------------------------------------------------------------------
DROP TRIGGER TRG_PARKING_CONGESTION_ALERT;
DROP TRIGGER TRG_PARKING_EXIT_COUNT;
DROP TRIGGER TRG_PARKING_EXIT_FEE;
DROP TRIGGER TRG_PARKING_ENTRY_COUNT;
DROP TABLE 혼잡알림       CASCADE CONSTRAINTS PURGE;
DROP TABLE 전기차충전기   CASCADE CONSTRAINTS PURGE;
DROP TABLE 전기차충전소   CASCADE CONSTRAINTS PURGE;
DROP TABLE 이용기록       CASCADE CONSTRAINTS PURGE;
DROP TABLE 주차장         CASCADE CONSTRAINTS PURGE;
DROP TABLE 차량           CASCADE CONSTRAINTS PURGE;
DROP TABLE 지역           CASCADE CONSTRAINTS PURGE;
*/


/* =====================================================================
   1. 테이블 생성 (부모 -> 자식 순서)
   ===================================================================== */

-- ① 지역
CREATE TABLE 지역 (
    지역_코드   VARCHAR2(20)   NOT NULL,
    지역명      VARCHAR2(100)  NOT NULL,
    CONSTRAINT PK_REGION PRIMARY KEY (지역_코드)
);

-- ③ 차량  (G: 일반 / E: 전기 / H: 하이브리드)
CREATE TABLE 차량 (
    차량_번호   VARCHAR2(20)   NOT NULL,
    차량_종류   CHAR(1)        NOT NULL,
    CONSTRAINT PK_VEHICLE      PRIMARY KEY (차량_번호),
    CONSTRAINT CK_VEHICLE_TYPE CHECK (차량_종류 IN ('G', 'E', 'H'))
);

-- ② 주차장
CREATE TABLE 주차장 (
    주차장_식별자             VARCHAR2(20)   NOT NULL,
    지역_코드                 VARCHAR2(20)   NOT NULL,
    주차장명                  VARCHAR2(100)  NOT NULL,
    주소                      VARCHAR2(200),
    주차_구역                 VARCHAR2(100),
    총_주차_가능_면수         NUMBER(5)      NOT NULL,
    현재_주차_중인_차량_수    NUMBER(5)      DEFAULT 0    NOT NULL,
    기본시간_분               NUMBER(5)      DEFAULT 30   NOT NULL,
    기본요금                  NUMBER(10)     DEFAULT 1000 NOT NULL,
    추가단위_분               NUMBER(5)      DEFAULT 10   NOT NULL,
    추가요금                  NUMBER(10)     DEFAULT 500  NOT NULL,
    CONSTRAINT PK_PARKING_LOT      PRIMARY KEY (주차장_식별자),
    CONSTRAINT FK_PARKING_REGION   FOREIGN KEY (지역_코드) REFERENCES 지역 (지역_코드),
    CONSTRAINT CK_PARKING_TOTAL    CHECK (총_주차_가능_면수 >= 1),
    CONSTRAINT CK_PARKING_CURRENT  CHECK (현재_주차_중인_차량_수 >= 0
                                          AND 현재_주차_중인_차량_수 <= 총_주차_가능_면수),
    CONSTRAINT CK_PARKING_RATE     CHECK (기본시간_분 > 0 AND 기본요금 >= 0
                                          AND 추가단위_분 > 0 AND 추가요금 >= 0)
);

-- ④ 이용기록
CREATE TABLE 이용기록 (
    이용기록_ID           NUMBER         GENERATED ALWAYS AS IDENTITY,
    차량_번호             VARCHAR2(20)   NOT NULL,
    주차장_식별자         VARCHAR2(20)   NOT NULL,
    입차_시간             DATE           DEFAULT SYSDATE NOT NULL,
    출차_시간             DATE,                              -- 미출차 시 NULL
    요일                  VARCHAR2(3),
    시간대_구분           VARCHAR2(10),
    충전구역_점유_여부    CHAR(1)        DEFAULT 'N' NOT NULL,
    체류시간_분           NUMBER,                            -- 출차 시 트리거가 계산
    주차요금              NUMBER(10),                        -- 출차 시 트리거가 계산
    CONSTRAINT PK_USAGE_RECORD   PRIMARY KEY (이용기록_ID),
    CONSTRAINT FK_USAGE_VEHICLE  FOREIGN KEY (차량_번호)     REFERENCES 차량   (차량_번호),
    CONSTRAINT FK_USAGE_PARKING  FOREIGN KEY (주차장_식별자) REFERENCES 주차장 (주차장_식별자),
    CONSTRAINT CK_USAGE_OUT_TIME CHECK (출차_시간 IS NULL OR 출차_시간 >= 입차_시간),
    CONSTRAINT CK_USAGE_CHARGE   CHECK (충전구역_점유_여부 IN ('Y', 'N'))
);

-- 한 차량은 동시에 미출차 이용기록을 1건만 가질 수 있다. (요구사항 2.1 제약)
CREATE UNIQUE INDEX UX_USAGE_ACTIVE_VEHICLE
    ON 이용기록 (CASE WHEN 출차_시간 IS NULL THEN 차량_번호 END);

-- ⑤ 전기차충전소
CREATE TABLE 전기차충전소 (
    충전소_식별자   VARCHAR2(20)  NOT NULL,
    주차장_식별자   VARCHAR2(20)  NOT NULL,
    CONSTRAINT PK_EV_STATION         PRIMARY KEY (충전소_식별자),
    CONSTRAINT FK_EV_STATION_PARKING FOREIGN KEY (주차장_식별자) REFERENCES 주차장 (주차장_식별자)
);

-- ⑥ 전기차충전기  (복합키: 충전소_식별자 + 충전기_번호)
CREATE TABLE 전기차충전기 (
    충전소_식별자   VARCHAR2(20)  NOT NULL,
    충전기_번호     NUMBER        NOT NULL,
    충전기_타입     VARCHAR2(30)  NOT NULL,                  -- 급속 / 완속
    상태            VARCHAR2(20)  DEFAULT '사용가능' NOT NULL, -- 사용가능 / 점검중
    CONSTRAINT PK_EV_CHARGER         PRIMARY KEY (충전소_식별자, 충전기_번호),
    CONSTRAINT FK_EV_CHARGER_STATION FOREIGN KEY (충전소_식별자) REFERENCES 전기차충전소 (충전소_식별자),
    CONSTRAINT CK_EV_CHARGER_TYPE    CHECK (충전기_타입 IN ('급속', '완속')),
    CONSTRAINT CK_EV_CHARGER_STATUS  CHECK (상태 IN ('사용가능', '점검중'))
);

-- ⑦ 혼잡알림
CREATE TABLE 혼잡알림 (
    알림_ID         NUMBER         GENERATED ALWAYS AS IDENTITY,
    주차장_식별자   VARCHAR2(20)   NOT NULL,
    발생_시간       DATE           DEFAULT SYSDATE NOT NULL,
    혼잡도          NUMBER(5,2)    NOT NULL,                  -- 당시 혼잡도(%)
    알림_유형       VARCHAR2(20),
    내용            VARCHAR2(200),
    CONSTRAINT PK_CONGESTION_ALERT PRIMARY KEY (알림_ID),
    CONSTRAINT FK_ALERT_PARKING    FOREIGN KEY (주차장_식별자) REFERENCES 주차장 (주차장_식별자)
);


/* =====================================================================
   2. 트리거 4개
   ===================================================================== */

-- ---------------------------------------------------------------------
-- 트리거 1) 입차 차량 수 갱신
--   이용기록 AFTER INSERT -> 주차장 현재 차량 수 +1, 만차이면 오류
--   (출차_시간이 NULL 인 '현재 주차 중' 기록만 대수에 반영한다)
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER TRG_PARKING_ENTRY_COUNT
AFTER INSERT ON 이용기록
FOR EACH ROW
WHEN (NEW.출차_시간 IS NULL)
BEGIN
    UPDATE 주차장
       SET 현재_주차_중인_차량_수 = 현재_주차_중인_차량_수 + 1
     WHERE 주차장_식별자 = :NEW.주차장_식별자
       AND 현재_주차_중인_차량_수 < 총_주차_가능_면수;

    -- 갱신된 행이 없으면 이미 만차 -> 입차 취소(문장 단위 롤백)
    IF SQL%ROWCOUNT = 0 THEN
        RAISE_APPLICATION_ERROR(-20001,
            '만차입니다. 입차할 수 없습니다. (주차장: ' || :NEW.주차장_식별자 || ')');
    END IF;
END;
/

-- ---------------------------------------------------------------------
-- 트리거 2) 출차 요금 계산
--   출차_시간 BEFORE UPDATE -> 체류시간_분, 주차요금을 :NEW 값으로 저장
--   요금: 기본시간 이내 기본요금, 초과분은 추가단위(분) 올림 x 추가요금
--         (기본 30분 1,000원 / 초과 10분 단위 500원, 예: 45분 -> 2,000원)
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER TRG_PARKING_EXIT_FEE
BEFORE UPDATE OF 출차_시간 ON 이용기록
FOR EACH ROW
DECLARE
    v_base_min   주차장.기본시간_분%TYPE;
    v_base_fee   주차장.기본요금%TYPE;
    v_add_min    주차장.추가단위_분%TYPE;
    v_add_fee    주차장.추가요금%TYPE;
    v_stay_min   NUMBER;
BEGIN
    IF :OLD.출차_시간 IS NULL AND :NEW.출차_시간 IS NOT NULL THEN
        -- 정상 출차 처리
        IF :NEW.출차_시간 < :NEW.입차_시간 THEN
            RAISE_APPLICATION_ERROR(-20002,
                '출차 시각은 입차 시각보다 빠를 수 없습니다.');
        END IF;

        SELECT 기본시간_분, 기본요금, 추가단위_분, 추가요금
          INTO v_base_min, v_base_fee, v_add_min, v_add_fee
          FROM 주차장
         WHERE 주차장_식별자 = :NEW.주차장_식별자;

        -- 초 단위로 환산한 뒤 분 단위로 올림
        v_stay_min := CEIL(ROUND((:NEW.출차_시간 - :NEW.입차_시간) * 86400) / 60);

        :NEW.체류시간_분 := v_stay_min;

        IF v_stay_min > v_base_min THEN
            :NEW.주차요금 := v_base_fee
                           + CEIL((v_stay_min - v_base_min) / v_add_min) * v_add_fee;
        ELSE
            :NEW.주차요금 := v_base_fee;
        END IF;

    ELSIF :OLD.출차_시간 IS NOT NULL
          AND (:NEW.출차_시간 IS NULL OR :NEW.출차_시간 <> :OLD.출차_시간) THEN
        -- 이미 완료된 출차를 다시 처리하는 경우
        RAISE_APPLICATION_ERROR(-20003, '이미 출차 처리된 이용기록입니다.');
    END IF;
END;
/

-- ---------------------------------------------------------------------
-- 트리거 3) 출차 차량 수 갱신
--   출차_시간 AFTER UPDATE -> 활성 기록이 출차 처리될 때 현재 차량 수 -1
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER TRG_PARKING_EXIT_COUNT
AFTER UPDATE OF 출차_시간 ON 이용기록
FOR EACH ROW
WHEN (OLD.출차_시간 IS NULL AND NEW.출차_시간 IS NOT NULL)
BEGIN
    UPDATE 주차장
       SET 현재_주차_중인_차량_수 = 현재_주차_중인_차량_수 - 1
     WHERE 주차장_식별자 = :OLD.주차장_식별자;
END;
/

-- ---------------------------------------------------------------------
-- 트리거 4) 혼잡도 경고
--   주차장 차량 수 AFTER UPDATE -> 혼잡도가 80% 미만에서 80% 이상으로
--   올라가는 순간에만 혼잡알림 1건 저장
--   (나눗셈 대신 곱셈으로 비교: 현재 x 100 >= 80 x 총면수)
-- ---------------------------------------------------------------------
CREATE OR REPLACE TRIGGER TRG_PARKING_CONGESTION_ALERT
AFTER UPDATE OF 현재_주차_중인_차량_수 ON 주차장
FOR EACH ROW
WHEN (NEW.현재_주차_중인_차량_수 * 100 >= 80 * NEW.총_주차_가능_면수
      AND OLD.현재_주차_중인_차량_수 * 100 <  80 * OLD.총_주차_가능_면수)
BEGIN
    INSERT INTO 혼잡알림 (주차장_식별자, 발생_시간, 혼잡도, 알림_유형, 내용)
    VALUES (
        :NEW.주차장_식별자,
        SYSDATE,
        ROUND(:NEW.현재_주차_중인_차량_수 * 100 / :NEW.총_주차_가능_면수, 2),
        '혼잡경고',
        '혼잡도 80% 이상 진입 (현재 ' || :NEW.현재_주차_중인_차량_수
            || '대 / 총 ' || :NEW.총_주차_가능_면수 || '면)'
    );
END;
/

-- 생성 결과 확인
SELECT table_name   FROM user_tables   WHERE table_name IN
    ('지역','주차장','차량','이용기록','전기차충전소','전기차충전기','혼잡알림');
SELECT trigger_name, status FROM user_triggers WHERE trigger_name LIKE 'TRG_PARKING%';
