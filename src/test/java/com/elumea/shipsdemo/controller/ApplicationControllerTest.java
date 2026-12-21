package com.elumea.shipsdemo.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.elumea.shipsdemo.repository.ShipRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationControllerTest {

  private static final String CSV =
      "name,imo,length,port_id,time_started,time_finished\n"
          + "Alpha,1111111,120,2,2016-01-04 10:00,2016-01-05 08:00\n"
          + "Beta,2222222,90,2,2016-01-06 10:00,2016-01-07 08:00\n";

  @Autowired private MockMvc mvc;
  @Autowired private ShipRepository repository;

  @BeforeEach
  void clean() {
    repository.deleteAll();
  }

  private static MockMultipartFile file(String name) {
    return new MockMultipartFile("file", name, "text/csv", CSV.getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void uploadFormRenders() throws Exception {
    mvc.perform(get("/upload"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("File to upload")));
  }

  @Test
  void uploadStoresFileAndImportsShips() throws Exception {
    mvc.perform(multipart("/upload").file(file("ships.csv")))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/upload"));

    assertThat(repository.count()).isEqualTo(2);
    mvc.perform(get("/files/ships.csv"))
        .andExpect(status().isOk())
        .andExpect(content().string(CSV));
  }

  @Test
  void uploadWithTraversalNameIsRejected() throws Exception {
    mvc.perform(multipart("/upload").file(file("../escaped.csv")))
        .andExpect(status().isBadRequest());

    assertThat(repository.count()).isZero();
    assertThat(Path.of("target/escaped.csv")).doesNotExist();
    assertThat(Files.exists(Path.of("escaped.csv"))).isFalse();
  }

  @Test
  void invalidCsvIsReportedNotImported() throws Exception {
    MockMultipartFile bad =
        new MockMultipartFile(
            "file", "bad.csv", "text/csv", "name,imo\nAlpha,not-a-number\n".getBytes(StandardCharsets.UTF_8));

    mvc.perform(multipart("/upload").file(bad))
        .andExpect(status().isFound())
        .andExpect(flash().attribute("message", containsString("Could not import bad.csv")));

    assertThat(repository.count()).isZero();
  }

  @Test
  void missingFileIs404() throws Exception {
    mvc.perform(get("/files/missing.csv")).andExpect(status().isNotFound());
  }

  @Test
  void encodedTraversalInDownloadIsNotServed() throws Exception {
    mvc.perform(get("/files/..%2Fpom.xml")).andExpect(
        result -> assertThat(result.getResponse().getStatus()).isIn(400, 404));
  }
}
