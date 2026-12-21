package com.elumea.shipsdemo.storage;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileSystemStorageService implements StorageService {

  private final Path rootLocation;

  @Autowired
  public FileSystemStorageService(StorageProperties properties) {
    this.rootLocation = Paths.get(properties.getLocation()).toAbsolutePath().normalize();
  }

  @Override
  public void store(MultipartFile file) {
    String filename = file.getOriginalFilename();
    if (file.isEmpty()) {
      throw new StorageException("Failed to store empty file " + filename);
    }
    Path destination = resolveInsideRoot(filename);
    try (InputStream inputStream = file.getInputStream()) {
      Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      throw new StorageException("Failed to store file " + filename, e);
    }
  }

  @Override
  public Stream<Path> loadAll() {
    try {
      return Files.walk(this.rootLocation, 1)
          .filter(path -> !path.equals(this.rootLocation))
          .map(this.rootLocation::relativize);
    } catch (IOException e) {
      throw new StorageException("Failed to read stored files", e);
    }
  }

  @Override
  public Path load(String filename) {
    return resolveInsideRoot(filename);
  }

  @Override
  public Resource loadAsResource(String filename) {
    try {
      Path file = load(filename);
      Resource resource = new UrlResource(file.toUri());
      if (resource.exists() && resource.isReadable()) {
        return resource;
      } else {
        throw new StorageFileNotFoundException("Could not read file: " + filename);
      }
    } catch (MalformedURLException e) {
      throw new StorageFileNotFoundException("Could not read file: " + filename, e);
    }
  }

  @Override
  public void deleteAll() {
    FileSystemUtils.deleteRecursively(rootLocation.toFile());
  }

  @Override
  public void init() {
    try {
      Files.createDirectories(rootLocation);
    } catch (IOException e) {
      throw new StorageException("Could not initialize storage", e);
    }
  }

  /**
   * Resolves a client-supplied file name to a path directly inside the upload root. Rejects empty
   * names, absolute paths, any ".." segment, sub-folders and anything that would end up outside
   * the root after normalisation.
   */
  private Path resolveInsideRoot(String filename) {
    if (filename == null || filename.isBlank()) {
      throw new StorageException("File name is empty");
    }
    if (filename.contains("..") || filename.indexOf('\0') >= 0) {
      throw new StorageException("Cannot use a relative path outside the upload folder: " + filename);
    }
    Path requested;
    try {
      requested = Paths.get(filename);
    } catch (InvalidPathException e) {
      throw new StorageException("Invalid file name: " + filename, e);
    }
    if (requested.isAbsolute()
        || filename.startsWith("/")
        || filename.startsWith("\\")
        || requested.getNameCount() != 1
        || filename.contains("\\")) {
      throw new StorageException("Only plain file names are allowed: " + filename);
    }
    Path destination = this.rootLocation.resolve(requested).normalize().toAbsolutePath();
    if (!destination.getParent().equals(this.rootLocation)) {
      throw new StorageException("Cannot store file outside the upload folder: " + filename);
    }
    return destination;
  }
}
