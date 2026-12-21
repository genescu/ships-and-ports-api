package com.elumea.shipsdemo.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;

class FileSystemStorageServiceTest {

  @TempDir Path tempDir;

  private Path root;
  private FileSystemStorageService service;

  @BeforeEach
  void setUp() {
    root = tempDir.resolve("upload-dir");
    StorageProperties properties = new StorageProperties();
    properties.setLocation(root.toString());
    service = new FileSystemStorageService(properties);
    service.init();
  }

  private static MockMultipartFile csv(String originalName) {
    return new MockMultipartFile(
        "file", originalName, "text/csv", "name\nx\n".getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void storesPlainFileInsideRoot() {
    service.store(csv("ships.csv"));

    assertThat(root.resolve("ships.csv")).exists();
    assertThat(service.loadAll()).containsExactly(Path.of("ships.csv"));
    assertThat(service.loadAsResource("ships.csv").exists()).isTrue();
  }

  @Test
  void storingTwiceReplacesTheFile() {
    service.store(csv("ships.csv"));
    service.store(csv("ships.csv"));

    assertThat(root.resolve("ships.csv")).exists();
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "../evil.csv",
        "../../evil.csv",
        "a/../../evil.csv",
        "..",
        "/tmp/evil.csv",
        "/etc/passwd",
        "sub/evil.csv",
        "..\\evil.csv",
        "\\evil.csv",
        "",
        " "
      })
  void rejectsNamesThatLeaveTheRootOrAreNotPlain(String name) {
    assertThatThrownBy(() -> service.store(csv(name))).isInstanceOf(StorageException.class);

    // nothing was written next to or above the upload root
    assertThat(tempDir.resolve("evil.csv")).doesNotExist();
    assertThat(tempDir.getParent().resolve("evil.csv")).doesNotExist();
  }

  @ParameterizedTest
  @ValueSource(strings = {"../outside.txt", "/etc/passwd", "sub/../../outside.txt"})
  void loadRejectsPathsOutsideTheRoot(String name) throws Exception {
    Files.writeString(tempDir.resolve("outside.txt"), "secret");

    assertThatThrownBy(() -> service.loadAsResource(name)).isInstanceOf(StorageException.class);
  }

  @Test
  void rejectsEmptyFile() {
    MockMultipartFile empty = new MockMultipartFile("file", "empty.csv", "text/csv", new byte[0]);

    assertThatThrownBy(() -> service.store(empty)).isInstanceOf(StorageException.class);
  }

  @Test
  void missingFileIsNotFound() {
    assertThatThrownBy(() -> service.loadAsResource("missing.csv"))
        .isInstanceOf(StorageFileNotFoundException.class);
  }
}
