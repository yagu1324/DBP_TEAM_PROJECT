CREATE TABLE 차량 (차량_번호 VARCHAR(20) PRIMARY KEY, 차량_종류 CHAR(1) NOT NULL);
CREATE TABLE 주차장 (주차장_식별자 VARCHAR(20) PRIMARY KEY, 주차장명 VARCHAR(100), 총_주차_가능_면수 INT, 현재_주차_중인_차량_수 INT);
CREATE TABLE 이용기록 (
    이용기록_ID BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    차량_번호 VARCHAR(20) REFERENCES 차량(차량_번호),
    주차장_식별자 VARCHAR(20) REFERENCES 주차장(주차장_식별자),
    입차_시간 TIMESTAMP, 출차_시간 TIMESTAMP, 요일 VARCHAR(3), 시간대_구분 VARCHAR(10),
    충전구역_점유_여부 CHAR(1), 체류시간_분 INT, 주차요금 BIGINT,
    active_plate VARCHAR(20) GENERATED ALWAYS AS (CASE WHEN 출차_시간 IS NULL THEN 차량_번호 END) UNIQUE
);
INSERT INTO 주차장 VALUES ('P001','테스트 주차장',5,0);
