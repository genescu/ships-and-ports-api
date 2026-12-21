package com.elumea.shipsdemo.api;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elumea.shipsdemo.entity.ShipEntity;
import com.elumea.shipsdemo.repository.ShipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ShipResourceTest {

  @Autowired private MockMvc mvc;
  @Autowired private ShipRepository repository;

  @BeforeEach
  void clean() {
    repository.deleteAll();
  }

  private ShipEntity ship(String name, int imo, long port, String start, String end) {
    ShipEntity ship = new ShipEntity();
    ship.setName(name);
    ship.setImo(imo);
    ship.setPort_id(port);
    ship.setLength("120");
    ship.setTime_started(start);
    ship.setTime_finished(end);
    return repository.save(ship);
  }

  @Test
  void listsAndReadsShips() throws Exception {
    ShipEntity saved = ship("Alpha", 1111111, 2, "2016-01-04 10:00", "2016-01-05 08:00");

    mvc.perform(get("/ships")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
    mvc.perform(get("/ships/" + saved.getId()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("Alpha"))
        .andExpect(jsonPath("$.imo").value(1111111));
  }

  @Test
  void unknownShipIs404() throws Exception {
    mvc.perform(get("/ships/999999")).andExpect(status().isNotFound());
  }

  @Test
  void createsUpdatesAndDeletesAShip() throws Exception {
    String body =
        "{\"name\":\"Beta\",\"imo\":2222222,\"length\":\"90\",\"port_id\":3,"
            + "\"time_started\":\"2016-01-04 10:00\",\"time_finished\":\"2016-01-04 18:00\"}";

    String location =
        mvc.perform(post("/ships").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", containsString("/ships/")))
            .andReturn()
            .getResponse()
            .getHeader("Location");
    long id = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    org.assertj.core.api.Assertions.assertThat(repository.findById(id)).isPresent();

    mvc.perform(
            put("/ships/" + id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body.replace("Beta", "Gamma")))
        .andExpect(status().isNoContent());
    mvc.perform(get("/ships/" + id)).andExpect(jsonPath("$.name").value("Gamma"));

    mvc.perform(put("/ships/999999").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isNotFound());

    mvc.perform(delete("/ships/" + id)).andExpect(status().isOk());
    mvc.perform(get("/ships/" + id)).andExpect(status().isNotFound());
  }

  @Test
  void shipsInPortAtADate() throws Exception {
    ship("Alpha", 1111111, 2, "2016-01-04 10:00", "2016-01-05 08:00");
    ship("Beta", 2222222, 2, "2016-01-06 10:00", "2016-01-07 08:00");
    ship("Other port", 3333333, 5, "2016-01-04 10:00", "2016-01-05 08:00");

    mvc.perform(get("/port/2/04.01.2016 12:00"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].name").value("Alpha"));
  }
}
