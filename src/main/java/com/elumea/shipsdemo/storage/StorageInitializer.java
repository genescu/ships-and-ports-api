package com.elumea.shipsdemo.storage;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Empties and recreates the upload folder on every start, as the original demo did. */
@Component
public class StorageInitializer implements CommandLineRunner {

  private final StorageService storageService;

  public StorageInitializer(StorageService storageService) {
    this.storageService = storageService;
  }

  @Override
  public void run(String... args) {
    storageService.deleteAll();
    storageService.init();
  }
}
