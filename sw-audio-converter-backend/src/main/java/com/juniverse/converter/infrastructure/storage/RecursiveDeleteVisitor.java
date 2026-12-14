package com.juniverse.converter.infrastructure.storage;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

/**
 * Deletes a directory tree. Symbolic links are removed, never followed.
 *
 * @author ajuarez
 */
class RecursiveDeleteVisitor extends SimpleFileVisitor<Path> {

  /** Deletes each regular file found while walking the tree. */
  @Override
  public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
    Files.deleteIfExists(file);
    return FileVisitResult.CONTINUE;
  }

  /** Deletes a directory once all of its content has been removed. */
  @Override
  public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
    Files.deleteIfExists(dir);
    return FileVisitResult.CONTINUE;
  }
}
