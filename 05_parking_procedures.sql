/* =====================================================================
   저장 프로시저 3개  (보고서 2.4(1) / 2.4 CallableStatement 호출 형식 기준)
   - 결과는 모두 SYS_REFCURSOR(OUT 마지막 매개변수)로 반환합니다.
   - 웹 호출 형식
        {call P_RECOMMEND_PARKING(?, ?, ?)}
        {call P_PARKING_USAGE_STATS(?, ?, ?)}
        {call P_CHECK_PARKING_DATA(?)}
   - 실행 순서: 01(테이블, 트리거) -> 03(더미 데이터) -> 05(이 파일)
   ===================================================================== */

-- ---------------------------------------------------------------------
-- 프로시저 1) 주차장 추천
--   IN  p_region_code : 지역 코드 (예: 'R01')
--   IN  p_ev_needed   : EV 충전 필요 여부 'Y' / 'N'  (그 외 값이면 ORA-20010)
--   OUT p_result      : 추천 주차장 최대 5개
--   조건: 빈자리가 있는 주차장만, 혼잡도 낮은 순
--         (동률이면 남은 면수 많은 순 -> 식별자 순)
--         EV 필요 'Y' 이면 사용가능 충전기가 1대 이상 있는 주차장만
--   반환 열: 주차장_식별자, 주차장명, 주소, 총_주차_가능_면수,
--            현재_주차_중인_차량_수, 남은_면수, 혼잡도(%), 사용가능_충전기_수, 기본요금
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE P_RECOMMEND_PARKING (
    p_region_code  IN  VARCHAR2,
    p_ev_needed    IN  VARCHAR2,
    p_result       OUT SYS_REFCURSOR
)
IS
    v_ev  VARCHAR2(10) := UPPER(NVL(TRIM(p_ev_needed), 'N'));
BEGIN
    IF v_ev NOT IN ('Y', 'N') THEN
        RAISE_APPLICATION_ERROR(-20010,
            'EV 충전 필요 여부는 Y 또는 N 이어야 합니다. (입력값: ' || p_ev_needed || ')');
    END IF;

    OPEN p_result FOR
        SELECT p.주차장_식별자,
               p.주차장명,
               p.주소,
               p.총_주차_가능_면수,
               p.현재_주차_중인_차량_수,
               p.총_주차_가능_면수 - p.현재_주차_중인_차량_수                  AS 남은_면수,
               ROUND(p.현재_주차_중인_차량_수 * 100 / p.총_주차_가능_면수, 1)   AS 혼잡도,
               (SELECT COUNT(*)
                  FROM 전기차충전기 c
                  JOIN 전기차충전소 s ON s.충전소_식별자 = c.충전소_식별자
                 WHERE s.주차장_식별자 = p.주차장_식별자
                   AND c.상태 = '사용가능')                                     AS 사용가능_충전기_수,
               p.기본요금
          FROM 주차장 p
         WHERE p.지역_코드 = p_region_code
           AND p.현재_주차_중인_차량_수 < p.총_주차_가능_면수
           AND (v_ev = 'N'
                OR EXISTS (SELECT 1
                             FROM 전기차충전기 c
                             JOIN 전기차충전소 s ON s.충전소_식별자 = c.충전소_식별자
                            WHERE s.주차장_식별자 = p.주차장_식별자
                              AND c.상태 = '사용가능'))
         ORDER BY 혼잡도 ASC, 남은_면수 DESC, p.주차장_식별자
         FETCH FIRST 5 ROWS ONLY;
END P_RECOMMEND_PARKING;
/

-- ---------------------------------------------------------------------
-- 프로시저 2) 기간별 이용 통계
--   IN  p_start_date : 시작일 (DATE, 시각은 무시하고 그날 0시부터)
--   IN  p_end_date   : 종료일 (DATE, 그날 24시까지 포함)  -> 시작일 > 종료일이면 ORA-20011
--   OUT p_result     : 입차일이 기간 내인 이용기록을 주차장별로 집계
--   반환 열: 주차장_식별자, 주차장명, 이용_건수, 출차완료_건수, 평균_체류시간_분
--   - 이용 기록이 없는 주차장도 이용_건수 0 으로 나옵니다.
--   - 평균_체류시간_분 은 출차 완료 건만 평균하며, 출차 완료 건이 없으면 NULL 입니다.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE P_PARKING_USAGE_STATS (
    p_start_date  IN  DATE,
    p_end_date    IN  DATE,
    p_result      OUT SYS_REFCURSOR
)
IS
BEGIN
    IF p_start_date IS NULL OR p_end_date IS NULL OR p_start_date > p_end_date THEN
        RAISE_APPLICATION_ERROR(-20011,
            '시작일과 종료일을 확인하세요. (시작일은 종료일보다 늦을 수 없습니다.)');
    END IF;

    OPEN p_result FOR
        SELECT p.주차장_식별자,
               p.주차장명,
               COUNT(u.이용기록_ID)          AS 이용_건수,
               COUNT(u.출차_시간)            AS 출차완료_건수,
               ROUND(AVG(u.체류시간_분), 1)  AS 평균_체류시간_분
          FROM 주차장 p
          LEFT JOIN 이용기록 u
                 ON u.주차장_식별자 = p.주차장_식별자
                AND u.입차_시간 >= TRUNC(p_start_date)
                AND u.입차_시간 <  TRUNC(p_end_date) + 1
         GROUP BY p.주차장_식별자, p.주차장명
         ORDER BY 이용_건수 DESC, p.주차장_식별자;
END P_PARKING_USAGE_STATS;
/

-- ---------------------------------------------------------------------
-- 프로시저 3) 데이터 정합성 점검
--   OUT p_result : 저장된 현재 차량 수와 실제 미출차 이용기록 수가 다른 주차장
--   반환 열: 주차장_식별자, 주차장명, 저장된_차량_수, 실제_미출차_건수, 차이
--            (차이 = 저장된_차량_수 - 실제_미출차_건수)
--   - 불일치가 없으면 0행(빈 커서)을 반환합니다.
-- ---------------------------------------------------------------------
CREATE OR REPLACE PROCEDURE P_CHECK_PARKING_DATA (
    p_result  OUT SYS_REFCURSOR
)
IS
BEGIN
    OPEN p_result FOR
        SELECT p.주차장_식별자,
               p.주차장명,
               p.현재_주차_중인_차량_수                       AS 저장된_차량_수,
               NVL(u.cnt, 0)                                  AS 실제_미출차_건수,
               p.현재_주차_중인_차량_수 - NVL(u.cnt, 0)       AS 차이
          FROM 주차장 p
          LEFT JOIN (SELECT 주차장_식별자, COUNT(*) AS cnt
                       FROM 이용기록
                      WHERE 출차_시간 IS NULL
                      GROUP BY 주차장_식별자) u
                 ON u.주차장_식별자 = p.주차장_식별자
         WHERE p.현재_주차_중인_차량_수 <> NVL(u.cnt, 0)
         ORDER BY p.주차장_식별자;
END P_CHECK_PARKING_DATA;
/

-- 생성 결과 확인 (STATUS 가 모두 VALID 여야 합니다)
SELECT object_name, status FROM user_objects
 WHERE object_type = 'PROCEDURE'
   AND object_name IN ('P_RECOMMEND_PARKING', 'P_PARKING_USAGE_STATS', 'P_CHECK_PARKING_DATA');
