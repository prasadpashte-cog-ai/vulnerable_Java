package com.datadoghq.workshops.samplevulnerablejavaapp.service;

import com.datadoghq.workshops.samplevulnerablejavaapp.exception.FileForbiddenFileException;
import com.datadoghq.workshops.samplevulnerablejavaapp.exception.FileReadException;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Path;
import java.nio.file.Paths;

@Service
public class FileService {
    final static String ALLOWED_PREFIX = "/tmp/files/";
    private static final Path ALLOWED_DIR = Paths.get(ALLOWED_PREFIX).normalize().toAbsolutePath();

    public String readFile(String path) throws FileForbiddenFileException, FileReadException {
        Path requestedPath = Paths.get(path).normalize().toAbsolutePath();

        if (!requestedPath.startsWith(ALLOWED_DIR)) {
            throw new FileForbiddenFileException("You are not allowed to read " + path);
        }

        try (BufferedReader br = new BufferedReader(new FileReader(requestedPath.toFile()))) {
            StringBuilder sb = new StringBuilder();
            String line = br.readLine();

            while (line != null) {
                sb.append(line);
                sb.append(System.lineSeparator());
                line = br.readLine();
            }
            return sb.toString();
        } catch (IOException e) {
            throw new FileReadException(e.getMessage());
        }
    }
}
