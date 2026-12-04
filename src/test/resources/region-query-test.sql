CREATE TABLE 주차장 (주차장_식별자 VARCHAR(20) PRIMARY KEY, 지역_코드 VARCHAR(20), 주차장명 VARCHAR(100), 총_주차_가능_면수 INT, 현재_주차_중인_차량_수 INT);
CREATE TABLE 전기차충전소 (충전소_식별자 VARCHAR(20), 주차장_식별자 VARCHAR(20));
CREATE TABLE 전기차충전기 (충전소_식별자 VARCHAR(20), 상태 VARCHAR(20));
INSERT INTO 주차장 VALUES ('P001','R01','동의대 제1주차장',5,4), ('P002','R01','서면 공영주차장',10,3), ('P003','R01','부전시장 주차장',4,4), ('P004','R02','다른 지역',3,1);
INSERT INTO 전기차충전소 VALUES ('S1','P002'), ('S2','P003');
INSERT INTO 전기차충전기 VALUES ('S1','사용가능'), ('S1','사용가능'), ('S2','점검중');
