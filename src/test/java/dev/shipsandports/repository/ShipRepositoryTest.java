package dev.shipsandports.repository;

import static org.assertj.core.api.Assertions.assertThat;

import dev.shipsandports.entity.ShipEntity;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ShipRepositoryTest {

  @Autowired private ShipRepository repository;

  private void ship(String name, int imo, long port, String start, String end) {
    ShipEntity ship = new ShipEntity();
    ship.setName(name);
    ship.setImo(imo);
    ship.setPort_id(port);
    ship.setLength("100");
    ship.setTime_started(start);
    ship.setTime_finished(end);
    repository.save(ship);
  }

  @Test
  void findsShipsInPortAtADate() {
    ship("Alpha", 1111111, 2, "2016-01-04 10:00", "2016-01-05 08:00");
    ship("Beta", 2222222, 2, "2016-01-06 10:00", "2016-01-07 08:00");
    ship("Elsewhere", 3333333, 7, "2016-01-04 10:00", "2016-01-05 08:00");

    List<Map<String, Object>> rows = repository.queryShipsInPortByDate(2, "2016-01-04 12:00");

    assertThat(rows).hasSize(1);
    assertThat(rows.get(0).get("name")).isEqualTo("Alpha");
    assertThat(rows.get(0).get("imo")).isEqualTo(1111111);
  }

  @Test
  void aShipWithoutAnEndTimeIsStillInPort() {
    ship("Alpha", 1111111, 2, "2016-01-04 10:00", "2016-01-05 08:00");
    ship("Echo", 5555555, 2, "2016-01-03 08:00", null); // no end time yet
    ship("Late", 7777777, 2, "2016-01-05 08:00", null); // arrives after the date

    List<Map<String, Object>> rows = repository.queryShipsInPortByDate(2, "2016-01-04 12:00");

    assertThat(rows).extracting(row -> row.get("imo")).containsExactlyInAnyOrder(1111111, 5555555);
  }

  @Test
  void anEmptyEndTimeIsStillInPort() {
    ship("Foxtrot", 6666666, 2, "2016-01-03 08:00", ""); // empty CSV cell
    ship("Golf", 8888888, 2, "2016-01-03 08:00", " "); // blank CSV cell
    ship("Gone", 9999999, 2, "2016-01-01 08:00", "2016-01-02 08:00"); // left before the date

    List<Map<String, Object>> rows = repository.queryShipsInPortByDate(2, "2016-01-04 12:00");

    assertThat(rows).extracting(row -> row.get("imo")).containsExactlyInAnyOrder(6666666, 8888888);
  }
}
