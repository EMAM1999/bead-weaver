package com.beadweaver.controller;

import com.beadweaver.model.Project;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayDeque;
import java.util.Deque;

public class History {
       private static final int LIMIT = 50;

       private final ObjectMapper mapper = new ObjectMapper()
                     .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
       private final Deque<String> undo = new ArrayDeque<>();
       private final Deque<String> redo = new ArrayDeque<>();
       private String current;

       public History(Project project) {
              this.current = serialize(project);
       }

       public void commit(Project project) {
              String next = serialize(project);
              if (next.equals(current))
                     return;
              undo.push(current);
              while (undo.size() > LIMIT)
                     undo.removeLast();
              redo.clear();
              current = next;
       }

       public boolean canUndo() {
              return !undo.isEmpty();
       }

       public boolean canRedo() {
              return !redo.isEmpty();
       }

       public Project undo(Project live) {
              if (undo.isEmpty())
                     return live;
              redo.push(current);
              current = undo.pop();
              return deserializeInto(current, live);
       }

       public Project redo(Project live) {
              if (redo.isEmpty())
                     return live;
              undo.push(current);
              current = redo.pop();
              return deserializeInto(current, live);
       }

       public void reset(Project project) {
              undo.clear();
              redo.clear();
              current = serialize(project);
       }

       private String serialize(Project p) {
              try {
                     return mapper.writeValueAsString(p);
              } catch (Exception e) {
                     throw new RuntimeException(e);
              }
       }

       private Project deserializeInto(String json, Project live) {
              try {
                     Project snap = mapper.readValue(json, Project.class);
                     live.beadTypes.clear();
                     live.beadTypes.addAll(snap.beadTypes);
                     live.threadTypes.clear();
                     live.threadTypes.addAll(snap.threadTypes);
                     live.beads.clear();
                     live.beads.addAll(snap.beads);
                     live.threads.clear();
                     live.threads.addAll(snap.threads);
                     live.cells.clear();
                     live.cells.addAll(snap.cells);
                     live.cellInstances.clear();
                     live.cellInstances.addAll(snap.cellInstances);
                     live.bulbOn = snap.bulbOn;
                     return live;
              } catch (Exception e) {
                     throw new RuntimeException(e);
              }
       }
}