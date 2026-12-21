package com.elumea.shipsdemo.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import com.elumea.shipsdemo.entity.ShipEntity;

class ServiceUtilsTest {

  private final ServiceUtils utils = ServiceUtils.getInstance();

  @Test
  void formatsDayFirstDates() {
    assertThat(utils.formatToDate("04.01.2016 12:00")).isEqualTo("2016-01-04 12:00");
    assertThat(utils.formatToDate("1/1/2016 12:00")).isEqualTo("2016-01-01 12:00");
  }

  @Test
  void keepsIsoDates() {
    assertThat(utils.formatToDate("2016-01-04 12:00")).isEqualTo("2016-01-04 12:00");
  }

  @Test
  void readsCsvWithHeaderInAnyColumnOrder() throws Exception {
    String csv =
        "time_finished,name,imo,port_id,length,time_started\n"
            + "2016-01-05 08:00,Alpha,1234567,2,120,2016-01-04 10:00\n";

    List<ShipEntity> ships =
        ServiceUtils.read(
            ShipEntity.class, new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

    assertThat(ships).hasSize(1);
    ShipEntity ship = ships.get(0);
    assertThat(ship.getName()).isEqualTo("Alpha");
    assertThat(ship.getImo()).isEqualTo(1234567);
    assertThat(ship.getPort_id()).isEqualTo(2L);
    assertThat(ship.getTime_started()).isEqualTo("2016-01-04 10:00");
    assertThat(ship.getTime_finished()).isEqualTo("2016-01-05 08:00");
  }
}
