package com.beadweaver.io;

import com.beadweaver.model.Project;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;

public final class ProjectIO {
    private ProjectIO() {
    }

    // in src/main/java/com/beadweaver/io/ProjectIO.java
    private static ObjectMapper mapper() {
        ObjectMapper m = new ObjectMapper();
        m.enable(com.fasterxml.jackson.databind.SerializationFeature.INDENT_OUTPUT);
        m.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        return m;
    }

    public static void save(Project project, File file) throws IOException {
        mapper().writeValue(file, project);
    }

    public static Project load(File file) throws IOException {
        return mapper().readValue(file, Project.class);
    }
}