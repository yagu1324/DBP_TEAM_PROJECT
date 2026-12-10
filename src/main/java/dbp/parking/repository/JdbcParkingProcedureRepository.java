package dbp.parking.repository;

import dbp.parking.dto.*;
import java.sql.CallableStatement;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import oracle.jdbc.OracleTypes;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcParkingProcedureRepository implements ParkingProcedureRepository {
    private final DataSource dataSource;

    public JdbcParkingProcedureRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public List<ParkingRecommendation> recommend(String regionCode, boolean needsCharging) {
        List<ParkingRecommendation> results = new ArrayList<>();
        try (java.sql.Connection connection = dataSource.getConnection();
             CallableStatement statement = connection.prepareCall("{call P_RECOMMEND_PARKING(?, ?, ?)}")) {
            statement.setString(1, regionCode);
            statement.setString(2, needsCharging ? "Y" : "N");
            statement.registerOutParameter(3, OracleTypes.CURSOR);
            statement.executeQuery();
            try (ResultSet rows = (ResultSet) statement.getObject(3)) {
                while (rows.next()) {
                    results.add(new ParkingRecommendation(rows.getString("주차장_식별자"),
                            rows.getString("주차장명"), rows.getString("주소"), rows.getInt("총_주차_가능_면수"),
                            rows.getInt("현재_주차_중인_차량_수"), rows.getInt("남은_면수"),
                            rows.getBigDecimal("혼잡도"), rows.getInt("사용가능_충전기_수"), rows.getLong("기본요금")));
                }
            }
        } catch (SQLException ex) {
            throw new DataAccessResourceFailureException("추천 주차장을 조회하지 못했습니다.", ex);
        }
        return results;
    }

    @Override
    public List<ParkingUsageStats> usageStats(LocalDate start, LocalDate end) {
        return query("{call P_PARKING_USAGE_STATS(?, ?, ?)}", 3, stmt -> {
            stmt.setDate(1, Date.valueOf(start));
            stmt.setDate(2, Date.valueOf(end));
        }, (r, index) -> new ParkingUsageStats(r.getString("주차장_식별자"),
                r.getString("주차장명"), r.getLong("이용_건수"), r.getLong("출차완료_건수"),
                r.getBigDecimal("평균_체류시간_분")));
    }

    @Override
    public List<ParkingCountMismatch> checkCounts() {
        return query("{call P_CHECK_PARKING_DATA(?)}", 1, stmt -> {},
                (r, index) -> new ParkingCountMismatch(r.getString("주차장_식별자"),
                        r.getString("주차장명"), r.getLong("저장된_차량_수"),
                        r.getLong("실제_미출차_건수"), r.getLong("차이")));
    }

    private interface Inputs {
        void bind(CallableStatement statement) throws SQLException;
    }

    private <T> List<T> query(String sql, int cursorIndex, Inputs inputs, RowMapper<T> mapper) {
        try (var connection = dataSource.getConnection();
             var statement = connection.prepareCall(sql)) {
            inputs.bind(statement);
            statement.registerOutParameter(cursorIndex, Types.REF_CURSOR);
            statement.execute();
            try (var rows = (ResultSet) statement.getObject(cursorIndex)) {
                List<T> results = new ArrayList<>();
                while (rows.next()) {
                    results.add(mapper.mapRow(rows, results.size()));
                }
                return results;
            }
        } catch (SQLException ex) {
            throw new DataAccessResourceFailureException("주차장 프로시저 조회 실패: " + sql, ex);
        }
    }
}
