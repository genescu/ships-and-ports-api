package com.elumea.shipsdemo.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.elumea.shipsdemo.entity.ShipEntity;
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
}
