package dbp.parking;

import dbp.parking.repository.JdbcParkingProcedureRepository;
import java.sql.*;
import java.time.LocalDate;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class JdbcProcedureContractTests {
    @Test
    void bindsInputsAndReadsOracleOutCursors() throws SQLException {
        DataSource source = mock(DataSource.class);
        Connection connection = mock(Connection.class);
        when(source.getConnection()).thenReturn(connection);
        var repository = new JdbcParkingProcedureRepository(source);

        var recommendation = mock(CallableStatement.class);
        when(connection.prepareCall("{call P_RECOMMEND_PARKING(?, ?, ?)}")).thenReturn(recommendation);
        var lots = mock(ResultSet.class);
        when(recommendation.getObject(3)).thenReturn(lots);
        when(lots.next()).thenReturn(true, false);
        when(lots.getString("주차장_식별자")).thenReturn("P002");
        when(lots.getInt("사용가능_충전기_수")).thenReturn(2);
        assertThat(repository.recommend("R01", true)).singleElement().satisfies(lot -> {
            assertThat(lot.parkingId()).isEqualTo("P002");
            assertThat(lot.availableChargers()).isEqualTo(2);
        });
        verify(recommendation).setString(1, "R01");
        verify(recommendation).setString(2, "Y");
        verify(recommendation).registerOutParameter(3, oracle.jdbc.OracleTypes.CURSOR);
        verify(recommendation).executeQuery();

        var stats = mock(CallableStatement.class);
        when(connection.prepareCall("{call P_PARKING_USAGE_STATS(?, ?, ?)}")).thenReturn(stats);
        var usage = mock(ResultSet.class);
        when(stats.getObject(3)).thenReturn(usage);
        when(usage.next()).thenReturn(true, false);
        LocalDate day = LocalDate.of(2026, 12, 1);
        assertThat(repository.usageStats(day.minusDays(1), day)).singleElement()
                .satisfies(row -> assertThat(row.averageStayMinutes()).isNull());
        verify(stats).setDate(1, Date.valueOf(day.minusDays(1)));
        verify(stats).setDate(2, Date.valueOf(day));
        verify(stats).registerOutParameter(3, Types.REF_CURSOR);
        verify(stats).execute();

        var check = mock(CallableStatement.class);
        when(connection.prepareCall("{call P_CHECK_PARKING_DATA(?)}")).thenReturn(check);
        when(check.getObject(1)).thenReturn(mock(ResultSet.class));
        assertThat(repository.checkCounts()).isEmpty();
        verify(check).registerOutParameter(1, Types.REF_CURSOR);
        verify(check).execute();
    }
}
