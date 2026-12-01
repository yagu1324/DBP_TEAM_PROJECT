/* =====================================================================
   트리거 동작 확인용 테스트 스크립트  (01_parking_schema_triggers.sql 실행 후)
   - 보고서 2.4(5) 시나리오: 정상 입차 / 혼잡 경고(연쇄) / 정상 출차 / 만차 입차
   - 맨 아래 ROLLBACK 으로 테스트 데이터(DML)를 되돌립니다.
   - 오류가 나야 하는 구문은 ORA-20001 / ORA-20003 이 나오는 것이 정상입니다.
   ===================================================================== */

-- 0. 기초 데이터 (P001: 40면, P002: 2면)
INSERT INTO 지역 (지역_코드, 지역명) VALUES ('R01', '부산진구');

INSERT INTO 주차장 (주차장_식별자, 지역_코드, 주차장명, 주소, 주차_구역, 총_주차_가능_면수)
VALUES ('P001', 'R01', '테스트 주차장 A', '부산 부산진구 테스트로 1', 'A구역', 40);

INSERT INTO 주차장 (주차장_식별자, 지역_코드, 주차장명, 주소, 주차_구역, 총_주차_가능_면수)
VALUES ('P002', 'R01', '테스트 주차장 B', '부산 부산진구 테스트로 2', 'B구역', 2);


-- 1. 정상 입차: 31대 입차 -> 현재 31대(77.5%), 혼잡알림 0건이어야 함
BEGIN
    FOR i IN 1..31 LOOP
        INSERT INTO 차량 (차량_번호, 차량_종류)
        VALUES ('12가' || LPAD(i, 4, '0'), 'G');

        INSERT INTO 이용기록 (차량_번호, 주차장_식별자, 입차_시간, 요일, 시간대_구분, 충전구역_점유_여부)
        VALUES ('12가' || LPAD(i, 4, '0'), 'P001', SYSDATE,
                TO_CHAR(SYSDATE, 'DY', 'NLS_DATE_LANGUAGE=KOREAN'), '오전', 'N');
    END LOOP;
END;
/

SELECT 현재_주차_중인_차량_수 AS 현재대수 FROM 주차장 WHERE 주차장_식별자 = 'P001';   -- 31
SELECT COUNT(*) AS 알림건수 FROM 혼잡알림 WHERE 주차장_식별자 = 'P001';              -- 0


-- 2. 혼잡 경고(연쇄 실행): 32번째 입차 -> 32대(80%), 혼잡알림 1건 생성
INSERT INTO 차량 (차량_번호, 차량_종류) VALUES ('12가0032', 'E');
INSERT INTO 이용기록 (차량_번호, 주차장_식별자, 입차_시간, 요일, 시간대_구분, 충전구역_점유_여부)
VALUES ('12가0032', 'P001', SYSDATE,
        TO_CHAR(SYSDATE, 'DY', 'NLS_DATE_LANGUAGE=KOREAN'), '오전', 'N');

SELECT 현재_주차_중인_차량_수 AS 현재대수 FROM 주차장 WHERE 주차장_식별자 = 'P001';   -- 32
SELECT 알림_ID, 혼잡도, 알림_유형, 내용 FROM 혼잡알림 WHERE 주차장_식별자 = 'P001';  -- 1건

-- 2-1. 이미 80% 이상인 상태에서 33번째 입차 -> 알림이 추가로 생기지 않아야 함 (여전히 1건)
INSERT INTO 차량 (차량_번호, 차량_종류) VALUES ('12가0033', 'G');
INSERT INTO 이용기록 (차량_번호, 주차장_식별자, 입차_시간, 요일, 시간대_구분, 충전구역_점유_여부)
VALUES ('12가0033', 'P001', SYSDATE,
        TO_CHAR(SYSDATE, 'DY', 'NLS_DATE_LANGUAGE=KOREAN'), '오전', 'N');

SELECT COUNT(*) AS 알림건수 FROM 혼잡알림 WHERE 주차장_식별자 = 'P001';              -- 1


-- 3. 정상 출차: 입차 45분 후 출차 -> 체류시간 45분, 요금 2,000원, 현재 차량 수 -1
UPDATE 이용기록
   SET 출차_시간 = 입차_시간 + 45 / 1440
 WHERE 차량_번호 = '12가0001' AND 출차_시간 IS NULL;

SELECT 이용기록_ID, 체류시간_분, 주차요금 FROM 이용기록 WHERE 차량_번호 = '12가0001';  -- 45, 2000
SELECT 현재_주차_중인_차량_수 AS 현재대수 FROM 주차장 WHERE 주차장_식별자 = 'P001';      -- 32

-- 3-1. 중복 출차 -> ORA-20003 (이미 출차 처리된 이용기록입니다.)
UPDATE 이용기록
   SET 출차_시간 = 입차_시간 + 60 / 1440
 WHERE 차량_번호 = '12가0001';


-- 4. 만차 입차(예외): P002(2면)에 3대 입차 -> 3번째에서 ORA-20001
INSERT INTO 차량 (차량_번호, 차량_종류) VALUES ('34나0001', 'G');
INSERT INTO 차량 (차량_번호, 차량_종류) VALUES ('34나0002', 'G');
INSERT INTO 차량 (차량_번호, 차량_종류) VALUES ('34나0003', 'G');

INSERT INTO 이용기록 (차량_번호, 주차장_식별자, 입차_시간, 요일, 시간대_구분, 충전구역_점유_여부)
VALUES ('34나0001', 'P002', SYSDATE,
        TO_CHAR(SYSDATE, 'DY', 'NLS_DATE_LANGUAGE=KOREAN'), '오전', 'N');
INSERT INTO 이용기록 (차량_번호, 주차장_식별자, 입차_시간, 요일, 시간대_구분, 충전구역_점유_여부)
VALUES ('34나0002', 'P002', SYSDATE,
        TO_CHAR(SYSDATE, 'DY', 'NLS_DATE_LANGUAGE=KOREAN'), '오전', 'N');
-- 아래 INSERT 는 만차 오류가 나야 정상
INSERT INTO 이용기록 (차량_번호, 주차장_식별자, 입차_시간, 요일, 시간대_구분, 충전구역_점유_여부)
VALUES ('34나0003', 'P002', SYSDATE,
        TO_CHAR(SYSDATE, 'DY', 'NLS_DATE_LANGUAGE=KOREAN'), '오전', 'N');

SELECT 현재_주차_중인_차량_수 AS 현재대수 FROM 주차장 WHERE 주차장_식별자 = 'P002';   -- 2
SELECT COUNT(*) AS 이용기록건수 FROM 이용기록 WHERE 차량_번호 = '34나0003';           -- 0 (롤백됨)


-- 5. 테스트 데이터 되돌리기
ROLLBACK;
