package dev.shipsandports.repository;

import static org.assertj.core.api.Assertions.assertThat;

import dev.shipsandports.controller.ShipController;
import dev.shipsandports.entity.ShipEntity;
import dev.shipsandports.entity.ShipInPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * The native summary query on a real PostgreSQL (H2 cannot run it). Runs only when
 * TEST_POSTGRES_URL is set, e.g. jdbc:postgresql://localhost:5432/ships_test, with
 * TEST_POSTGRES_USERNAME (default postgres) and TEST_POSTGRES_PASSWORD; otherwise it is skipped.
 * Use a throwaway database: the test creates and drops the table ship.
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EnabledIfEnvironmentVariable(named = "TEST_POSTGRES_URL", matches = ".+")
@Import(ShipController.class)
class ShipRepositoryPostgresTest {

  @DynamicPropertySource
  static void postgres(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", () -> System.getenv("TEST_POSTGRES_URL"));
    registry.add(
        "spring.datasource.username",
        () -> System.getenv().getOrDefault("TEST_POSTGRES_USERNAME", "postgres"));
    registry.add(
        "spring.datasource.password",
        () -> System.getenv().getOrDefault("TEST_POSTGRES_PASSWORD", ""));
  }

  @Autowired private ShipRepository repository;

  @Autowired private ShipController controller;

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

  /** The ships.csv rows of the README; the IMO order differs from the order by stay. */
  private void readmeShips() {
    ship("Alpha", 1111111, 2, "2016-01-04 10:00", "2016-01-05 08:00"); // 22 h
    ship("Bravo", 2222222, 2, "2016-02-01 00:00", "2016-02-03 00:00"); // 2 days, longest
    ship("Charlie", 3333333, 2, "2016-03-01 06:00", "2016-03-01 12:00"); // 6 h, shortest
    ship("Delta", 4444444, 3, "2016-01-04 09:00", "2016-01-04 18:00"); // other port
  }

  @Test
  void summaryNamesTheShipsWithTheShortestAndTheLongestStay() {
    readmeShips();

    ShipInPort summary =
        controller.findShipsInPortSummary(2, "2016-01-01 12:00", "2017-01-04 20:55");

    assertThat(summary.getUnique()).isEqualTo(3);
    assertThat(summary.getMinTime()).isEqualTo("0000-00-00 06:00:00");
    assertThat(summary.getMinTime_imo()).isEqualTo(3333333);
    assertThat(summary.getMaxTime()).isEqualTo("0000-00-02 00:00:00");
    assertThat(summary.getMaxTime_imo()).isEqualTo(2222222);
    assertThat(summary.getAvgTime()).isEqualTo("0000-00-01 01:20:00");
  }

  @Test
  void summaryCountsOnlyStaysThatStartInTheWindow() {
    readmeShips();

    ShipInPort summary =
        controller.findShipsInPortSummary(2, "2016-01-01 00:00", "2016-02-15 00:00");

    assertThat(summary.getUnique()).isEqualTo(2);
    assertThat(summary.getMinTime_imo()).isEqualTo(1111111);
    assertThat(summary.getMaxTime_imo()).isEqualTo(2222222);
  }

  @Test
  void aShipStillInPortCountsAsAShipButNotAsAStay() {
    readmeShips();
    ship("Echo", 5555555, 2, "2016-04-01 08:00", null); // no end time yet

    ShipInPort summary =
        controller.findShipsInPortSummary(2, "2016-01-01 12:00", "2017-01-04 20:55");

    assertThat(summary.getUnique()).isEqualTo(4);
    assertThat(summary.getMinTime_imo()).isEqualTo(3333333);
    assertThat(summary.getMaxTime()).isEqualTo("0000-00-02 00:00:00");
    assertThat(summary.getMaxTime_imo()).isEqualTo(2222222);
    assertThat(summary.getAvgTime()).isEqualTo("0000-00-01 01:20:00");
  }

  @Test
  void anEmptyEndTimeIsNoEndTime() {
    readmeShips();
    ship("Foxtrot", 6666666, 2, "2016-04-01 08:00", ""); // empty CSV cell

    ShipInPort summary =
        controller.findShipsInPortSummary(2, "2016-01-01 12:00", "2017-01-04 20:55");

    assertThat(summary.getUnique()).isEqualTo(4);
    assertThat(summary.getMinTime()).isEqualTo("0000-00-00 06:00:00");
    assertThat(summary.getMinTime_imo()).isEqualTo(3333333);
    assertThat(summary.getMaxTime_imo()).isEqualTo(2222222);
    assertThat(summary.getAvgTime()).isEqualTo("0000-00-01 01:20:00");
  }

  @Test
  void summaryOfAnEmptyWindowHasNoShips() {
    readmeShips();

    ShipInPort summary =
        controller.findShipsInPortSummary(2, "2020-01-01 00:00", "2021-01-01 00:00");

    assertThat(summary.getUnique()).isZero();
    assertThat(summary.getMinTime_imo()).isNull();
    assertThat(summary.getMaxTime_imo()).isNull();
    assertThat(summary.getAvgTime()).isNull();
  }
}
