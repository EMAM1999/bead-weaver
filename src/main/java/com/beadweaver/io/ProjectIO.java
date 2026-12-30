package com.beadweaver.io;

import com.beadweaver.model.Project;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.File;
import java.io.IOException;

public final class ProjectIO {
    private ProjectIO() {}

    private static ObjectMapper mapper() {
        ObjectMapper m = new ObjectMapper();
        m.enable(SerializationFeature.INDENT_OUTPUT);
        return m;
    }

    public static void save(Project project, File file) throws IOException {
        mapper().writeValue(file, project);
    }

    public static Project load(File file) throws IOException {
        return mapper().readValue(file, Project.class);
    }
}